package com.lekhani.android.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Process
import android.os.SystemClock
import android.util.Log
import com.k2fsa.sherpa.onnx.EndpointConfig
import com.k2fsa.sherpa.onnx.EndpointRule
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineRecognizer
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig
import com.k2fsa.sherpa.onnx.OnlineStream
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import java.io.File
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.sqrt

/**
 * High-performance dual-thread Sherpa-ONNX streaming Zipformer backend for `offlineVoice`.
 *
 * Architecture:
 * - **Capture thread** (`URGENT_AUDIO`): Starts `AudioRecord` IMMEDIATELY (~30 ms) so the very first
 *   syllables are buffered even while a cold ONNX model finishes loading. Enables hardware
 *   `AutomaticGainControl` when available + gentle adaptive software pre-gain so normal quiet speech
 *   is recognized cleanly without shouting. Feeds a bounded pre-allocated buffer pool (`zero GC` in
 *   steady state) to the decode thread so `AudioRecord.read()` never stalls during ONNX bursts.
 * - **Decode thread**: Loads/reuses `OnlineRecognizer`, drains queued PCM chunks, emits partial
 *   updates only when transcript text changes, performs continuous multi-sentence endpoint commits
 *   via `rec.reset(stream)`, and flushes lookahead frames via `inputFinished()` on `stop()`.
 * - **Generation token** (`sessionGen`): Guarantees stale callbacks from cancelled/replaced sessions
 *   never commit text or re-open the overlay.
 */
