package com.example.ui.screens

import com.example.BuildConfig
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.UserPreferences
import com.example.data.model.HistoryLayoutMode
import com.example.data.model.SpeechLanguage
import com.example.ui.components.WalkmanGlassCard
import com.example.ui.components.formatDuration
import com.example.ui.theme.WalkmanBlue
import com.example.ui.theme.WalkmanCyan
import com.example.ui.theme.WalkmanOutline
import com.example.ui.theme.WalkmanOutlineSubtle
import com.example.ui.theme.WalkmanPink
import com.example.ui.theme.WalkmanPurple
import com.example.ui.theme.WalkmanRoyalBlue
import com.example.ui.theme.WalkmanSuccess
import com.example.ui.theme.WalkmanTextMuted
import com.example.ui.theme.WalkmanTextPrimary
import com.example.ui.theme.WalkmanTextSecondary

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    glossaryCount: Int,
    ticketCount: Int,
    installedModelCount: Int,
    totalModelCount: Int,
    isModelInstalled: (SpeechLanguage) -> Boolean,
    onSelectLanguage: (SpeechLanguage) -> Unit,
    onLayoutChange: (HistoryLayoutMode) -> Unit,
    onSpellToggle: (Boolean) -> Unit,
    onPunctuationToggle: (Boolean) -> Unit,
    onWordsToDigitsToggle: (Boolean) -> Unit,
    onOpenModels: () -> Unit,
    onOpenGlossary: () -> Unit,
    onOpenTickets: () -> Unit,
    onPurchaseClick: () -> Unit,
    bottomContentPadding: Dp = 132.dp,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "تنظیمات",
                style = MaterialTheme.typography.headlineMedium,
                color = WalkmanTextPrimary
            )
        }

        // Language & Local Offline STT Model Selection
        item {
            SectionLabel("زبان و مدل آفلاین گفتار به متن")
            WalkmanGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    SpeechLanguage.entries.forEachIndexed { idx, lang ->
                        val selected = prefs.selectedLanguage == lang
                        val installed = isModelInstalled(lang)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectLanguage(lang) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) Brush.linearGradient(listOf(WalkmanBlue, WalkmanPurple))
                                        else Brush.linearGradient(listOf(WalkmanOutlineSubtle, WalkmanOutlineSubtle))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lang.shortBadge,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else WalkmanTextSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${lang.displayNameFa} (${lang.nativeName})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) WalkmanBlue else WalkmanTextPrimary
                                    )
                                    Text(
                                        text = if (installed) "نصب‌شده" else "آماده اتصال",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (installed) WalkmanSuccess else WalkmanTextMuted
                                    )
                                }
                                val displayedModelName = if (lang == SpeechLanguage.ENGLISH &&
                                    prefs.selectedEnglishModelId == UserPreferences.PARAKEET_ENGLISH_MODEL_ID
                                ) {
                                    "NVIDIA Parakeet-TDT 0.6B v2"
                                } else {
                                    lang.primaryModelName
                                }
                                val displayedSize = if (lang == SpeechLanguage.ENGLISH &&
                                    prefs.selectedEnglishModelId == UserPreferences.PARAKEET_ENGLISH_MODEL_ID
                                ) {
                                    "~631 MB (INT8)"
                                } else {
                                    lang.modelSizeEstimate
                                }
                                Text(
                                    text = "$displayedModelName • ${lang.runtimeEngine} • $displayedSize",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WalkmanTextSecondary
                                )
                                Text(
                                    text = if (lang == SpeechLanguage.ENGLISH &&
                                        prefs.selectedEnglishModelId == UserPreferences.PARAKEET_ENGLISH_MODEL_ID
                                    ) {
                                        "جایگزین: Zipformer Streaming EN (~43 MB)"
                                    } else {
                                        "جایگزین: ${lang.altModelName}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WalkmanTextMuted
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (selected) 5.dp else 1.5.dp,
                                        color = if (selected) WalkmanBlue else WalkmanOutline,
                                        shape = CircleShape
                                    )
                            )
                        }
                        if (idx < SpeechLanguage.entries.lastIndex) {
                            HorizontalDivider(
                                color = WalkmanOutlineSubtle,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                    HorizontalDivider(
                        color = WalkmanOutlineSubtle,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                    SettingsNavRow(
                        icon = Icons.Filled.Download,
                        iconTint = WalkmanCyan,
                        title = "مدیریت و دانلود مدل‌های آفلاین",
                        subtitle = "$installedModelCount از $totalModelCount بسته نصب شده است (Shenava / Zipformer / Parakeet-TDT / SenseVoice)",
                        onClick = onOpenModels,
                        testTag = "open_models_row"
                    )
                }
            }
        }

        // History Layout Mode Selector (List / 2x2 / 3x4)
        item {
            SectionLabel("چیدمان لیست تاریخچه")
            WalkmanGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryLayoutMode.entries.forEach { mode ->
                        val selected = prefs.layoutMode == mode
                        val icon = when (mode) {
                            HistoryLayoutMode.LIST -> Icons.AutoMirrored.Filled.ViewList
                            HistoryLayoutMode.GRID_2X2 -> Icons.Filled.GridView
                            HistoryLayoutMode.GRID_3X4 -> Icons.Filled.ViewModule
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) {
                                        Brush.horizontalGradient(listOf(WalkmanRoyalBlue, WalkmanPurple))
                                    } else {
                                        Brush.horizontalGradient(
                                            listOf(WalkmanOutlineSubtle.copy(alpha = 0.6f), WalkmanOutlineSubtle.copy(alpha = 0.6f))
                                        )
                                    }
                                )
                                .clickable { onLayoutChange(mode) }
                                .padding(vertical = 12.dp)
                                .testTag("layout_mode_${mode.key}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = mode.labelFa,
                                    tint = if (selected) Color.White else WalkmanTextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = mode.labelFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color.White else WalkmanTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Smart Text Processing Toggles (1- Spell Check, 2- Punctuation, 3- Words to Digits)
        item {
            SectionLabel("پردازش هوشمند متن (لوکال)")
            WalkmanGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingSwitchRow(
                        icon = Icons.Filled.Spellcheck,
                        iconTint = WalkmanCyan,
                        title = "اصلاح غلط املایی",
                        subtitle = "اصلاح نیم‌فاصله، ی/ک فارسی و اشتباهات رایج",
                        checked = prefs.spellCorrectionEnabled,
                        onCheckedChange = onSpellToggle,
                        testTag = "toggle_spell_correction"
                    )
                    HorizontalDivider(color = WalkmanOutlineSubtle, modifier = Modifier.padding(horizontal = 14.dp))
                    SettingSwitchRow(
                        icon = Icons.Filled.AutoFixHigh,
                        iconTint = WalkmanPurple,
                        title = "نقطه‌گذاری",
                        subtitle = "درج ویرگول، علامت سؤال و نقطه در انتهای جملات",
                        checked = prefs.punctuationEnabled,
                        onCheckedChange = onPunctuationToggle,
                        testTag = "toggle_punctuation"
                    )
                    HorizontalDivider(color = WalkmanOutlineSubtle, modifier = Modifier.padding(horizontal = 14.dp))
                    SettingSwitchRow(
                        icon = Icons.Filled.Numbers,
                        iconTint = WalkmanPink,
                        title = "عدد به رقم",
                        subtitle = "تبدیل حروف عدد به رقم (مثلاً بیست و دو → 22)",
                        checked = prefs.wordsToDigitsEnabled,
                        onCheckedChange = onWordsToDigitsToggle,
                        testTag = "toggle_words_to_digits"
                    )
                }
            }
        }

        // Personal Glossary
        item {
            SectionLabel("واژگان و پشتیبانی")
            WalkmanGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(
                        icon = Icons.Filled.Book,
                        iconTint = WalkmanBlue,
                        title = "واژه‌نامه شخصی",
                        subtitle = "کلمات ثابت و تخصصی که باید درست نوشته بشن ($glossaryCount کلمه)",
                        onClick = onOpenGlossary,
                        testTag = "open_glossary_row"
                    )
                    HorizontalDivider(color = WalkmanOutlineSubtle, modifier = Modifier.padding(horizontal = 14.dp))
                    SettingsNavRow(
                        icon = Icons.Filled.SupportAgent,
                        iconTint = WalkmanCyan,
                        title = "تیکت پشتیبانی آنلاین",
                        subtitle = "ثبت مشکل یا پیشنهاد برای پیگیری توسعه‌دهنده ($ticketCount تیکت)",
                        onClick = onOpenTickets,
                        testTag = "open_tickets_row"
                    )
                }
            }
        }

        // Purchase Full Version — hidden in open-source GitHub build, branded per store otherwise
        if (BuildConfig.BILLING_ENABLED) {
            val storeName = BuildConfig.STORE_DISPLAY_NAME
            item {
                WalkmanGlassCard(
                    accentBorder = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(listOf(WalkmanBlue, WalkmanPurple, WalkmanPink))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WorkspacePremium,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "خرید برنامه",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = WalkmanTextPrimary
                                )
                                Text(
                                    text = if (prefs.isPurchased) {
                                        "نسخه کامل برای شما فعال است"
                                    } else {
                                        "اعتبار رایگان باقی‌مانده: ${formatDuration(prefs.trialSecondsRemaining)} از ۱۵:۰۰"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (prefs.isPurchased) WalkmanSuccess else WalkmanCyan
                                )
                            }
                            Text(
                                text = "۷۵,۰۰۰ تومان",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = WalkmanPink
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "کاربران جدید ۱۵ دقیقه تبدیل گفتار به متن رایگان دارند. با خرید یک‌باره و دائمی از $storeName، محدودیت زمانی حذف می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WalkmanTextSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = onPurchaseClick,
                            enabled = !prefs.isPurchased,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WalkmanSuccess,
                                contentColor = Color(0xFF041A12)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("purchase_store_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ShoppingBag,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (prefs.isPurchased) "خریداری شده" else "خرید از $storeName — ۷۵,۰۰۰ تومان",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Open-source & future cross-platform footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Translate,
                        contentDescription = null,
                        tint = WalkmanTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "آوا — متن‌باز (MIT License) • نسخه ۱.۰",
                        style = MaterialTheme.typography.labelSmall,
                        color = WalkmanTextMuted
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "مبتنی بر معماری مشترک sherpa-onnx و Shenava (آماده برای ویندوز و لینوکس)",
                    style = MaterialTheme.typography.labelSmall,
                    color = WalkmanTextMuted
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = WalkmanBlue,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
    )
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = WalkmanTextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = WalkmanTextSecondary)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = WalkmanPurple,
                uncheckedTrackColor = WalkmanOutlineSubtle
            )
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = WalkmanTextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = WalkmanTextSecondary)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = null,
            tint = WalkmanTextMuted
        )
    }
}
