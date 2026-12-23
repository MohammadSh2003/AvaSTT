package com.example.domain

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.SpeechLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class ModelFileSpec(
    val fileName: String,
    val url: String
)

data class OfflineModelPackage(
    val id: String,
    val folderName: String,
    val title: String,
    val subtitle: String,
    val supportedLanguages: List<SpeechLanguage>,
    val approxSizeLabel: String,
    val architectureBadge: String,
    val files: List<ModelFileSpec>
)

sealed interface ModelDownloadState {
    data object NotInstalled : ModelDownloadState
    data class Downloading(
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val currentFile: String
    ) : ModelDownloadState
    data class Installed(val totalBytes: Long, val fileCount: Int) : ModelDownloadState
    data class Error(val message: String) : ModelDownloadState
}

/**
 * Manages real on-device storage, OkHttp streaming downloads, manual file import,
 * and deletion for sherpa-onnx offline speech models.
 */
class ModelDownloadManager(private val context: Context) {

    val packages: List<OfflineModelPackage> = listOf(
        OfflineModelPackage(
            id = "shenava_fa",
            folderName = "fa",
            title = "Shenava-Koochik v1.5 (فارسی)",
            subtitle = "مبتنی بر معماری FastConformer RNNT انویدیا، بهینه‌شده برای زبان فارسی و نیم‌فاصله.",
            supportedLanguages = listOf(SpeechLanguage.PERSIAN),
            approxSizeLabel = "~115 MB",
            architectureBadge = "FastConformer • INT8",
            files = listOf(
                ModelFileSpec(
                    "encoder.int8.onnx",
                    "https://huggingface.co/Reza2kn/Shenava-Koochik-v1.5-RNNT-sherpa-onnx/resolve/main/encoder.int8.onnx"
                ),
                ModelFileSpec(
                    "decoder.onnx",
                    "https://huggingface.co/Reza2kn/Shenava-Koochik-v1.5-RNNT-sherpa-onnx/resolve/main/decoder.onnx"
                ),
                ModelFileSpec(
                    "joiner.onnx",
                    "https://huggingface.co/Reza2kn/Shenava-Koochik-v1.5-RNNT-sherpa-onnx/resolve/main/joiner.onnx"
                ),
                ModelFileSpec(
                    "tokens.txt",
                    "https://huggingface.co/Reza2kn/Shenava-Koochik-v1.5-RNNT-sherpa-onnx/resolve/main/tokens.txt"
                )
            )
        ),
        OfflineModelPackage(
            id = "zipformer_en",
            folderName = "en",
            title = "Zipformer EN 20M (انگلیسی سبک)",
            subtitle = "سریع و کم‌حجم برای مکالمه زنده و دیکود آفلاین زبان انگلیسی روی موبایل.",
            supportedLanguages = listOf(SpeechLanguage.ENGLISH),
            approxSizeLabel = "~26 MB",
            architectureBadge = "Zipformer • INT8",
            files = listOf(
                ModelFileSpec(
                    "encoder-epoch-99-avg-1.int8.onnx",
                    "https://huggingface.co/csukuangfj/sherpa-onnx-streaming-zipformer-en-20M-2023-02-17/resolve/main/encoder-epoch-99-avg-1.int8.onnx"
                ),
                ModelFileSpec(
                    "decoder-epoch-99-avg-1.onnx",
                    "https://huggingface.co/csukuangfj/sherpa-onnx-streaming-zipformer-en-20M-2023-02-17/resolve/main/decoder-epoch-99-avg-1.onnx"
                ),
                ModelFileSpec(
                    "joiner-epoch-99-avg-1.int8.onnx",
                    "https://huggingface.co/csukuangfj/sherpa-onnx-streaming-zipformer-en-20M-2023-02-17/resolve/main/joiner-epoch-99-avg-1.int8.onnx"
                ),
                ModelFileSpec(
                    "tokens.txt",
                    "https://huggingface.co/csukuangfj/sherpa-onnx-streaming-zipformer-en-20M-2023-02-17/resolve/main/tokens.txt"
                )
            )
        ),
        OfflineModelPackage(
            id = "sensevoice_cjk",
            folderName = "cjk",
            title = "SenseVoice Small INT8 (چینی + ژاپنی)",
            subtitle = "یک مدل واحد چندزبانه با پشتیبانی از چینی، ژاپنی، انگلیسی و نقطه‌گذاری خودکار. با یک‌بار دانلود برای هر دو زبان فعال می‌شود.",
            supportedLanguages = listOf(SpeechLanguage.CHINESE, SpeechLanguage.JAPANESE),
            approxSizeLabel = "~228 MB",
            architectureBadge = "SenseVoice • INT8",
            files = listOf(
                ModelFileSpec(
                    "model.int8.onnx",
                    "https://huggingface.co/csukuangfj/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8-2025-09-09/resolve/main/model.int8.onnx"
                ),
                ModelFileSpec(
                    "tokens.txt",
                    "https://huggingface.co/csukuangfj/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8-2025-09-09/resolve/main/tokens.txt"
                )
            )
        )
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val activeCalls = ConcurrentHashMap<String, Call>()
    private val cancelledIds = ConcurrentHashMap.newKeySet<String>()

    private val _states = MutableStateFlow<Map<String, ModelDownloadState>>(emptyMap())
    val states: StateFlow<Map<String, ModelDownloadState>> = _states.asStateFlow()

    init {
        refreshAllStates()
    }

    fun getPackageDir(pkg: OfflineModelPackage): File {
        return File(File(context.filesDir, "models"), pkg.folderName)
    }

    fun isLanguageInstalled(language: SpeechLanguage): Boolean {
        val pkg = packages.firstOrNull { language in it.supportedLanguages }
        if (pkg != null && computeInstalledState(pkg) is ModelDownloadState.Installed) {
            return true
        }
        return SherpaOnnxModelRegistry.isModelInstalledLocally(context, language)
    }

    fun refreshAllStates() {
        val current = _states.value
        val updated = packages.associate { pkg ->
            val existing = current[pkg.id]
            if (existing is ModelDownloadState.Downloading) {
                pkg.id to existing
            } else {
                pkg.id to computeInstalledState(pkg)
            }
        }
        _states.value = updated
    }

    private fun computeInstalledState(pkg: OfflineModelPackage): ModelDownloadState {
        val dir = getPackageDir(pkg)
        if (!dir.exists() || !dir.isDirectory) return ModelDownloadState.NotInstalled
        val files = dir.listFiles().orEmpty().filter { it.isFile && !it.name.endsWith(".part") }
        val hasOnnx = files.any { it.extension.equals("onnx", ignoreCase = true) && it.length() > 0 }
        return if (hasOnnx) {
            ModelDownloadState.Installed(
                totalBytes = files.sumOf { it.length() },
                fileCount = files.size
            )
        } else {
            ModelDownloadState.NotInstalled
        }
    }

    suspend fun downloadPackage(pkg: OfflineModelPackage): Result<Unit> = withContext(Dispatchers.IO) {
        cancelledIds.remove(pkg.id)
        val dir = getPackageDir(pkg).apply { mkdirs() }
        updateState(pkg.id, ModelDownloadState.Downloading(0f, 0L, 0L, pkg.files.first().fileName))

        runCatching {
            val totalFiles = pkg.files.size
            var completedFiles = 0

            for (spec in pkg.files) {
                if (cancelledIds.contains(pkg.id)) {
                    throw CancellationException("دانلود لغو شد")
                }
                val dest = File(dir, spec.fileName)
                val part = File(dir, "${spec.fileName}.part")

                val request = Request.Builder()
                    .url(spec.url)
                    .build()

                val call = client.newCall(request)
                activeCalls[pkg.id] = call

                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        error("خطا در دریافت ${spec.fileName} (کد ${response.code}). می‌توانید فایل را دستی هم وارد کنید.")
                    }
                    val body = response.body ?: error("پاسخ خالی از سرور")
                    val fileTotal = body.contentLength().coerceAtLeast(0L)
                    var fileRead = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(part).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var read: Int
                            while (input.read(buffer).also { read = it } != -1) {
                                if (cancelledIds.contains(pkg.id)) {
                                    throw CancellationException("دانلود لغو شد")
                                }
                                output.write(buffer, 0, read)
                                fileRead += read
                                val fileFrac = if (fileTotal > 0L) fileRead.toFloat() / fileTotal else 0.5f
                                val overall = ((completedFiles + fileFrac) / totalFiles).coerceIn(0f, 0.99f)
                                updateState(
                                    pkg.id,
                                    ModelDownloadState.Downloading(
                                        progress = overall,
                                        downloadedBytes = fileRead,
                                        totalBytes = fileTotal,
                                        currentFile = spec.fileName
                                    )
                                )
                            }
                        }
                    }
                }

