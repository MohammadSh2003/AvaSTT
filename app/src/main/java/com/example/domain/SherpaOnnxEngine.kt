package com.example.domain

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.net.Uri
import com.example.data.model.SpeechLanguage
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineSenseVoiceModelConfig
import com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineRecognizer
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

/**
 * Real on-device speech-to-text inference powered by k2-fsa sherpa-onnx.
 * Supports:
 *  - Zipformer EN streaming (OnlineRecognizer)
 *  - Shenava-Koochik v1.5 RNNT Persian (OfflineRecognizer, nemo_transducer)
 *  - SenseVoice Small INT8 Chinese & Japanese (OfflineRecognizer, senseVoice)
 */
class SherpaOnnxEngine(private val context: Context) {

    private val engineLock = Any()

    @Volatile
    private var cachedOnlineKey: String? = null
    @Volatile
    private var cachedOnlineRecognizer: OnlineRecognizer? = null

    @Volatile
    private var cachedOfflineKey: String? = null
    @Volatile
    private var cachedOfflineRecognizer: OfflineRecognizer? = null

    fun resolveModelFolder(language: SpeechLanguage): File? {
        val modelsRoot = File(context.filesDir, "models")
        val candidates = when (language) {
            SpeechLanguage.PERSIAN -> listOf(File(modelsRoot, "fa"))
            SpeechLanguage.ENGLISH -> listOf(File(modelsRoot, "en"))
            SpeechLanguage.CHINESE -> listOf(File(modelsRoot, "cjk"), File(modelsRoot, "zh"))
            SpeechLanguage.JAPANESE -> listOf(File(modelsRoot, "cjk"), File(modelsRoot, "ja"))
        }
        return candidates.firstOrNull { dir ->
            dir.exists() && dir.isDirectory &&
                dir.listFiles().orEmpty().any {
                    it.isFile && it.extension.equals("onnx", ignoreCase = true) && it.length() > 0
                }
        }
    }

    fun isStreamingModel(language: SpeechLanguage): Boolean {
        val dir = resolveModelFolder(language) ?: return false
        val files = dir.listFiles().orEmpty()
        val hasEncoder = files.any { it.name.contains("encoder") && it.extension.equals("onnx", true) }
        val hasDecoder = files.any { it.name.contains("decoder") && it.extension.equals("onnx", true) }
        val hasJoiner = files.any { it.name.contains("joiner") && it.extension.equals("onnx", true) }
        return language == SpeechLanguage.ENGLISH && hasEncoder && hasDecoder && hasJoiner
    }