internal class SherpaOnnxBackend(
    private val onReady: () -> Unit,
    private val onRms: (Float) -> Unit,
    private val onPartial: (String) -> Unit,
    private val onUtterance: (String) -> Unit,
    private val onFinal: (String) -> Unit,
    private val onError: (String) -> Unit,
) {
    private class PcmPacket(val samples: FloatArray, var length: Int = 0)

    private val recLock = Any()
    private var recognizer: OnlineRecognizer? = null
    private var loadedDirPath: String? = null
    private val isRecording = AtomicBoolean(false)
    private val sessionGen = AtomicLong(0L)

    @Volatile
    private var latestPartial: String = ""

    @Volatile
    private var latestRms: Float = 0f

    fun isLinked(): Boolean = true

    /** Speculatively loads the recognizer off the main thread so the first tap feels instant. */
    fun prewarm(modelDir: File) {
        synchronized(recLock) {
            if (recognizer != null && loadedDirPath == modelDir.absolutePath) return
        }
        Thread({
            runCatching { ensureRecognizer(modelDir) }
        }, "lekhani-sherpa-prewarm").apply {
            isDaemon = true
            start()
        }
    }

    private fun pickModelFile(dir: File, prefix: String): File? {
        val files = dir.listFiles().orEmpty()
            .filter { it.isFile && it.length() > 0L && it.name.startsWith(prefix) && it.name.endsWith(".onnx") }
        return files.firstOrNull { it.name.contains("int8") } ?: files.firstOrNull()
    }

    private fun ensureRecognizer(modelDir: File): OnlineRecognizer = synchronized(recLock) {
        val existing = recognizer
        if (existing != null && loadedDirPath == modelDir.absolutePath) {
            return existing
        }
        existing?.release()

        val encoder = pickModelFile(modelDir, "encoder")
            ?: throw IllegalStateException("Missing encoder*.onnx in ${modelDir.name}")
        val decoder = pickModelFile(modelDir, "decoder")
            ?: throw IllegalStateException("Missing decoder*.onnx in ${modelDir.name}")
        val joiner = pickModelFile(modelDir, "joiner")
            ?: throw IllegalStateException("Missing joiner*.onnx in ${modelDir.name}")
        val tokens = File(modelDir, "tokens.txt")
        if (!tokens.isFile || tokens.length() == 0L) {
            throw IllegalStateException("Missing tokens.txt in ${modelDir.name}")
        }

        val numThreads = 2 // Benchmarked faster than 4 threads due to lower barrier sync overhead.
        val config = OnlineRecognizerConfig(
            featConfig = FeatureConfig(sampleRate = SAMPLE_RATE, featureDim = 80),
            modelConfig = OnlineModelConfig(
                transducer = OnlineTransducerModelConfig(
                    encoder = encoder.absolutePath,
                    decoder = decoder.absolutePath,
                    joiner = joiner.absolutePath,
                ),
                tokens = tokens.absolutePath,
                numThreads = numThreads,
                debug = false,
            ),
            enableEndpoint = true,
            endpointConfig = EndpointConfig(
                rule1 = EndpointRule(mustContainNonSilence = false, minTrailingSilence = 3.0f, minUtteranceLength = 0.0f),
                rule2 = EndpointRule(mustContainNonSilence = true, minTrailingSilence = 1.6f, minUtteranceLength = 0.0f),
                rule3 = EndpointRule(mustContainNonSilence = false, minTrailingSilence = 0.0f, minUtteranceLength = 25.0f),
            ),
            decodingMethod = "modified_beam_search",
            maxActivePaths = 4,
        )
        val created = OnlineRecognizer(assetManager = null, config = config)
        recognizer = created
        loadedDirPath = modelDir.absolutePath
        Log.i(TAG, "Loaded Sherpa-ONNX model from ${modelDir.name} (enc=${encoder.name}, threads=$numThreads)")
        created
    }

    @SuppressLint("MissingPermission")
    fun start(modelDir: File, languageTag: String): Boolean {
        val myGen = sessionGen.incrementAndGet()
        latestPartial = ""
        latestRms = 0f
        isRecording.set(true)

        // Pre-allocated pool of 40ms packets (160 * 40ms = 6.4s buffer) so cold model load never drops speech.
        val freePool = ArrayBlockingQueue<PcmPacket>(QUEUE_CAPACITY)
        val filledQueue = ArrayBlockingQueue<PcmPacket>(QUEUE_CAPACITY)
        for (i in 0 until QUEUE_CAPACITY) {
            freePool.offer(PcmPacket(FloatArray(CHUNK_SAMPLES)))
        }
        val captureFinished = AtomicBoolean(false)

        // 1) High-priority audio capture thread: starts immediately so first syllables are never lost.
        Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            var recorder: AudioRecord? = null
            var agc: AutomaticGainControl? = null
            var ns: NoiseSuppressor? = null
            try {
                val minBuf = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                )
                if (minBuf <= 0) {
                    if (sessionGen.get() == myGen) onError("AudioRecord unsupported on this device")
                    return@Thread
                }
                val bufferSize = maxOf(minBuf * 2, CHUNK_SAMPLES * 2 * 4)
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize,
                )
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    if (sessionGen.get() == myGen) onError("Microphone initialization failed")
                    return@Thread
                }
                if (sessionGen.get() != myGen || !isRecording.get()) return@Thread

                // Enable hardware AGC and noise suppression if supported by the device.
                agc = runCatching {
                    if (AutomaticGainControl.isAvailable()) {
                        AutomaticGainControl.create(recorder.audioSessionId)?.apply { enabled = true }
                    } else {
                        null
                    }
                }.getOrNull()
                ns = runCatching {
                    if (NoiseSuppressor.isAvailable()) {
                        NoiseSuppressor.create(recorder.audioSessionId)?.apply { enabled = true }
                    } else {
                        null
                    }
                }.getOrNull()

                recorder.startRecording()
                if (sessionGen.get() == myGen) {
                    onReady()
                }

                val shortBuf = ShortArray(CHUNK_SAMPLES)
                var softGain = INITIAL_SOFT_GAIN
                var lastRmsEmitMs = 0L
                var lastSpeechActivityMs = SystemClock.uptimeMillis()

                while (isRecording.get() && sessionGen.get() == myGen) {
                    val read = recorder.read(shortBuf, 0, shortBuf.size)
                    if (read <= 0) continue

                    // Compute raw RMS and peak for smooth adaptive gain without amplifying pure silence.
                    var sumSqRaw = 0.0
                    var peakRaw = 0f
                    for (i in 0 until read) {
                        val f = shortBuf[i] / 32768f
                        val absF = if (f < 0f) -f else f
                        if (absF > peakRaw) peakRaw = absF
                        sumSqRaw += (f * f)
                    }
                    val rmsRaw = sqrt(sumSqRaw / read).toFloat()

                    val nowMs = SystemClock.uptimeMillis()
                    // Only adapt gain upward when speech energy is above noise floor; pull back fast on peaks.
                    if (rmsRaw > NOISE_FLOOR_RMS) {
                        if (rmsRaw > SPEECH_ACTIVITY_RMS) {
                            lastSpeechActivityMs = nowMs
                        }
                        val desiredGain = (TARGET_SPEECH_RMS / rmsRaw).coerceIn(MIN_SOFT_GAIN, MAX_SOFT_GAIN)
                        val alpha = if (desiredGain < softGain) 0.25f else 0.06f
                        softGain += (desiredGain - softGain) * alpha
                    }
                    // Hard limiter guard so loud speech never clips.
                    if (peakRaw * softGain > PEAK_LIMIT) {
                        softGain = (PEAK_LIMIT / peakRaw).coerceAtLeast(MIN_SOFT_GAIN)
                    }

                    val pkt = freePool.poll() ?: filledQueue.poll() ?: PcmPacket(FloatArray(CHUNK_SAMPLES))
                    var sumSqOut = 0.0
                    for (i in 0 until read) {
                        val sample = (shortBuf[i] / 32768f * softGain).coerceIn(-1f, 1f)
                        pkt.samples[i] = sample
                        sumSqOut += (sample * sample)
                    }
                    pkt.length = read
                    filledQueue.offer(pkt)

                    val rmsVisual = (sqrt(sumSqOut / read).toFloat() * VISUAL_RMS_BOOST).coerceIn(0f, 1f)
                    latestRms = rmsVisual

                    if (sessionGen.get() == myGen && nowMs - lastRmsEmitMs >= RMS_EMIT_INTERVAL_MS) {
                        lastRmsEmitMs = nowMs
                        onRms(rmsVisual)
                    }

                    // Gentle 30s pure-silence safety auto-stop so the mic never stays open indefinitely.
                    if (nowMs - lastSpeechActivityMs >= IDLE_SILENCE_AUTO_STOP_MS) {
                        isRecording.set(false)
                        break
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Audio capture error: ${e.message}")
                if (sessionGen.get() == myGen) {
                    onError(e.message ?: "Microphone capture error")
                }
            } finally {
                captureFinished.set(true)
                runCatching { ns?.release() }
                runCatching { agc?.release() }
                runCatching { recorder?.stop() }
                runCatching { recorder?.release() }
            }
        }, "lekhani-sherpa-cap-$myGen").apply {
            isDaemon = true
            start()
        }

        // 2) Streaming decode thread: loads model in parallel while capture thread buffers initial speech.
        Thread({
            var stream: OnlineStream? = null
            try {
                val rec = ensureRecognizer(modelDir)
                if (sessionGen.get() != myGen) return@Thread

                stream = rec.createStream()
                var lastText = ""

                while (sessionGen.get() == myGen) {
                    val pkt = filledQueue.poll(40L, TimeUnit.MILLISECONDS)
                    if (pkt == null) {
                        if (captureFinished.get() || !isRecording.get()) {
                            // Drain check complete.
                            if (filledQueue.isEmpty()) break
                        }
                        continue
                    }

                    val samples = if (pkt.length == pkt.samples.size) {
                        pkt.samples
                    } else {
                        pkt.samples.copyOf(pkt.length)
                    }
                    stream.acceptWaveform(samples, SAMPLE_RATE)
                    freePool.offer(pkt)

                    // Only decode once enough frames are queued (or when finishing).
                    var decoded = false
                    while (rec.isReady(stream)) {
                        rec.decode(stream)
                        decoded = true
                    }
                    if (!decoded) continue

                    val text = rec.getResult(stream).text.trim()
                    if (text != lastText) {
                        lastText = text
                        latestPartial = text
                        if (sessionGen.get() == myGen) {
                            onPartial(text)
                        }
                    }

                    if (rec.isEndpoint(stream) && lastText.isNotEmpty()) {
                        val completedPhrase = lastText
                        lastText = ""
                        latestPartial = ""
                        rec.reset(stream)
                        if (sessionGen.get() == myGen) {
                            onUtterance(completedPhrase)
                        }
                    }
                }

                // Flush remaining lookahead frames unless this session was cancelled/replaced.
                if (sessionGen.get() == myGen) {
                    stream.inputFinished()
                    while (rec.isReady(stream)) {
                        rec.decode(stream)
                    }
                    val finalText = rec.getResult(stream).text.trim().ifEmpty { latestPartial }
                    latestPartial = ""
                    if (finalText.isNotEmpty() && sessionGen.get() == myGen) {
                        onFinal(finalText)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Sherpa-ONNX decode error: ${e.message}")
                if (sessionGen.get() == myGen) {
                    onError(e.message ?: "Offline decode error")
                }
            } finally {
                runCatching { stream?.release() }
            }
        }, "lekhani-sherpa-dec-$myGen").apply {
            isDaemon = true
            start()
        }

        return true
    }

    fun stop(): String {
        // Keep sessionGen intact so the decode thread drains queued audio & lookahead frames and calls onFinal.
        val result = latestPartial
        isRecording.set(false)
        return result
    }

    fun cancel() {
        latestPartial = ""
        latestRms = 0f
        sessionGen.incrementAndGet()
        isRecording.set(false)
    }

    fun release() {
        cancel()
        synchronized(recLock) {
            recognizer?.release()
            recognizer = null
            loadedDirPath = null
        }
    }

    companion object {
        private const val TAG = "SherpaOnnxBackend"
        private const val SAMPLE_RATE = 16000
        private const val CHUNK_SAMPLES = 640 // 40ms chunks for low latency & smooth waveform
        private const val QUEUE_CAPACITY = 160 // ~6.4 seconds buffered during cold model load
        private const val RMS_EMIT_INTERVAL_MS = 50L // 20 Hz waveform updates

        // Gentle adaptive gain so quiet speech on VOICE_RECOGNITION works without shouting.
        private const val INITIAL_SOFT_GAIN = 2.2f
        private const val MIN_SOFT_GAIN = 1.0f
        private const val MAX_SOFT_GAIN = 6.0f
        private const val NOISE_FLOOR_RMS = 0.008f
        private const val SPEECH_ACTIVITY_RMS = 0.015f
        private const val IDLE_SILENCE_AUTO_STOP_MS = 30_000L
        private const val TARGET_SPEECH_RMS = 0.14f
        private const val PEAK_LIMIT = 0.92f
        private const val VISUAL_RMS_BOOST = 2.4f
    }
}
