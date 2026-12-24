package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.SpeechLanguage
import com.example.domain.ModelDownloadState
import com.example.domain.OfflineModelPackage
import com.example.domain.formatBytesMb
import com.example.ui.components.LanguageChip
import com.example.ui.components.WalkmanGlassCard
import com.example.ui.theme.WalkmanBlue
import com.example.ui.theme.WalkmanCyan
import com.example.ui.theme.WalkmanError
import com.example.ui.theme.WalkmanPink
import com.example.ui.theme.WalkmanPurple
import com.example.ui.theme.WalkmanSuccess
import com.example.ui.theme.WalkmanTextMuted
import com.example.ui.theme.WalkmanTextPrimary
import com.example.ui.theme.WalkmanTextSecondary

@Composable
fun ModelManagerScreen(
    packages: List<OfflineModelPackage>,
    states: Map<String, ModelDownloadState>,
    activeLanguage: SpeechLanguage,
    selectedEnglishModelId: String,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onDownload: (OfflineModelPackage) -> Unit,
    onPause: (String) -> Unit,
    onSelectEnglishModel: (String) -> Unit,
    onImportLocal: (OfflineModelPackage) -> Unit,
    onDelete: (OfflineModelPackage) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalInstalledBytes = packages.sumOf { pkg ->
        val st = states[pkg.id]
        if (st is ModelDownloadState.Installed) st.totalBytes else 0L
    }
    val installedCount = packages.count { states[it.id] is ModelDownloadState.Installed }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 8.dp,
            bottom = bottomPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "بازگشت",
                        tint = WalkmanTextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "مدیریت مدل‌های آفلاین",
                    style = MaterialTheme.typography.headlineMedium,
                    color = WalkmanTextPrimary
                )
            }
        }

        // Storage Summary Header Card
        item {
            WalkmanGlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(WalkmanBlue, WalkmanPurple))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Storage,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "بسته‌های آماده: $installedCount از ${packages.size}",
                            style = MaterialTheme.typography.titleMedium,
                            color = WalkmanTextPrimary
                        )
                        Text(
                            text = "فضای اشغال‌شده: ${formatBytesMb(totalInstalledBytes)} • همه دانلودها قابلیت توقف و ادامه دارند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WalkmanTextSecondary
                        )
                    }
                }
            }
        }

        // Downloadable Model Cards
        items(packages, key = { it.id }) { pkg ->
            val state = states[pkg.id] ?: ModelDownloadState.NotInstalled
            val isEnglishPkg = pkg.supportedLanguages == listOf(SpeechLanguage.ENGLISH)
            val isSelectedEnglish = isEnglishPkg && pkg.id == selectedEnglishModelId
            val isActivePkg = activeLanguage in pkg.supportedLanguages && (!isEnglishPkg || isSelectedEnglish)

            ModelPackageCard(
                pkg = pkg,
                state = state,
                isActive = isActivePkg,
                isEnglishVariant = isEnglishPkg,
                isSelectedEnglish = isSelectedEnglish,
                onSelectEnglish = { onSelectEnglishModel(pkg.id) },
                onDownload = { onDownload(pkg) },
                onPause = { onPause(pkg.id) },
                onImportLocal = { onImportLocal(pkg) },
                onDelete = { onDelete(pkg) }
            )
        }

        // Model Comparison Card
        item {
            WalkmanGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Memory,
                            contentDescription = null,
                            tint = WalkmanPink,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "راهنمای انتخاب مدل انگلیسی و فارسی",
                            style = MaterialTheme.typography.titleSmall,
                            color = WalkmanTextPrimary
                        )
                    }
                    Text(
                        text = "• فارسی (Shenava): مبتنی بر FastConformer انویدیا، بهینه‌شده برای زبان فارسی (~146 MB).\n" +
                            "• انگلیسی سبک (Zipformer EN 20M): فقط ~43 MB، بسیار سریع با نمایش کلمه‌به‌کلمه زنده.\n" +
                            "• انگلیسی دقیق (NVIDIA Parakeet-TDT 0.6B v2): حدود ~631 MB با دقت عالی، حروف بزرگ و نقطه‌گذاری خودکار؛ روی گوشی‌های میان‌رده و قوی عالی کار می‌کند.\n" +
                            "• چینی و ژاپنی: SenseVoice Small INT8 (~226 MB) با یک دانلود هر دو زبان را پوشش می‌دهد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WalkmanTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelPackageCard(
    pkg: OfflineModelPackage,
    state: ModelDownloadState,
    isActive: Boolean,
    isEnglishVariant: Boolean,
    isSelectedEnglish: Boolean,
    onSelectEnglish: () -> Unit,
    onDownload: () -> Unit,
    onPause: () -> Unit,
    onImportLocal: () -> Unit,
    onDelete: () -> Unit
) {
    WalkmanGlassCard(accentBorder = isActive, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pkg.supportedLanguages.forEach { lang ->
                            LanguageChip(lang.shortBadge)
                        }
                        if (isActive) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = WalkmanBlue.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "مدل فعال",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WalkmanBlue,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else if (isSelectedEnglish) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = WalkmanPurple.copy(alpha = 0.24f)
                            ) {
                                Text(
                                    text = "پیش‌فرض انگلیسی",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WalkmanCyan,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = pkg.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = WalkmanTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${pkg.architectureBadge} • حجم تقریبی ${pkg.approxSizeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = WalkmanCyan
                    )
                }

                when (state) {
                    is ModelDownloadState.Installed -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = WalkmanSuccess.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = WalkmanSuccess,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "نصب‌شده",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WalkmanSuccess
                                )
                            }
                        }
                    }
                    is ModelDownloadState.Paused -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = WalkmanPink.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "متوقف‌شده",
                                style = MaterialTheme.typography.labelSmall,
                                color = WalkmanPink,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    else -> Unit
                }
            }

            Text(
                text = pkg.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = WalkmanTextSecondary
            )

            // Progress Bar while Downloading or Paused
            AnimatedVisibility(visible = state is ModelDownloadState.Downloading || state is ModelDownloadState.Paused) {
                val progress = when (state) {
                    is ModelDownloadState.Downloading -> state.progress
                    is ModelDownloadState.Paused -> state.progress
                    else -> 0f
                }
                val downloadedBytes = when (state) {
                    is ModelDownloadState.Downloading -> state.downloadedBytes
                    is ModelDownloadState.Paused -> state.downloadedBytes
                    else -> 0L
                }
                val totalBytes = when (state) {
                    is ModelDownloadState.Downloading -> state.totalBytes
                    is ModelDownloadState.Paused -> state.totalBytes
                    else -> 0L
                }
                val currentFile = when (state) {
                    is ModelDownloadState.Downloading -> state.currentFile
                    is ModelDownloadState.Paused -> state.currentFile
                    else -> ""
                }
                val isPaused = state is ModelDownloadState.Paused

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (isPaused) WalkmanPink else WalkmanBlue,
                        trackColor = WalkmanPurple.copy(alpha = 0.25f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isPaused) "ذخیره‌شده تا این لحظه: $currentFile" else "در حال دریافت: $currentFile",
                            style = MaterialTheme.typography.labelSmall,
                            color = WalkmanTextMuted,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPaused) WalkmanPink else WalkmanCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (totalBytes > 0L) {
                        Text(
                            text = "${formatBytesMb(downloadedBytes)} / ${formatBytesMb(totalBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = WalkmanTextSecondary
                        )
                    }
                }
            }

            // Error Message
            if (state is ModelDownloadState.Error) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = WalkmanError
                    )
                    if (state.downloadedBytes > 0L) {
                        Text(
                            text = "${formatBytesMb(state.downloadedBytes)} ذخیره شده است؛ با زدن ادامه از همین‌جا پیگیری می‌شود.",
                            style = MaterialTheme.typography.labelSmall,
                            color = WalkmanCyan
                        )
                    }
                }
            }

            // Installed Info
            if (state is ModelDownloadState.Installed) {
                Text(
                    text = "ذخیره‌شده روی گوشی: ${state.fileCount} فایل (${formatBytesMb(state.totalBytes)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = WalkmanSuccess
                )
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (state) {
                    is ModelDownloadState.Downloading -> {
                        OutlinedButton(
                            onClick = onPause,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pause_model_${pkg.id}")
                        ) {
                            Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("توقف موقت", color = WalkmanCyan)
                        }
                    }
                    is ModelDownloadState.Paused -> {
                        Button(
                            onClick = onDownload,
                            colors = ButtonDefaults.buttonColors(containerColor = WalkmanPurple),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("resume_model_${pkg.id}")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ادامه دانلود", color = Color.White)
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("reset_model_${pkg.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "حذف فایل ناقص",
                                tint = WalkmanError
                            )
                        }
                    }
                    is ModelDownloadState.Installed -> {
                        if (isEnglishVariant && !isSelectedEnglish) {
                            Button(
                                onClick = onSelectEnglish,
                                colors = ButtonDefaults.buttonColors(containerColor = WalkmanPurple),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("select_model_${pkg.id}")
                            ) {
                                Text("انتخاب به‌عنوان فعال", color = Color.White)
                            }
                        } else {
                            OutlinedButton(
                                onClick = onImportLocal,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("بروزرسانی فایل")
                            }
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("delete_model_${pkg.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "حذف مدل",
                                tint = WalkmanError
                            )
                        }
                    }
                    else -> {
                        val hasPartial = state is ModelDownloadState.Error && state.downloadedBytes > 0L
                        Button(
                            onClick = onDownload,
                            colors = ButtonDefaults.buttonColors(containerColor = WalkmanPurple),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("download_model_${pkg.id}")
                        ) {
                            Icon(
                                if (hasPartial) Icons.Filled.PlayArrow else Icons.Filled.Download,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (hasPartial) "ادامه دانلود" else "دانلود مستقیم", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = onImportLocal,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("فایل دستی")
                        }
                    }
                }
            }
        }
    }
}
