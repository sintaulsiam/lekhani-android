package com.lekhani.android.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineRecognizer
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig
import com.k2fsa.sherpa.onnx.OnlineStream
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

/**
 * Real Sherpa-ONNX streaming Zipformer backend for the `offlineVoice` flavor.
 *
 * Captures 16 kHz mono PCM from [AudioRecord], streams float samples directly into
 * [OnlineRecognizer], emits live partial transcripts + RMS levels, and releases
 * native recognizer weights on [release].
 */
internal class SherpaOnnxBackend(
    private val onPartial: (String, Float) -> Unit,
    private val onFinal: (String) -> Unit,
    private val onError: (String) -> Unit,
) {
    private var recognizer: OnlineRecognizer? = null
    private var loadedDirPath: String? = null
    private var audioRecord: AudioRecord? = null
    private var workerThread: Thread? = null
    private val isRecording = AtomicBoolean(false)
    private val wasCancelled = AtomicBoolean(false)

    @Volatile
    private var latestPartial: String = ""

    fun isLinked(): Boolean = true

    private fun pickModelFile(dir: File, prefix: String): File? {
        val files = dir.listFiles().orEmpty()
            .filter { it.isFile && it.length() > 0L && it.name.startsWith(prefix) && it.name.endsWith(".onnx") }
        return files.firstOrNull { it.name.contains("int8") } ?: files.firstOrNull()
    }

    private fun ensureRecognizer(modelDir: File): OnlineRecognizer {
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
            decodingMethod = "greedy_search",
        )
        val created = OnlineRecognizer(assetManager = null, config = config)
        recognizer = created
        loadedDirPath = modelDir.absolutePath
        Log.i(TAG, "Loaded Sherpa-ONNX model from ${modelDir.name} (enc=${encoder.name})")
        return created
    }

    @SuppressLint("MissingPermission")
    fun start(modelDir: File, languageTag: String): Boolean {
        stopInternal(emitFinal = false)
        latestPartial = ""

        val rec = try {
            ensureRecognizer(modelDir)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to init Sherpa-ONNX: ${e.message}")
            onError(e.message ?: "Sherpa-ONNX init failed")
            return false
        }

        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuf <= 0) {
            onError("AudioRecord unsupported on this device")
            return false
        }
        val bufferSize = maxOf(minBuf * 2, CHUNK_SAMPLES * 2 * 2)
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize,
            )
        } catch (e: Exception) {
            onError(e.message ?: "Microphone unavailable")
            return false
        }
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            onError("Microphone initialization failed")
            return false
        }

        audioRecord = recorder
        wasCancelled.set(false)
        isRecording.set(true)
        recorder.startRecording()

        val stream: OnlineStream = rec.createStream()
        workerThread = Thread({
            val shortBuf = ShortArray(CHUNK_SAMPLES)
            val floatBuf = FloatArray(CHUNK_SAMPLES)
            var lastText = ""
            try {
                while (isRecording.get()) {
                    val read = recorder.read(shortBuf, 0, shortBuf.size)
                    if (read <= 0) continue
                    var sumSq = 0.0
                    for (i in 0 until read) {
                        val f = shortBuf[i] / 32768f
                        floatBuf[i] = f
                        sumSq += (f * f)
                    }
                    val rms = sqrt(sumSq / read).toFloat().coerceIn(0f, 1f)
                    val samples = if (read == floatBuf.size) floatBuf else floatBuf.copyOf(read)
                    stream.acceptWaveform(samples, SAMPLE_RATE)
                    while (rec.isReady(stream)) {
                        rec.decode(stream)
                    }
                    val text = rec.getResult(stream).text.trim()
                    if (text != lastText) {
                        lastText = text
                        latestPartial = text
                    }
                    onPartial(lastText, rms)

                    if (rec.isEndpoint(stream) && lastText.isNotEmpty()) {
                        isRecording.set(false)
                        break
                    }
                }
                stream.inputFinished()
                while (rec.isReady(stream)) {
                    rec.decode(stream)
                }
                val finalText = rec.getResult(stream).text.trim().ifEmpty { latestPartial }
                latestPartial = finalText
                if (finalText.isNotEmpty() && !wasCancelled.get()) {
                    onFinal(finalText)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Sherpa-ONNX decode error: ${e.message}")
                onError(e.message ?: "Offline decode error")
            } finally {
                runCatching { stream.release() }
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
            }
        }, "lekhani-sherpa-asr").apply {
            isDaemon = true
            start()
        }
        return true
    }

    fun stop(): String {
        val result = latestPartial
        stopInternal(emitFinal = false)
        return result
    }

    fun cancel() {
        wasCancelled.set(true)
        latestPartial = ""
        stopInternal(emitFinal = false)
    }

    fun release() {
        stopInternal(emitFinal = false)
        recognizer?.release()
        recognizer = null
        loadedDirPath = null
    }

    private fun stopInternal(emitFinal: Boolean) {
        isRecording.set(false)
        val t = workerThread
        workerThread = null
        if (t != null && t !== Thread.currentThread()) {
            runCatching { t.join(500L) }
        }
        audioRecord = null
    }

    companion object {
        private const val TAG = "SherpaOnnxBackend"
        private const val SAMPLE_RATE = 16000
        private const val CHUNK_SAMPLES = 1600 // 100ms
    }
}