                if (dest.exists()) dest.delete()
                if (!part.renameTo(dest)) {
                    part.copyTo(dest, overwrite = true)
                    part.delete()
                }
                completedFiles++
            }

            activeCalls.remove(pkg.id)
            updateState(pkg.id, computeInstalledState(pkg))
        }.onFailure { err ->
            activeCalls.remove(pkg.id)
            // Clean partial downloads
            dir.listFiles()?.filter { it.name.endsWith(".part") }?.forEach { it.delete() }
            if (err is CancellationException || cancelledIds.contains(pkg.id)) {
                updateState(pkg.id, computeInstalledState(pkg))
            } else {
                updateState(
                    pkg.id,
                    ModelDownloadState.Error(err.localizedMessage ?: "خطا در دانلود مدل")
                )
            }
        }
    }

    fun cancelDownload(packageId: String) {
        cancelledIds.add(packageId)
        activeCalls.remove(packageId)?.cancel()
        val pkg = packages.firstOrNull { it.id == packageId }
        if (pkg != null) {
            updateState(packageId, computeInstalledState(pkg))
        }
    }

    suspend fun importLocalFiles(pkg: OfflineModelPackage, uris: List<Uri>): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = getPackageDir(pkg).apply { mkdirs() }
                var copied = 0
                for (uri in uris) {
                    val fileName = resolveFileName(uri) ?: "model_file_$copied.onnx"
                    val target = File(dir, fileName)
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(target).use { output ->
                            input.copyTo(output)
                        }
                    }
                    copied++
                }
                updateState(pkg.id, computeInstalledState(pkg))
                copied
            }
        }

    fun deletePackage(pkg: OfflineModelPackage) {
        cancelDownload(pkg.id)
        val dir = getPackageDir(pkg)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
        updateState(pkg.id, ModelDownloadState.NotInstalled)
    }

    fun getTotalInstalledBytes(): Long {
        return packages.sumOf { pkg ->
            val st = _states.value[pkg.id]
            if (st is ModelDownloadState.Installed) st.totalBytes else 0L
        }
    }

    private fun resolveFileName(uri: Uri): String? {
        var name: String? = null
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && !cursor.isNull(idx)) name = cursor.getString(idx)
                }
            }
        return name
    }

    private fun updateState(id: String, state: ModelDownloadState) {
        _states.value = _states.value.toMutableMap().apply { put(id, state) }
    }
}

fun formatBytesMb(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) "%.1f MB".format(mb) else "${(bytes / 1024L).coerceAtLeast(1)} KB"
}
