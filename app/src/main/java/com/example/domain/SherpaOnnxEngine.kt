package com.example.domain

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.net.Uri
import com.example.data.local.UserPreferences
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
 *  - Zipformer EN 20M streaming (OnlineRecognizer)
 *  - NVIDIA Parakeet-TDT 0.6B v2 English (OfflineRecognizer, nemo_transducer)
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

    private fun hasCompleteOnnxModel(dir: File): Boolean {
        if (!dir.exists() || !dir.isDirectory) return false
        val files = dir.listFiles().orEmpty().filter { it.isFile }
        val hasPart = files.any { it.name.endsWith(".part") && it.length() > 0L }
        if (hasPart) return false
        return files.any { it.extension.equals("onnx", ignoreCase = true) && it.length() > 0L }
    }

    fun resolveModelFolder(language: SpeechLanguage, preferredModelId: String? = null): File? {
        val modelsRoot = File(context.filesDir, "models")
        val candidates = when (language) {
            SpeechLanguage.PERSIAN -> listOf(File(modelsRoot, "fa"))
            SpeechLanguage.ENGLISH -> {
                val zipDir = File(modelsRoot, "en")
                val parakeetDir = File(modelsRoot, "en_parakeet")
                when (preferredModelId) {
                    UserPreferences.PARAKEET_ENGLISH_MODEL_ID -> listOf(parakeetDir, zipDir)
                    UserPreferences.DEFAULT_ENGLISH_MODEL_ID -> listOf(zipDir, parakeetDir)
                    else -> listOf(zipDir, parakeetDir)
                }
            }
            SpeechLanguage.CHINESE -> listOf(File(modelsRoot, "cjk"), File(modelsRoot, "zh"))
            SpeechLanguage.JAPANESE -> listOf(File(modelsRoot, "cjk"), File(modelsRoot, "ja"))
        }
        return candidates.firstOrNull { hasCompleteOnnxModel(it) }
    }

    fun resolveExactModelFolder(language: SpeechLanguage, exactModelId: String?): File? {
        if (exactModelId.isNullOrBlank()) return resolveModelFolder(language)
        val modelsRoot = File(context.filesDir, "models")
        val dir = when (exactModelId) {
            "shenava_fa" -> File(modelsRoot, "fa")
            UserPreferences.DEFAULT_ENGLISH_MODEL_ID -> File(modelsRoot, "en")
            UserPreferences.PARAKEET_ENGLISH_MODEL_ID -> File(modelsRoot, "en_parakeet")
            "sensevoice_cjk" -> File(modelsRoot, "cjk")
            else -> return resolveModelFolder(language)
        }
        return if (hasCompleteOnnxModel(dir)) dir else null
    }

    fun resolveModelDisplayName(language: SpeechLanguage, preferredModelId: String? = null): String {
        val folder = resolveModelFolder(language, preferredModelId)
        return when (folder?.name) {
            "en_parakeet" -> "NVIDIA Parakeet-TDT 0.6B v2"
            "en" -> "Zipformer Streaming EN"
            "fa" -> "Shenava-Koochik v1.5 (RNNT)"
            "cjk", "zh", "ja" -> "SenseVoice Small INT8"
            else -> language.primaryModelName
        }
    }

    fun isStreamingModel(language: SpeechLanguage, preferredModelId: String? = null): Boolean {
        val dir = resolveModelFolder(language, preferredModelId) ?: return false
        if (language != SpeechLanguage.ENGLISH || dir.name != "en") return false
        val files = dir.listFiles().orEmpty()
        val hasEncoder = files.any { it.name.contains("encoder") && it.extension.equals("onnx", true) }
        val hasDecoder = files.any { it.name.contains("decoder") && it.extension.equals("onnx", true) }
        val hasJoiner = files.any { it.name.contains("joiner") && it.extension.equals("onnx", true) }
        return hasEncoder && hasDecoder && hasJoiner
    }

    private fun getOrCreateOnlineRecognizer(
        language: SpeechLanguage,
        preferredModelId: String? = null
    ): OnlineRecognizer = synchronized(engineLock) {
        val dir = resolveModelFolder(language, preferredModelId)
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

    private fun getOrCreateOfflineRecognizer(
        language: SpeechLanguage,
        preferredModelId: String? = null
    ): OfflineRecognizer = synchronized(engineLock) {
        val dir = resolveModelFolder(language, preferredModelId)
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

        val isNemoTransducer = language == SpeechLanguage.PERSIAN || dir.name == "en_parakeet"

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
                    modelType = if (isNemoTransducer) "nemo_transducer" else ""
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
        sampleRate: Int = 16000,
        preferredModelId: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (samples.isEmpty()) error("نمونه صوتی خالی است.")

            if (isStreamingModel(language, preferredModelId)) {
                val recognizer = getOrCreateOnlineRecognizer(language, preferredModelId)
                val stream = recognizer.createStream("")
                try {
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
                val recognizer = getOrCreateOfflineRecognizer(language, preferredModelId)
                // Chunk long audio (> 25s) to keep memory safe on mobile CPUs, especially for Parakeet-TDT
                val maxChunkSamples = sampleRate * 25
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
        language: SpeechLanguage,
        preferredModelId: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val samplesResult = AudioDecoder.decodeToMono16k(context, uri)
        samplesResult.fold(
            onSuccess = { samples -> transcribeSamples(samples, language, 16000, preferredModelId) },
            onFailure = { err -> Result.failure(err) }
        )
    }

    fun startOnlineStream(
        language: SpeechLanguage,
        preferredModelId: String? = null
    ): Pair<OnlineRecognizer, com.k2fsa.sherpa.onnx.OnlineStream>? {
        return if (isStreamingModel(language, preferredModelId)) {
            val rec = getOrCreateOnlineRecognizer(language, preferredModelId)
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
 * sherpa-onnx OnlineRecognizer (Zipformer EN) or buffering PCM for OfflineRecognizer
 * (Shenava Persian, NVIDIA Parakeet-TDT English, SenseVoice Chinese/Japanese) on stop.
 */
class SherpaMicSession(
    private val engine: SherpaOnnxEngine,
    private val language: SpeechLanguage,
    private val preferredModelId: String? = null,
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

                if (engine.isStreamingModel(language, preferredModelId)) {
                    onlinePair = engine.startOnlineStream(language, preferredModelId)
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
                            engine.transcribeSamples(merged, language, sampleRate, preferredModelId)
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