    private fun getOrCreateOnlineRecognizer(language: SpeechLanguage): OnlineRecognizer = synchronized(engineLock) {
        val dir = resolveModelFolder(language)
            ?: error("مدل آفلاین زبان ${language.displayNameFa} دانلود نشده است.")
        val key = "${language.code}:${dir.absolutePath}"
        cachedOnlineRecognizer?.let { if (cachedOnlineKey == key) return it }

        cachedOnlineRecognizer?.release()
        cachedOnlineRecognizer = null

        val files = dir.listFiles().orEmpty()
        val encoder = files.firstOrNull { it.name.contains("encoder") && it.extension.equals("onnx", true) }?.absolutePath
            ?: error("فایل encoder.onnx پیدا نشد.")
        val decoder = files.firstOrNull { it.name.contains("decoder") && it.extension.equals("onnx", true) }?.absolutePath
            ?: error("فایل decoder.onnx پیدا نشد.")
        val joiner = files.firstOrNull { it.name.contains("joiner") && it.extension.equals("onnx", true) }?.absolutePath
            ?: error("فایل joiner.onnx پیدا نشد.")
        val tokens = files.firstOrNull { it.name.equals("tokens.txt", true) }?.absolutePath
            ?: error("فایل tokens.txt پیدا نشد.")

        val config = OnlineRecognizerConfig(
            featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80),
            modelConfig = OnlineModelConfig(
                transducer = OnlineTransducerModelConfig(
                    encoder = encoder,
                    decoder = decoder,
                    joiner = joiner
                ),
                tokens = tokens,
                numThreads = 2,
                debug = false,
                provider = "cpu"
            ),
            enableEndpoint = false,
            decodingMethod = "greedy_search"
        )
        return OnlineRecognizer(assetManager = null, config = config).also {
            cachedOnlineKey = key
            cachedOnlineRecognizer = it
        }
    }

    private fun getOrCreateOfflineRecognizer(language: SpeechLanguage): OfflineRecognizer = synchronized(engineLock) {
        val dir = resolveModelFolder(language)
            ?: error("مدل آفلاین زبان ${language.displayNameFa} دانلود نشده است.")
        val key = "${language.code}:${dir.absolutePath}"
        cachedOfflineRecognizer?.let { if (cachedOfflineKey == key) return it }

        cachedOfflineRecognizer?.release()
        cachedOfflineRecognizer = null

        val files = dir.listFiles().orEmpty()
        val tokens = files.firstOrNull { it.name.equals("tokens.txt", true) }?.absolutePath
            ?: error("فایل tokens.txt در پوشه مدل پیدا نشد.")

        val singleModel = files.firstOrNull {
            (it.name.equals("model.int8.onnx", true) || it.name.equals("model.onnx", true))
        }?.absolutePath

        val encoder = files.firstOrNull { it.name.contains("encoder") && it.extension.equals("onnx", true) }?.absolutePath
        val decoder = files.firstOrNull { it.name.contains("decoder") && it.extension.equals("onnx", true) }?.absolutePath
        val joiner = files.firstOrNull { it.name.contains("joiner") && it.extension.equals("onnx", true) }?.absolutePath

        val modelConfig = when {
            language == SpeechLanguage.CHINESE || language == SpeechLanguage.JAPANESE -> {
                val modelPath = singleModel ?: error("فایل model.int8.onnx برای SenseVoice پیدا نشد.")
                OfflineModelConfig(
                    senseVoice = OfflineSenseVoiceModelConfig(
                        model = modelPath,
                        language = language.code,
                        useInverseTextNormalization = true
                    ),
                    tokens = tokens,
                    numThreads = 2,
                    debug = false,
                    provider = "cpu"
                )
            }
            encoder != null && decoder != null && joiner != null -> {
                OfflineModelConfig(
                    transducer = OfflineTransducerModelConfig(
                        encoder = encoder,
                        decoder = decoder,
                        joiner = joiner
                    ),
                    tokens = tokens,
                    numThreads = 2,
                    debug = false,
                    provider = "cpu",
                    modelType = if (language == SpeechLanguage.PERSIAN) "nemo_transducer" else ""
                )
            }
            singleModel != null -> {
                OfflineModelConfig(
                    senseVoice = OfflineSenseVoiceModelConfig(
                        model = singleModel,
                        language = "auto",
                        useInverseTextNormalization = true
                    ),
                    tokens = tokens,
                    numThreads = 2,
                    debug = false,
                    provider = "cpu"
                )
            }
            else -> error("فایل‌های ONNX مدل ${language.displayNameFa} کامل نیستند.")
        }

        val config = OfflineRecognizerConfig(
            featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80),
            modelConfig = modelConfig,
            decodingMethod = "greedy_search"
        )
        return OfflineRecognizer(assetManager = null, config = config).also {
            cachedOfflineKey = key
            cachedOfflineRecognizer = it
        }
    }

    suspend fun transcribeSamples(
        samples: FloatArray,
        language: SpeechLanguage,
        sampleRate: Int = 16000
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (samples.isEmpty()) error("نمونه صوتی خالی است.")

            if (isStreamingModel(language)) {
                val recognizer = getOrCreateOnlineRecognizer(language)
                val stream = recognizer.createStream("")
                try {
                    // Feed in 0.5-second chunks so streaming models stay responsive and accurate
                    val chunkSize = sampleRate / 2
                    var offset = 0
                    while (offset < samples.size) {
                        val end = (offset + chunkSize).coerceAtMost(samples.size)
                        val slice = samples.copyOfRange(offset, end)
                        stream.acceptWaveform(slice, sampleRate)
                        while (recognizer.isReady(stream)) {
                            recognizer.decode(stream)
                        }
                        offset = end
                    }
                    // Tail padding flushes final tokens cleanly
                    val tailPadding = FloatArray((sampleRate * 0.6).toInt())
                    stream.acceptWaveform(tailPadding, sampleRate)
                    stream.inputFinished()
                    while (recognizer.isReady(stream)) {
                        recognizer.decode(stream)
                    }
                    recognizer.getResult(stream).text.trim()
                } finally {
                    stream.release()
                }
            } else {
                val recognizer = getOrCreateOfflineRecognizer(language)
                // Chunk long audio (> 28s) to keep memory safe on mobile CPUs
                val maxChunkSamples = sampleRate * 28
                val parts = mutableListOf<String>()
                var offset = 0
                while (offset < samples.size) {
                    val end = (offset + maxChunkSamples).coerceAtMost(samples.size)
                    val slice = if (offset == 0 && end == samples.size) {
                        samples
                    } else {
                        samples.copyOfRange(offset, end)
                    }
                    val stream = recognizer.createStream()
                    try {
                        stream.acceptWaveform(slice, sampleRate)
                        recognizer.decode(stream)
                        val text = recognizer.getResult(stream).text.trim()
                        if (text.isNotEmpty()) parts.add(text)
                    } finally {
                        stream.release()
                    }
                    offset = end
                }
                parts.joinToString(" ").trim()
            }
        }
    }

    suspend fun transcribeMediaUri(
        uri: Uri,
        language: SpeechLanguage
    ): Result<String> = withContext(Dispatchers.IO) {
        val samplesResult = AudioDecoder.decodeToMono16k(context, uri)
        samplesResult.fold(
            onSuccess = { samples -> transcribeSamples(samples, language, 16000) },
            onFailure = { err -> Result.failure(err) }
        )
    }

    fun startOnlineStream(language: SpeechLanguage): Pair<OnlineRecognizer, com.k2fsa.sherpa.onnx.OnlineStream>? {
        return if (isStreamingModel(language)) {
            val rec = getOrCreateOnlineRecognizer(language)
            val stream = rec.createStream("")
            rec to stream
        } else {
            null
        }
    }

    fun release() = synchronized(engineLock) {
        try {
            cachedOnlineRecognizer?.release()
        } catch (_: Exception) {
        }
        try {
            cachedOfflineRecognizer?.release()
        } catch (_: Exception) {
        }
        cachedOnlineRecognizer = null
        cachedOfflineRecognizer = null
        cachedOnlineKey = null
        cachedOfflineKey = null
    }
}

