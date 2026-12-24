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
    val url: String,
    val approxSizeBytes: Long = 0L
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
) {
    val approxTotalBytes: Long
        get() = files.sumOf { it.approxSizeBytes }
}

sealed interface ModelDownloadState {
    data object NotInstalled : ModelDownloadState
    data class Downloading(
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val currentFile: String
    ) : ModelDownloadState
    data class Paused(
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val currentFile: String
    ) : ModelDownloadState
    data class Installed(val totalBytes: Long, val fileCount: Int) : ModelDownloadState
    data class Error(
        val message: String,
        val downloadedBytes: Long = 0L,
        val totalBytes: Long = 0L
    ) : ModelDownloadState
}

/**
 * Manages real on-device storage, resumable OkHttp downloads (HTTP Range),
 * manual file import, and deletion for sherpa-onnx offline speech models.
 */
class ModelDownloadManager(private val context: Context) {

    val packages: List<OfflineModelPackage> = listOf(
        OfflineModelPackage(
            id = "shenava_fa",
            folderName = "fa",
            title = "Shenava-Koochik v1.5 (فارسی)",
            subtitle = "مبتنی بر معماری FastConformer RNNT انویدیا، بهینه‌شده برای زبان فارسی و نیم‌فاصله.",
            supportedLanguages = listOf(SpeechLanguage.PERSIAN),
            approxSizeLabel = "~146 MB",
            architectureBadge = "FastConformer • INT8",
            files = listOf(
                ModelFileSpec(
                    "encoder.int8.onnx",
                    "https://huggingface.co/Reza2kn/Shenava-Koochik-v1.5-RNNT-sherpa-onnx/resolve/main/encoder.int8.onnx",
                    approxSizeBytes = 131_342_912L
                ),
                ModelFileSpec(
                    "decoder.onnx",
                    "https://huggingface.co/Reza2kn/Shenava-Koochik-v1.5-RNNT-sherpa-onnx/resolve/main/decoder.onnx",
                    approxSizeBytes = 15_753_418L
                ),
                ModelFileSpec(
                    "joiner.onnx",
                    "https://huggingface.co/Reza2kn/Shenava-Koochik-v1.5-RNNT-sherpa-onnx/resolve/main/joiner.onnx",
                    approxSizeBytes = 5_584_366L
                ),
                ModelFileSpec(
                    "tokens.txt",
                    "https://huggingface.co/Reza2kn/Shenava-Koochik-v1.5-RNNT-sherpa-onnx/resolve/main/tokens.txt",
                    approxSizeBytes = 12_236L
                )
            )
        ),
        OfflineModelPackage(
            id = "zipformer_en",
            folderName = "en",
            title = "Zipformer EN 20M (انگلیسی سبک)",
            subtitle = "سریع و کم‌حجم برای مکالمه زنده کلمه‌به‌کلمه و دیکود آفلاین زبان انگلیسی روی موبایل.",
            supportedLanguages = listOf(SpeechLanguage.ENGLISH),
            approxSizeLabel = "~43 MB",
            architectureBadge = "Zipformer • INT8 • Streaming",
            files = listOf(
                ModelFileSpec(
                    "encoder-epoch-99-avg-1.int8.onnx",
                    "https://huggingface.co/csukuangfj/sherpa-onnx-streaming-zipformer-en-20M-2023-02-17/resolve/main/encoder-epoch-99-avg-1.int8.onnx",
                    approxSizeBytes = 42_845_182L
                ),
                ModelFileSpec(
                    "decoder-epoch-99-avg-1.onnx",
                    "https://huggingface.co/csukuangfj/sherpa-onnx-streaming-zipformer-en-20M-2023-02-17/resolve/main/decoder-epoch-99-avg-1.onnx",
                    approxSizeBytes = 2_092_272L
                ),
                ModelFileSpec(
                    "joiner-epoch-99-avg-1.int8.onnx",
                    "https://huggingface.co/csukuangfj/sherpa-onnx-streaming-zipformer-en-20M-2023-02-17/resolve/main/joiner-epoch-99-avg-1.int8.onnx",
                    approxSizeBytes = 259_572L
                ),
                ModelFileSpec(
                    "tokens.txt",
                    "https://huggingface.co/csukuangfj/sherpa-onnx-streaming-zipformer-en-20M-2023-02-17/resolve/main/tokens.txt",
                    approxSizeBytes = 5_048L
                )
            )
        ),
        OfflineModelPackage(
            id = "parakeet_en",
            folderName = "en_parakeet",
            title = "NVIDIA Parakeet-TDT 0.6B v2 (انگلیسی دقیق)",
            subtitle = "مدل پرچمدار انویدیا با دقت بسیار بالا، نقطه‌گذاری و حروف بزرگ خودکار برای انگلیسی. با قابلیت توقف و ادامه دانلود.",
            supportedLanguages = listOf(SpeechLanguage.ENGLISH),
            approxSizeLabel = "~631 MB",
            architectureBadge = "Parakeet-TDT • INT8",
            files = listOf(
                ModelFileSpec(
                    "encoder.int8.onnx",
                    "https://huggingface.co/csukuangfj/sherpa-onnx-nemo-parakeet-tdt-0.6b-v2-int8/resolve/main/encoder.int8.onnx",
                    approxSizeBytes = 652_282_309L
                ),
                ModelFileSpec(
                    "decoder.int8.onnx",
                    "https://huggingface.co/csukuangfj/sherpa-onnx-nemo-parakeet-tdt-0.6b-v2-int8/resolve/main/decoder.int8.onnx",
                    approxSizeBytes = 7_257_753L
                ),
                ModelFileSpec(
                    "joiner.int8.onnx",
                    "https://huggingface.co/csukuangfj/sherpa-onnx-nemo-parakeet-tdt-0.6b-v2-int8/resolve/main/joiner.int8.onnx",
                    approxSizeBytes = 1_739_080L
                ),
                ModelFileSpec(
                    "tokens.txt",
                    "https://huggingface.co/csukuangfj/sherpa-onnx-nemo-parakeet-tdt-0.6b-v2-int8/resolve/main/tokens.txt",
                    approxSizeBytes = 9_384L
                )
            )
        ),
        OfflineModelPackage(
            id = "sensevoice_cjk",
            folderName = "cjk",
            title = "SenseVoice Small INT8 (چینی + ژاپنی)",
            subtitle = "یک مدل واحد چندزبانه با پشتیبانی از چینی، ژاپنی، انگلیسی و نقطه‌گذاری خودکار. با یک‌بار دانلود برای هر دو زبان فعال می‌شود.",
            supportedLanguages = listOf(SpeechLanguage.CHINESE, SpeechLanguage.JAPANESE),
            approxSizeLabel = "~226 MB",
            architectureBadge = "SenseVoice • INT8",
            files = listOf(
                ModelFileSpec(
                    "model.int8.onnx",
                    "https://huggingface.co/csukuangfj/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8-2025-09-09/resolve/main/model.int8.onnx",
                    approxSizeBytes = 237_115_547L
                ),
                ModelFileSpec(
                    "tokens.txt",
                    "https://huggingface.co/csukuangfj/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8-2025-09-09/resolve/main/tokens.txt",
                    approxSizeBytes = 315_894L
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
    private val pausedIds = ConcurrentHashMap.newKeySet<String>()

    private val _states = MutableStateFlow<Map<String, ModelDownloadState>>(emptyMap())
    val states: StateFlow<Map<String, ModelDownloadState>> = _states.asStateFlow()

    init {
        refreshAllStates()
    }

    fun getPackageById(id: String): OfflineModelPackage? = packages.firstOrNull { it.id == id }

    fun getPackageDir(pkg: OfflineModelPackage): File {
        return File(File(context.filesDir, "models"), pkg.folderName)
    }

    fun isPackageInstalled(packageId: String): Boolean {
        val pkg = getPackageById(packageId) ?: return false
        return computeState(pkg) is ModelDownloadState.Installed
    }

    fun isLanguageInstalled(language: SpeechLanguage, preferredEnglishModelId: String? = null): Boolean {
        if (language == SpeechLanguage.ENGLISH && !preferredEnglishModelId.isNullOrBlank()) {
            if (isPackageInstalled(preferredEnglishModelId)) return true
        }
        val anyPkgInstalled = packages
            .filter { language in it.supportedLanguages }
            .any { computeState(it) is ModelDownloadState.Installed }
        return anyPkgInstalled || SherpaOnnxModelRegistry.isModelInstalledLocally(context, language)
    }

    fun refreshAllStates() {
        val current = _states.value
        val updated = packages.associate { pkg ->
            val existing = current[pkg.id]
            if (existing is ModelDownloadState.Downloading) {
                pkg.id to existing
            } else {
                pkg.id to computeState(pkg)
            }
        }
        _states.value = updated
    }

    private fun computePartialBytes(pkg: OfflineModelPackage, dir: File): Triple<Long, Long, String> {
        var downloaded = 0L
        var activeFileName = ""
        for (spec in pkg.files) {
            val dest = File(dir, spec.fileName)
            val part = File(dir, "${spec.fileName}.part")
            when {
                dest.exists() && dest.length() > 0L && !part.exists() -> {
                    downloaded += dest.length()
                }
                part.exists() && part.length() > 0L -> {
                    downloaded += part.length()
                    if (activeFileName.isEmpty()) {
                        activeFileName = spec.fileName
                    }
                }
                else -> {
                    if (activeFileName.isEmpty()) {
                        activeFileName = spec.fileName
                    }
                }
            }
        }
        val total = pkg.approxTotalBytes.coerceAtLeast(downloaded)
        val displayFile = activeFileName.ifEmpty { pkg.files.firstOrNull()?.fileName.orEmpty() }
        return Triple(downloaded, total, displayFile)
    }

    private fun computeState(pkg: OfflineModelPackage): ModelDownloadState {
        val dir = getPackageDir(pkg)
        if (!dir.exists() || !dir.isDirectory) return ModelDownloadState.NotInstalled
        val allFiles = dir.listFiles().orEmpty().filter { it.isFile }
        val partFiles = allFiles.filter { it.name.endsWith(".part") && it.length() > 0L }
        val finishedFiles = allFiles.filter { !it.name.endsWith(".part") && it.length() > 0L }

        // If any .part file is still present, the download is incomplete/paused
        if (partFiles.isNotEmpty()) {
            val (downloaded, total, currentFile) = computePartialBytes(pkg, dir)
            val progress = if (total > 0L) (downloaded.toFloat() / total).coerceIn(0f, 0.99f) else 0f
            return ModelDownloadState.Paused(
                progress = progress,
                downloadedBytes = downloaded,
                totalBytes = total,
                currentFile = currentFile
            )
        }

        // Check if all expected files are already finished vs partial subset left from a previous pause
        val expectedFinishedCount = pkg.files.count { File(dir, it.fileName).let { f -> f.exists() && f.length() > 0L } }
        val hasOnnx = finishedFiles.any { it.extension.equals("onnx", ignoreCase = true) }

        return when {
            expectedFinishedCount == pkg.files.size -> ModelDownloadState.Installed(
                totalBytes = finishedFiles.sumOf { it.length() },
                fileCount = finishedFiles.size
            )
            expectedFinishedCount > 0 && !hasOnnx -> {
                val (downloaded, total, currentFile) = computePartialBytes(pkg, dir)
                val progress = if (total > 0L) (downloaded.toFloat() / total).coerceIn(0f, 0.99f) else 0f
                ModelDownloadState.Paused(
                    progress = progress,
                    downloadedBytes = downloaded,
                    totalBytes = total,
                    currentFile = currentFile
                )
            }
            expectedFinishedCount > 0 && expectedFinishedCount < pkg.files.size &&
                pkg.files.any { it.fileName.endsWith(".txt") && !File(dir, it.fileName).exists() } -> {
                val (downloaded, total, currentFile) = computePartialBytes(pkg, dir)
                val progress = if (total > 0L) (downloaded.toFloat() / total).coerceIn(0f, 0.99f) else 0f
                ModelDownloadState.Paused(
                    progress = progress,
                    downloadedBytes = downloaded,
                    totalBytes = total,
                    currentFile = currentFile
                )
            }
            hasOnnx -> ModelDownloadState.Installed(
                totalBytes = finishedFiles.sumOf { it.length() },
                fileCount = finishedFiles.size
            )
            else -> ModelDownloadState.NotInstalled
        }
    }

    suspend fun downloadPackage(pkg: OfflineModelPackage): Result<Unit> = withContext(Dispatchers.IO) {
        pausedIds.remove(pkg.id)
        val dir = getPackageDir(pkg).apply { mkdirs() }
        val (initialDone, initialTotal, initialFile) = computePartialBytes(pkg, dir)
        val initialProgress = if (initialTotal > 0L) (initialDone.toFloat() / initialTotal).coerceIn(0f, 0.99f) else 0f
        updateState(
            pkg.id,
            ModelDownloadState.Downloading(
                progress = initialProgress,
                downloadedBytes = initialDone,
                totalBytes = initialTotal,
                currentFile = initialFile
            )
        )

        runCatching {
            var completedFilesBytes = 0L
            val approxTotal = pkg.approxTotalBytes.coerceAtLeast(1L)

            for (spec in pkg.files) {
                if (pausedIds.contains(pkg.id)) {
                    throw CancellationException("دانلود متوقف شد")
                }

                val dest = File(dir, spec.fileName)
                val part = File(dir, "${spec.fileName}.part")

                // Skip files already completely downloaded in a previous session
                if (dest.exists() && dest.length() > 0L && !part.exists()) {
                    completedFilesBytes += dest.length()
                    continue
                }

                val existingBytes = if (part.exists()) part.length().coerceAtLeast(0L) else 0L
                val requestBuilder = Request.Builder().url(spec.url)
                if (existingBytes > 0L) {
                    requestBuilder.header("Range", "bytes=$existingBytes-")
                }

                val call = client.newCall(requestBuilder.build())
                activeCalls[pkg.id] = call

                var alreadyCompleteOnServer = false

                call.execute().use { response ->
                    when {
                        response.code == 416 && existingBytes > 0L -> {
                            val totalHeader = parseTotalFromContentRange(response.header("Content-Range"))
                            if (totalHeader != null && existingBytes == totalHeader) {
                                alreadyCompleteOnServer = true
                            } else {
                                // Partial file was larger/corrupted relative to server — reset cleanly
                                part.delete()
                                error("فایل موقت ${spec.fileName} نیاز به شروع دوباره دارد. لطفاً دوباره روی ادامه دانلود بزنید.")
                            }
                        }
                        response.code == 206 -> {
                            val body = response.body ?: error("پاسخ خالی از سرور")
                            val totalHeader = parseTotalFromContentRange(response.header("Content-Range"))
                            val fileTotal = totalHeader ?: (existingBytes + body.contentLength().coerceAtLeast(0L))
                            val effectivePkgTotal = maxOf(approxTotal, completedFilesBytes + fileTotal)
                            var fileRead = existingBytes

                            body.byteStream().use { input ->
                                FileOutputStream(part, true).use { output ->
                                    streamIntoFile(
                                        pkg = pkg,
                                        spec = spec,
                                        input = input,
                                        output = output,
                                        startBytes = fileRead,
                                        completedBeforeBytes = completedFilesBytes,
                                        effectivePkgTotal = effectivePkgTotal
                                    ) { bytesNow ->
                                        fileRead = bytesNow
                                    }
                                }
                            }
                        }
                        response.isSuccessful -> {
                            // Server sent 200 OK (either fresh download or server ignored Range)
                            val body = response.body ?: error("پاسخ خالی از سرور")
                            val fileTotal = body.contentLength().coerceAtLeast(spec.approxSizeBytes)
                            val effectivePkgTotal = maxOf(approxTotal, completedFilesBytes + fileTotal)
                            var fileRead = 0L

                            body.byteStream().use { input ->
                                FileOutputStream(part, false).use { output ->
                                    streamIntoFile(
                                        pkg = pkg,
                                        spec = spec,
                                        input = input,
                                        output = output,
                                        startBytes = 0L,
                                        completedBeforeBytes = completedFilesBytes,
                                        effectivePkgTotal = effectivePkgTotal
                                    ) { bytesNow ->
                                        fileRead = bytesNow
                                    }
                                }
                            }
                        }
                        else -> {
                            error("خطا در دریافت ${spec.fileName} (کد ${response.code}). می‌توانید فایل را دستی هم وارد کنید.")
                        }
                    }
                }

                if (alreadyCompleteOnServer || (part.exists() && part.length() > 0L)) {
                    if (dest.exists()) dest.delete()
                    if (!part.renameTo(dest)) {
                        part.copyTo(dest, overwrite = true)
                        part.delete()
                    }
                }
                completedFilesBytes += dest.length()
            }

            activeCalls.remove(pkg.id)
            updateState(pkg.id, computeState(pkg))
        }.onFailure { err ->
            activeCalls.remove(pkg.id)
            // Keep .part files intentionally so download can resume later from the exact byte offset!
            val (downloaded, total, currentFile) = computePartialBytes(pkg, dir)
            val progress = if (total > 0L) (downloaded.toFloat() / total).coerceIn(0f, 0.99f) else 0f
            if (err is CancellationException || pausedIds.contains(pkg.id)) {
                if (downloaded > 0L) {
                    updateState(
                        pkg.id,
                        ModelDownloadState.Paused(
                            progress = progress,
                            downloadedBytes = downloaded,
                            totalBytes = total,
                            currentFile = currentFile
                        )
                    )
                } else {
                    updateState(pkg.id, computeState(pkg))
                }
            } else {
                updateState(
                    pkg.id,
                    ModelDownloadState.Error(
                        message = err.localizedMessage ?: "خطا در دانلود مدل",
                        downloadedBytes = downloaded,
                        totalBytes = total
                    )
                )
            }
        }
    }

    private fun streamIntoFile(
        pkg: OfflineModelPackage,
        spec: ModelFileSpec,
        input: java.io.InputStream,
        output: FileOutputStream,
        startBytes: Long,
        completedBeforeBytes: Long,
        effectivePkgTotal: Long,
        onUpdateBytes: (Long) -> Unit
    ) {
        val buffer = ByteArray(32 * 1024)
        var fileRead = startBytes
        var lastEmitAt = 0L
        var read: Int

        while (input.read(buffer).also { read = it } != -1) {
            if (pausedIds.contains(pkg.id)) {
                output.flush()
                throw CancellationException("دانلود متوقف شد")
            }
            output.write(buffer, 0, read)
            fileRead += read
            onUpdateBytes(fileRead)

            val now = System.currentTimeMillis()
            if (now - lastEmitAt >= 120L) {
                lastEmitAt = now
                val overallDone = completedBeforeBytes + fileRead
                val overallFrac = (overallDone.toFloat() / effectivePkgTotal.coerceAtLeast(1L)).coerceIn(0f, 0.99f)
                updateState(
                    pkg.id,
                    ModelDownloadState.Downloading(
                        progress = overallFrac,
                        downloadedBytes = overallDone,
                        totalBytes = effectivePkgTotal,
                        currentFile = spec.fileName
                    )
                )
            }
        }
        output.flush()
    }

    private fun parseTotalFromContentRange(header: String?): Long? {
        if (header.isNullOrBlank()) return null
        // Format: "bytes 123-456/789" or "bytes */789"
        val slashIdx = header.lastIndexOf('/')
        if (slashIdx < 0) return null
        val totalPart = header.substring(slashIdx + 1).trim()
        return if (totalPart == "*") null else totalPart.toLongOrNull()
    }

    fun pauseDownload(packageId: String) {
        pausedIds.add(packageId)
        activeCalls.remove(packageId)?.cancel()
        val pkg = getPackageById(packageId) ?: return
        val dir = getPackageDir(pkg)
        if (!dir.exists()) {
            updateState(packageId, ModelDownloadState.NotInstalled)
            return
        }
        val (downloaded, total, currentFile) = computePartialBytes(pkg, dir)
        if (downloaded > 0L) {
            val progress = if (total > 0L) (downloaded.toFloat() / total).coerceIn(0f, 0.99f) else 0f
            updateState(
                packageId,
                ModelDownloadState.Paused(
                    progress = progress,
                    downloadedBytes = downloaded,
                    totalBytes = total,
                    currentFile = currentFile
                )
            )
        } else {
            updateState(packageId, computeState(pkg))
        }
    }

    fun cancelDownload(packageId: String) = pauseDownload(packageId)

    suspend fun importLocalFiles(pkg: OfflineModelPackage, uris: List<Uri>): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = getPackageDir(pkg).apply { mkdirs() }
                // Remove stale partial downloads if importing manually
                dir.listFiles()?.filter { it.name.endsWith(".part") }?.forEach { it.delete() }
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
                updateState(pkg.id, computeState(pkg))
                copied
            }
        }

    fun deletePackage(pkg: OfflineModelPackage) {
        pausedIds.add(pkg.id)
        activeCalls.remove(pkg.id)?.cancel()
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
