package com.example.domain

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.data.model.SourceType
import com.example.data.model.SpeechLanguage
import java.io.File

data class ImportedMediaMetadata(
    val displayName: String,
    val mimeType: String?,
    val durationSeconds: Int,
    val fileSizeBytes: Long,
    val sourceType: SourceType
)

/**
 * Checks local sherpa-onnx model directories on disk.
 * To bundle or download real ONNX models, place them in:
 *  - filesDir/models/fa (Shenava-Koochik-v1.5 RNNT sherpa-onnx)
 *  - filesDir/models/en (sherpa-onnx-streaming-zipformer-en)
 *  - filesDir/models/zh (sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8)
 *  - filesDir/models/ja (sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8 or zipformer-ja)
 */
object SherpaOnnxModelRegistry {
    fun getModelDir(context: Context, language: SpeechLanguage): File {
        return File(File(context.filesDir, "models"), language.code)
    }

    fun isModelInstalledLocally(context: Context, language: SpeechLanguage): Boolean {
        val dir = getModelDir(context, language)
        if (!dir.exists() || !dir.isDirectory) return false
        val files = dir.listFiles().orEmpty()
        return files.any { it.extension.equals("onnx", ignoreCase = true) }
    }
}

/**
 * Extracts real metadata from imported audio, video, and Telegram voice files (.ogg/.opus/.m4a/.mp3/.wav/.mp4).
 */
object MediaFileInspector {
    fun inspect(context: Context, uri: Uri): ImportedMediaMetadata {
        var displayName = "فایل صوتی"
        var fileSize = 0L
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri)

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        displayName = cursor.getString(nameIdx)
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        fileSize = cursor.getLong(sizeIdx)
                    }
                }
            }

        var durationSec = 0
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            durationSec = (durationMs / 1000L).toInt().coerceAtLeast(0)
        } catch (_: Exception) {
            // Some containers like raw opus/ogg may fail duration extraction on older APIs
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        val lowerName = displayName.lowercase()
        val sourceType = when {
            lowerName.endsWith(".ogg") || lowerName.endsWith(".opus") || lowerName.contains("telegram") ->
                SourceType.TELEGRAM_VOICE
            mimeType?.startsWith("video/") == true ||
                lowerName.endsWith(".mp4") || lowerName.endsWith(".mkv") || lowerName.endsWith(".mov") || lowerName.endsWith(".webm") ->
                SourceType.VIDEO_FILE
            else -> SourceType.AUDIO_FILE
        }

        return ImportedMediaMetadata(
            displayName = displayName,
            mimeType = mimeType,
            durationSeconds = durationSec,
            fileSizeBytes = fileSize,
            sourceType = sourceType
        )
    }
}

/**
 * Live local microphone transcription using Android SpeechRecognizer with EXTRA_PREFER_OFFLINE = true.
 * Also reports live RMS amplitude (0f..1f) for the Walkman circular wave visualizer.
 */
class AndroidLocalSpeechController(
    private val context: Context,
    private val onRmsLevel: (Float) -> Unit,
    private val onPartialText: (String) -> Unit,
    private val onFinalText: (String) -> Unit,
    private val onError: (String) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null

    val isAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(context)

    fun start(language: SpeechLanguage) {
        stop()
        if (!isAvailable) {
            onError("سرویس تشخیص گفتار دستگاه در دسترس نیست. می‌توانید مدل آفلاین ${language.primaryModelName} را اضافه کنید.")
            return
        }

        val sr = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {
                // Typical SpeechRecognizer RMS ranges roughly -2dB to +10dB
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                onRmsLevel(normalized)
            }

            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                onRmsLevel(0f)
            }

            override fun onError(error: Int) {
                onRmsLevel(0f)
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "خطا در دریافت صدا از میکروفون"
                    SpeechRecognizer.ERROR_NO_MATCH -> "صدایی تشخیص داده نشد، دوباره تلاش کنید"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "مدت سکوت طولانی شد، ضبط متوقف شد"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "دسترسی به میکروفون داده نشده است"
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "پک آفلاین زبان ${language.displayNameFa} در دستگاه نصب نیست یا اتصال برقرار نشد"
                    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                        "مدل آفلاین زبان ${language.displayNameFa} روی این دستگاه نصب نشده است"
                    else -> "خطا در تشخیص گفتار (کد $error)"
                }
                onError(msg)
            }

            override fun onResults(results: Bundle?) {
                onRmsLevel(0f)
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (text.isNotBlank()) {
                    onFinalText(text)
                } else {
                    onError("متنی از صدا استخراج نشد.")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    onPartialText(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }
        sr.startListening(intent)
    }

    fun stopListeningAndWait() {
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
    }

    fun stop() {
        try {
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            recognizer = null
            onRmsLevel(0f)
        }
    }
}
