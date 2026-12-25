package com.example.ui.screens

import com.example.BuildConfig
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TranscriptEntity
import com.example.data.local.UserPreferences
import com.example.data.model.SpeechLanguage
import com.example.ui.RecordingUiState
import com.example.ui.components.TranscriptCardActions
import com.example.ui.components.TranscriptHistorySection
import com.example.ui.components.WalkmanGlassCard
import com.example.ui.components.WalkmanMicOrb
import com.example.ui.components.formatDuration
import com.example.ui.components.formatRemainingTrial
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.WalkmanBlue
import com.example.ui.theme.WalkmanCyan
import com.example.ui.theme.WalkmanNavy
import com.example.ui.theme.WalkmanPink
import com.example.ui.theme.WalkmanPurple
import com.example.ui.theme.WalkmanRoyalBlue
import com.example.ui.theme.WalkmanSuccess
import com.example.ui.theme.WalkmanTextMuted
import com.example.ui.theme.WalkmanTextPrimary
import com.example.ui.theme.WalkmanTextSecondary

@Composable
fun ListenHomeScreen(
    prefs: UserPreferences,
    recordingState: RecordingUiState,
    transcripts: List<TranscriptEntity>,
    processingFileMessage: String? = null,
    onMicClick: () -> Unit,
    onImportFileClick: () -> Unit,
    onSelectLanguage: (SpeechLanguage) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenArchive: () -> Unit,
    onCreateManualNote: (String, String) -> Unit,
    cardActions: TranscriptCardActions,
    bottomContentPadding: Dp = 132.dp,
    modifier: Modifier = Modifier
) {
    var langMenuOpen by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomContentPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "آوا",
                        style = MaterialTheme.typography.headlineLarge,
                        color = WalkmanTextPrimary
                    )
                    Text(
                        text = "STT",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = SpaceGroteskFamily),
                        color = WalkmanBlue,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(WalkmanBlue.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Remaining trial badge (store builds) or open-source badge (GitHub build)
                    val isUnlocked = !BuildConfig.BILLING_ENABLED || prefs.isPurchased
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isUnlocked) {
                            WalkmanSuccess.copy(alpha = 0.16f)
                        } else {
                            WalkmanPurple.copy(alpha = 0.22f)
                        },
                        modifier = Modifier.border(
                            1.dp,
                            if (isUnlocked) WalkmanSuccess.copy(alpha = 0.5f)
                            else WalkmanPurple.copy(alpha = 0.4f),
                            RoundedCornerShape(16.dp)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = null,
                                tint = if (isUnlocked) WalkmanSuccess else WalkmanCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (!BuildConfig.BILLING_ENABLED) {
                                    "رایگان و متن‌باز"
                                } else {
                                    formatRemainingTrial(prefs.trialSecondsRemaining, prefs.isPurchased)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = WalkmanTextPrimary
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "تنظیمات",
                            tint = WalkmanTextSecondary
                        )
                    }
                }
            }
        }

        // Language selector pill
        item {
            Box {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = WalkmanNavy.copy(alpha = 0.85f),
                    modifier = Modifier
                        .border(
                            1.dp,
                            Brush.horizontalGradient(
                                listOf(WalkmanBlue.copy(alpha = 0.45f), WalkmanPink.copy(alpha = 0.45f))
                            ),
                            RoundedCornerShape(22.dp)
                        )
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { langMenuOpen = true }
                        .testTag("language_selector_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(WalkmanCyan)
                        )
                        val pillModelName = if (prefs.selectedLanguage == SpeechLanguage.ENGLISH &&
                            prefs.selectedEnglishModelId == UserPreferences.PARAKEET_ENGLISH_MODEL_ID
                        ) {
                            "NVIDIA Parakeet-TDT"
                        } else {
                            prefs.selectedLanguage.primaryModelName
                        }
                        Text(
                            text = "${prefs.selectedLanguage.displayNameFa}  •  $pillModelName",
                            style = MaterialTheme.typography.labelMedium,
                            color = WalkmanTextPrimary,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "تغییر زبان",
                            tint = WalkmanTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = langMenuOpen,
                    onDismissRequest = { langMenuOpen = false },
                    containerColor = WalkmanNavy
                ) {
                    SpeechLanguage.entries.forEach { lang ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = "${lang.displayNameFa} (${lang.nativeName})",
                                        fontWeight = if (lang == prefs.selectedLanguage) FontWeight.Bold else FontWeight.Normal,
                                        color = if (lang == prefs.selectedLanguage) WalkmanBlue else WalkmanTextPrimary
                                    )
                                    Text(
                                        text = "${lang.runtimeEngine} • ${lang.primaryModelName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WalkmanTextMuted
                                    )
                                }
                            },
                            onClick = {
                                langMenuOpen = false
                                onSelectLanguage(lang)
                            }
                        )
                    }
                }
            }
        }

        // Giant Walkman Glowing Microphone Orb
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                WalkmanMicOrb(
                    isListening = recordingState.isListening,
                    rmsLevel = recordingState.rmsLevel,
                    onClick = onMicClick
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = when {
                        recordingState.isDecoding -> "در حال تبدیل آفلاین صدا به متن..."
                        recordingState.isListening -> "در حال گوش دادن...  ${formatDuration(recordingState.elapsedSeconds)}"
                        else -> "آماده تبدیل لوکال گفتار به متن"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = WalkmanTextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when {
                        recordingState.isDecoding -> "مدل محلی در حال پردازش روی پردازنده گوشی است"
                        recordingState.isListening -> "برای توقف و ذخیره روی میکروفون بزنید"
                        else -> "روی میکروفون لمس کنید تا ضبط زنده شروع شود"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = WalkmanTextSecondary
                )
            }
        }

        // Live Partial Transcript Bubble or Decoding Progress
        item {
            AnimatedVisibility(
                visible = recordingState.isDecoding ||
                    (recordingState.isListening && recordingState.livePartialText.isNotBlank())
            ) {
                WalkmanGlassCard(
                    accentBorder = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (recordingState.isDecoding) {
                            CircularProgressIndicator(
                                color = WalkmanCyan,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = recordingState.livePartialText.ifBlank { "در حال استخراج متن با مدل آفلاین..." },
                            style = MaterialTheme.typography.bodyLarge,
                            color = WalkmanTextPrimary
                        )
                    }
                }
            }
        }

        // Imported File Decoding Banner
        item {
            AnimatedVisibility(visible = processingFileMessage != null) {
                WalkmanGlassCard(
                    accentBorder = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = WalkmanBlue,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = processingFileMessage.orEmpty(),
                                style = MaterialTheme.typography.titleSmall,
                                color = WalkmanTextPrimary
                            )
                            Text(
                                text = "پردازش کاملاً آفلاین روی گوشی انجام می‌شود؛ ممکن است چند ثانیه طول بکشد.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WalkmanTextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Primary Import Audio / Video / Telegram Voice Button + Quick Text Editor button
        item {
            val isBusy = processingFileMessage != null
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .alpha(if (isBusy) 0.65f else 1f)
                        .background(
                            Brush.horizontalGradient(
                                listOf(WalkmanRoyalBlue, WalkmanPurple, WalkmanPink.copy(alpha = 0.85f))
                            )
                        )
                        .clickable(enabled = !isBusy, onClick = onImportFileClick)
                        .testTag("import_media_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "ورود فایل صوتی یا ویدیو",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }

                WalkmanGlassCard(
                    onClick = { showManualDialog = true },
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("manual_text_button")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Filled.EditNote,
                            contentDescription = "ورود یا اصلاح متن جدید",
                            tint = WalkmanCyan,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "پشتیبانی از ویس تلگرام (OGG/OPUS)، MP3، WAV، M4A، FLAC و ویدیو",
                style = MaterialTheme.typography.bodySmall,
                color = WalkmanTextMuted,
                textAlign = TextAlign.Center
            )
        }

        // History Section Header on Home Screen
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تاریخچه تبدیل‌ها (${prefs.layoutMode.labelFa})",
                    style = MaterialTheme.typography.titleLarge,
                    color = WalkmanTextPrimary
                )
                if (transcripts.isNotEmpty()) {
                    TextButton(onClick = onOpenArchive) {
                        Text("مشاهده همه", color = WalkmanBlue)
                    }
                }
            }
        }

        // History Items or Empty State
        item {
            if (transcripts.isEmpty()) {
                WalkmanGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_walkman_wave_1797929490248),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .alpha(0.32f)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "هنوز فایلی تبدیل نشده است",
                                style = MaterialTheme.typography.titleMedium,
                                color = WalkmanTextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "میکروفون بالا را لمس کنید یا فایل صوتی، ویدیو و ویس تلگرام خود را وارد نمایید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WalkmanTextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                TranscriptHistorySection(
                    items = transcripts.take(12),
                    layoutMode = prefs.layoutMode,
                    actions = cardActions
                )
            }
        }
    }

    if (showManualDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            containerColor = WalkmanNavy,
            title = { Text("پردازش متن با موتور آوا", color = WalkmanTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "متن خود را وارد کنید تا اصلاح املا، نقطه‌گذاری، عدد به رقم (مثلاً بیست و دو → 22) و واژه‌نامه شخصی روی آن اعمال شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WalkmanTextSecondary
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("عنوان") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("متن خام") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateManualNote(title, body)
                        showManualDialog = false
                    },
                    enabled = body.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = WalkmanPurple)
                ) {
                    Text("پردازش و ذخیره", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualDialog = false }) {
                    Text("انصراف", color = WalkmanTextSecondary)
                }
            }
        )
    }
}
