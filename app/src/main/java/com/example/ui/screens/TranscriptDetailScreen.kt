package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.TranscriptEntity
import com.example.data.model.SourceType
import com.example.data.model.SpeechLanguage
import com.example.domain.ExportFormat
import com.example.ui.components.LanguageChip
import com.example.ui.components.SourceBadge
import com.example.ui.components.WalkmanGlassCard
import com.example.ui.components.WalkmanWaveRibbon
import com.example.ui.components.formatDuration
import com.example.ui.theme.WalkmanBlue
import com.example.ui.theme.WalkmanCyan
import com.example.ui.theme.WalkmanError
import com.example.ui.theme.WalkmanOutline
import com.example.ui.theme.WalkmanPink
import com.example.ui.theme.WalkmanPurple
import com.example.ui.theme.WalkmanSurface
import com.example.ui.theme.WalkmanTextMuted
import com.example.ui.theme.WalkmanTextPrimary
import com.example.ui.theme.WalkmanTextSecondary

@Composable
fun TranscriptDetailScreen(
    transcript: TranscriptEntity,
    onBack: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onExport: (ExportFormat) -> Unit,
    onReapplyRules: () -> Unit,
    onRetranscribe: () -> Unit,
    isRetranscribing: Boolean = false,
    onSaveEdit: (String, String, Boolean) -> Unit,
    onDelete: () -> Unit,
    bottomPadding: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val lang = SpeechLanguage.fromCode(transcript.languageCode)
    val source = SourceType.fromKey(transcript.sourceType)
    var isEditing by remember(transcript.id) { mutableStateOf(false) }
    var draftTitle by remember(transcript.title) { mutableStateOf(transcript.title) }
    var draftBody by remember(transcript.processedText) {
        mutableStateOf(transcript.processedText.ifBlank { transcript.rawText })
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomPadding + 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "بازگشت",
                        tint = WalkmanTextPrimary
                    )
                }
                Text(
                    text = "جزئیات متن",
                    style = MaterialTheme.typography.titleLarge,
                    color = WalkmanTextPrimary
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "حذف فایل",
                        tint = WalkmanError
                    )
                }
            }
        }

        // Metadata Header Card with Walkman Wave Ribbon
        item {
            WalkmanGlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SourceBadge(source = source, size = 48.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = transcript.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = WalkmanTextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LanguageChip(lang.shortBadge)
                                Text(
                                    text = source.labelFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WalkmanBlue
                                )
                                if (transcript.durationSeconds > 0) {
                                    Text(
                                        text = formatDuration(transcript.durationSeconds),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WalkmanTextMuted
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "مدل: ${transcript.modelName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WalkmanTextSecondary
                    )
                    if (!transcript.sourceFileName.isNullOrBlank()) {
                        Text(
                            text = "نام فایل: ${transcript.sourceFileName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WalkmanTextMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    WalkmanWaveRibbon()
                }
            }
        }

        // Quick Copy / Share / Edit / Re-apply bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionButton(
                    icon = Icons.Filled.ContentCopy,
                    label = "کپی",
                    tint = WalkmanBlue,
                    onClick = onCopy,
                    modifier = Modifier.weight(1f)
                )
                QuickActionButton(
                    icon = Icons.Filled.Share,
                    label = "اشتراک",
                    tint = WalkmanCyan,
                    onClick = onShare,
                    modifier = Modifier.weight(1f)
                )
                QuickActionButton(
                    icon = if (isEditing) Icons.Filled.Save else Icons.Filled.Edit,
                    label = if (isEditing) "ذخیره" else "ویرایش",
                    tint = WalkmanPurple,
                    onClick = {
                        if (isEditing) {
                            onSaveEdit(draftTitle, draftBody, true)
                            isEditing = false
                        } else {
                            draftTitle = transcript.title
                            draftBody = transcript.processedText.ifBlank { transcript.rawText }
                            isEditing = true
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickActionButton(
                    icon = Icons.Filled.AutoFixHigh,
                    label = "بهینه‌سازی",
                    tint = WalkmanPink,
                    onClick = onReapplyRules,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Re-transcribe with the same model button when original audio/video is available
        if (!transcript.sourceUri.isNullOrBlank()) {
            item {
                OutlinedButton(
                    onClick = onRetranscribe,
                    enabled = !isRetranscribing,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("retranscribe_button")
                ) {
                    if (isRetranscribing) {
                        CircularProgressIndicator(
                            color = WalkmanCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "در حال تبدیل دوباره با ${transcript.modelName}...",
                            color = WalkmanCyan
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = WalkmanCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "تبدیل دوباره با همین مدل (${transcript.modelName})",
                            color = WalkmanCyan
                        )
                    }
                }
            }
        }

        // Transcript Body Card
        item {
            WalkmanGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (isEditing) {
                        OutlinedTextField(
                            value = draftTitle,
                            onValueChange = { draftTitle = it },
                            label = { Text("عنوان") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = WalkmanBlue,
                                unfocusedBorderColor = WalkmanOutline
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = draftBody,
                            onValueChange = { draftBody = it },
                            label = { Text("متن تبدیل‌شده") },
                            minLines = 8,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = WalkmanSurface,
                                unfocusedContainerColor = WalkmanSurface,
                                focusedBorderColor = WalkmanPurple,
                                unfocusedBorderColor = WalkmanOutline
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                onSaveEdit(draftTitle, draftBody, true)
                                isEditing = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = WalkmanPurple),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("ذخیره و اعمال اصلاحات متنی", color = Color.White)
                        }
                    } else {
                        Text(
                            text = transcript.processedText.ifBlank { transcript.rawText },
                            style = MaterialTheme.typography.bodyLarge,
                            color = WalkmanTextPrimary
                        )
                    }
                }
            }
        }

        // Export to Internal Storage Section (TXT / PDF / Word DOCX)
        item {
            Text(
                text = "خروجی و ذخیره در حافظه داخلی",
                style = MaterialTheme.typography.titleMedium,
                color = WalkmanTextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportRowButton(
                    icon = Icons.Filled.Description,
                    title = "خروجی TXT",
                    subtitle = "فایل متنی استاندارد UTF-8 (سازگار با ویندوز و لینوکس)",
                    accent = WalkmanCyan,
                    onClick = { onExport(ExportFormat.TXT) }
                )
                ExportRowButton(
                    icon = Icons.Filled.PictureAsPdf,
                    title = "خروجی PDF",
                    subtitle = "سند گرافیکی مرتب با فونت وزیرمتن راست‌به‌چپ",
                    accent = WalkmanPink,
                    onClick = { onExport(ExportFormat.PDF) }
                )
                ExportRowButton(
                    icon = Icons.Filled.Description,
                    title = "خروجی Word (DOCX)",
                    subtitle = "فایل قابل ویرایش مایکروسافت ورد و لیبره‌آفیس",
                    accent = WalkmanBlue,
                    onClick = { onExport(ExportFormat.DOCX) }
                )
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    WalkmanGlassCard(onClick = onClick, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = WalkmanTextPrimary)
        }
    }
}

@Composable
private fun ExportRowButton(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = WalkmanTextPrimary)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = WalkmanTextSecondary)
            }
        }
    }
}
