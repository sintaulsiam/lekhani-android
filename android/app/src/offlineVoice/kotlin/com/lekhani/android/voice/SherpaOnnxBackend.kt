package com.lekhani.android.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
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
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.sqrt

/**
 * Real Sherpa-ONNX streaming Zipformer backend for the `offlineVoice` flavor.
 *
 * Guarantees:
 * - Non-blocking `start()`, `stop()`, and `cancel()` (model loading & AudioRecord run strictly off the main thread).
 * - Continuous multi-sentence dictation: endpoint pauses commit the finished phrase and reset the stream
 *   so the mic stays open until the user taps Done/Close (never auto-closes mid-dictation).
 * - Manual `stop()` flushes buffered lookahead frames via `inputFinished()` before emitting `onFinal`,
 *   so trailing words are never truncated.
 * - Session generation token (`sessionGen`) guarantees stale callbacks from a cancelled or replaced
 *   session can NEVER commit text or re-open the voice overlay.
 */
internal class SherpaOnnxBackend(
    private val onPartial: (String, Float) -> Unit,
    private val onUtterance: (String) -> Unit,
    private val onFinal: (String) -> Unit,
    private val onError: (String) -> Unit,
) {
    private val recLock = Any()
    private var recognizer: OnlineRecognizer? = null
    private var loadedDirPath: String? = null
    private val isRecording = AtomicBoolean(false)
    private val sessionGen = AtomicLong(0L)

    @Volatile
    private var latestPartial: String = ""

    fun isLinked(): Boolean = true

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

        val config = OnlineRecognizerConfig(
            featConfig = FeatureConfig(sampleRate = SAMPLE_RATE, featureDim = 80),
            modelConfig = OnlineModelConfig(
                transducer = OnlineTransducerModelConfig(
                    encoder = encoder.absolutePath,
                    decoder = decoder.absolutePath,
                    joiner = joiner.absolutePath,
                ),
                tokens = tokens.absolutePath,
                numThreads = 2,
                debug = false,
            ),
            enableEndpoint = true,
            endpointConfig = EndpointConfig(
                rule1 = EndpointRule(mustContainNonSilence = false, minTrailingSilence = 3.0f, minUtteranceLength = 0.0f),
                rule2 = EndpointRule(mustContainNonSilence = true, minTrailingSilence = 1.6f, minUtteranceLength = 0.0f),
                rule3 = EndpointRule(mustContainNonSilence = false, minTrailingSilence = 0.0f, minUtteranceLength = 25.0f),
            ),
            decodingMethod = "greedy_search",
        )
        val created = OnlineRecognizer(assetManager = null, config = config)
        recognizer = created
        loadedDirPath = modelDir.absolutePath
        Log.i(TAG, "Loaded Sherpa-ONNX model from ${modelDir.name} (enc=${encoder.name})")
        created
    }

    @SuppressLint("MissingPermission")
    fun start(modelDir: File, languageTag: String): Boolean {
        val myGen = sessionGen.incrementAndGet()
        latestPartial = ""
        isRecording.set(true)

        Thread({
            var recorder: AudioRecord? = null
            var stream: OnlineStream? = null
            try {
                val rec = ensureRecognizer(modelDir)
                if (sessionGen.get() != myGen || !isRecording.get()) return@Thread

                val minBuf = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                )
                if (minBuf <= 0) {
                    if (sessionGen.get() == myGen) onError("AudioRecord unsupported on this device")
                    return@Thread
                }
                val bufferSize = maxOf(minBuf * 2, CHUNK_SAMPLES * 2 * 2)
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

                recorder.startRecording()
                stream = rec.createStream()

                val shortBuf = ShortArray(CHUNK_SAMPLES)
                val floatBuf = FloatArray(CHUNK_SAMPLES)
                var lastText = ""
                var lastEmitMs = 0L

                while (isRecording.get() && sessionGen.get() == myGen) {
                    val read = recorder.read(shortBuf, 0, shortBuf.size)
                    if (read <= 0) continue
                    var sumSq = 0.0
                    for (i in 0 until read) {
                        val f = shortBuf[i] / 32768f
                        floatBuf[i] = f
                        sumSq += (f * f)
                    }
                    // Zero leftover tail samples so we never allocate floatBuf.copyOf(read).
                    for (i in read until floatBuf.size) {
                        floatBuf[i] = 0f
                    }
                    val rms = sqrt(sumSq / read).toFloat().coerceIn(0f, 1f)
                    stream.acceptWaveform(floatBuf, SAMPLE_RATE)
                    while (rec.isReady(stream)) {
                        rec.decode(stream)
                    }
                    val text = rec.getResult(stream).text.trim()
                    val nowMs = android.os.SystemClock.uptimeMillis()
                    val textChanged = text != lastText
                    if (textChanged) {
                        lastText = text
                        latestPartial = text
                    }
                    // Throttle UI updates (~15 Hz) to eliminate flicker while keeping waveform smooth.
                    if (sessionGen.get() == myGen && (textChanged || nowMs - lastEmitMs >= 65L)) {
                        lastEmitMs = nowMs
                        onPartial(lastText, rms)
                    }
                    if (rec.isEndpoint(stream) && lastText.isNotEmpty()) {
                        // Continuous dictation: commit the completed phrase and keep listening.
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
                runCatching { recorder?.stop() }
                runCatching { recorder?.release() }
            }
        }, "lekhani-sherpa-asr-$myGen").apply {
            isDaemon = true
            start()
        }
        return true
    }

    fun stop(): String {
        // Keep sessionGen intact so the worker thread flushes buffered lookahead frames and calls onFinal.
        val result = latestPartial
        isRecording.set(false)
        return result
    }

    fun cancel() {
        latestPartial = ""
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
        private const val CHUNK_SAMPLES = 1600 // 100ms
    }
}