/**
 * Captures real 16kHz mono PCM audio from Android's microphone using AudioRecord,
 * feeding live RMS amplitude to the Walkman orb and either streaming directly to
 * sherpa-onnx OnlineRecognizer or buffering PCM for OfflineRecognizer on stop.
 */
class SherpaMicSession(
    private val engine: SherpaOnnxEngine,
    private val language: SpeechLanguage,
    private val onRmsLevel: (Float) -> Unit,
    private val onPartialText: (String) -> Unit,
    private val onFinalText: (String) -> Unit,
    private val onError: (String) -> Unit
) {
    private val isRunning = AtomicBoolean(false)
    private val isCancelled = AtomicBoolean(false)
    private var workerThread: Thread? = null

    @SuppressLint("MissingPermission")
    fun start() {
        if (isRunning.getAndSet(true)) return
        isCancelled.set(false)

        workerThread = Thread {
            val sampleRate = 16_000
            val minBufBytes = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(sampleRate / 5 * 2)

            var audioRecord: AudioRecord? = null
            var onlinePair: Pair<OnlineRecognizer, com.k2fsa.sherpa.onnx.OnlineStream>? = null
            val recordedChunks = mutableListOf<FloatArray>()

            try {
                audioRecord = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBufBytes * 2
                )
                if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
                    if (!isCancelled.get()) onError("میکروفون دستگاه آماده نشد.")
                    return@Thread
                }

                // Initialize streaming recognizer explicitly if this language uses a streaming model (e.g., Zipformer EN)
                if (engine.isStreamingModel(language)) {
                    onlinePair = engine.startOnlineStream(language)
                }
                audioRecord.startRecording()

                val shortBuf = ShortArray(1600) // 100ms chunks
                var lastPartial = ""

                while (isRunning.get() && !isCancelled.get()) {
                    val read = audioRecord.read(shortBuf, 0, shortBuf.size)
                    if (read <= 0) continue

                    val floats = FloatArray(read)
                    var sumSq = 0.0
                    for (i in 0 until read) {
                        val s = shortBuf[i] / 32768f
                        floats[i] = s
                        sumSq += s * s
                    }
                    val rms = sqrt(sumSq / read).toFloat()
                    onRmsLevel((rms * 5.2f).coerceIn(0f, 1f))

                    if (onlinePair != null) {
                        val (rec, stream) = onlinePair
                        stream.acceptWaveform(floats, sampleRate)
                        while (rec.isReady(stream)) {
                            rec.decode(stream)
                        }
                        val text = rec.getResult(stream).text.trim()
                        if (text.isNotEmpty() && text != lastPartial) {
                            lastPartial = text
                            onPartialText(text)
                        }
                    } else {
                        recordedChunks.add(floats)
                    }
                }

                if (isCancelled.get()) return@Thread

                // Finish & decode
                onRmsLevel(0f)
                if (onlinePair != null) {
                    val (rec, stream) = onlinePair
                    stream.acceptWaveform(FloatArray((sampleRate * 0.5).toInt()), sampleRate)
                    stream.inputFinished()
                    while (rec.isReady(stream)) {
                        rec.decode(stream)
                    }
                    val finalText = rec.getResult(stream).text.trim()
                    if (!isCancelled.get()) {
                        if (finalText.isNotEmpty()) {
                            onFinalText(finalText)
                        } else {
                            onError("صدایی تشخیص داده نشد، واضح‌تر صحبت کنید.")
                        }
                    }
                } else {
                    val totalSize = recordedChunks.sumOf { it.size }
                    if (totalSize < sampleRate / 4) {
                        if (!isCancelled.get()) onError("ضبط خیلی کوتاه بود، دوباره تلاش کنید.")
                    } else {
                        val merged = FloatArray(totalSize)
                        var pos = 0
                        for (chunk in recordedChunks) {
                            chunk.copyInto(merged, pos)
                            pos += chunk.size
                        }
                        onPartialText("در حال تبدیل آفلاین صدا به متن...")
                        val result = kotlinx.coroutines.runBlocking {
                            engine.transcribeSamples(merged, language, sampleRate)
                        }
                        if (!isCancelled.get()) {
                            result.onSuccess { text ->
                                if (text.isNotBlank()) onFinalText(text)
                                else onError("متنی از صدا تشخیص داده نشد.")
                            }.onFailure { err ->
                                onError(err.localizedMessage ?: "خطا در پردازش مدل آفلاین.")
                            }
                        }
                    }
                }
            } catch (ex: Exception) {
                if (!isCancelled.get()) {
                    onError(ex.localizedMessage ?: "خطا در ضبط یا پردازش آفلاین صدا.")
                }
            } finally {
                isRunning.set(false)
                onRmsLevel(0f)
                try {
                    onlinePair?.second?.release()
                } catch (_: Exception) {
                }
                try {
                    if (audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        audioRecord.stop()
                    }
                    audioRecord?.release()
                } catch (_: Exception) {
                }
            }
        }.apply {
            name = "AvaSherpaMicThread"
            start()
        }
    }

    fun stopAndTranscribe() {
        isRunning.set(false)
    }

    fun cancel() {
        isCancelled.set(true)
        isRunning.set(false)
        workerThread?.interrupt()
    }
}
