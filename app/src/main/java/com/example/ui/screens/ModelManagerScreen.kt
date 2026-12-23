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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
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
    bottomPadding: Dp,
    onBack: () -> Unit,
    onDownload: (OfflineModelPackage) -> Unit,
    onCancel: (String) -> Unit,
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
                            text = "فضای اشغال‌شده: ${formatBytesMb(totalInstalledBytes)} • همه روی حافظه داخلی اپ ذخیره می‌شوند.",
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
            val isActivePkg = activeLanguage in pkg.supportedLanguages
            ModelPackageCard(
                pkg = pkg,
                state = state,
                isActive = isActivePkg,
                onDownload = { onDownload(pkg) },
                onCancel = { onCancel(pkg.id) },
                onImportLocal = { onImportLocal(pkg) },
                onDelete = { onDelete(pkg) }
            )
        }

        // Honest Comparison Card: NVIDIA Parakeet / FastConformer vs Selected Mobile Models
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
                            text = "درباره مدل‌های NVIDIA (Parakeet / FastConformer)",
                            style = MaterialTheme.typography.titleSmall,
                            color = WalkmanTextPrimary
                        )
                    }
                    Text(
                        text = "• فارسی (Shenava): خودش از معماری FastConformer انویدیا استفاده می‌کند و مخصوص فارسی بهینه شده (~115 MB).\n" +
                            "• انگلیسی (Parakeet vs Zipformer): مدل NVIDIA Parakeet-TDT دقت فوق‌العاده‌ای دارد اما نسخه INT8 آن حدود 450 تا 650 مگابایت است؛ برای گوشی، Zipformer EN 20M (~26 MB) بسیار سبک‌تر و سریع‌تر است.\n" +
                            "• چینی و ژاپنی: مدل‌های NVIDIA تمرکزشان روی زبان‌های اروپایی است؛ بنابراین SenseVoice Small INT8 (~228 MB) با یک دانلود هر دو زبان را با کیفیت بالا پوشش می‌دهد.",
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
    onDownload: () -> Unit,
    onCancel: () -> Unit,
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
                                    text = "زبان فعال",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WalkmanBlue,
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
                    else -> Unit
                }
            }

            Text(
                text = pkg.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = WalkmanTextSecondary
            )

            // Progress Bar while Downloading
            AnimatedVisibility(visible = state is ModelDownloadState.Downloading) {
                if (state is ModelDownloadState.Downloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { state.progress },
                            color = WalkmanBlue,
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
                                text = "در حال دریافت: ${state.currentFile}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WalkmanTextMuted,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${(state.progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = WalkmanCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (state.totalBytes > 0L) {
                            Text(
                                text = "${formatBytesMb(state.downloadedBytes)} / ${formatBytesMb(state.totalBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WalkmanTextSecondary
                            )
                        }
                    }
                }
            }

            // Error Message
            if (state is ModelDownloadState.Error) {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = WalkmanError
                )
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
                            onClick = onCancel,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("لغو دانلود", color = WalkmanError)
                        }
                    }
                    is ModelDownloadState.Installed -> {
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
                        Button(
                            onClick = onDownload,
                            colors = ButtonDefaults.buttonColors(containerColor = WalkmanPurple),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("download_model_${pkg.id}")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("دانلود مستقیم", color = Color.White)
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
