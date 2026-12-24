package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TranscriptEntity
import com.example.data.model.HistoryLayoutMode
import com.example.data.model.SourceType
import com.example.data.model.SpeechLanguage
import com.example.domain.ExportFormat
import com.example.ui.theme.WalkmanBlue
import com.example.ui.theme.WalkmanCyan
import com.example.ui.theme.WalkmanError
import com.example.ui.theme.WalkmanNavy
import com.example.ui.theme.WalkmanPink
import com.example.ui.theme.WalkmanPurple
import com.example.ui.theme.WalkmanTextMuted
import com.example.ui.theme.WalkmanTextPrimary
import com.example.ui.theme.WalkmanTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TranscriptCardActions(
    val onOpen: (TranscriptEntity) -> Unit,
    val onCopy: (TranscriptEntity) -> Unit,
    val onShareText: (TranscriptEntity) -> Unit,
    val onExport: (TranscriptEntity, ExportFormat) -> Unit,
    val onRetranscribe: (TranscriptEntity) -> Unit = {},
    val onDelete: (TranscriptEntity) -> Unit
)

@Composable
fun TranscriptHistorySection(
    items: List<TranscriptEntity>,
    layoutMode: HistoryLayoutMode,
    actions: TranscriptCardActions,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (layoutMode) {
            HistoryLayoutMode.LIST -> {
                items.forEach { item ->
                    TranscriptListCard(item = item, actions = actions)
                }
            }
            HistoryLayoutMode.GRID_2X2 -> {
                items.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            TranscriptGridCard(
                                item = item,
                                actions = actions,
                                compact = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size < 2) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            HistoryLayoutMode.GRID_3X4 -> {
                items.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { item ->
                            TranscriptGridCard(
                                item = item,
                                actions = actions,
                                compact = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TranscriptListCard(
    item: TranscriptEntity,
    actions: TranscriptCardActions
) {
    val source = SourceType.fromKey(item.sourceType)
    val lang = SpeechLanguage.fromCode(item.languageCode)
    var menuExpanded by remember { mutableStateOf(false) }

    WalkmanGlassCard(onClick = { actions.onOpen(item) }) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SourceBadge(source = source, size = 48.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = WalkmanTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    LanguageChip(lang.shortBadge)
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = item.processedText.ifBlank { item.rawText },
                    style = MaterialTheme.typography.bodySmall,
                    color = WalkmanTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = source.labelFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = WalkmanBlue
                    )
                    if (item.durationSeconds > 0) {
                        Text(
                            text = formatDuration(item.durationSeconds),
                            style = MaterialTheme.typography.labelSmall,
                            color = WalkmanTextMuted
                        )
                    }
                    Text(
                        text = shortDate(item.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = WalkmanTextMuted
                    )
                }
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "عملیات فایل",
                        tint = WalkmanTextSecondary
                    )
                }
                TranscriptActionsMenu(
                    expanded = menuExpanded,
                    onDismiss = { menuExpanded = false },
                    item = item,
                    actions = actions
                )
            }
        }
    }
}

@Composable
private fun TranscriptGridCard(
    item: TranscriptEntity,
    actions: TranscriptCardActions,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val source = SourceType.fromKey(item.sourceType)
    val lang = SpeechLanguage.fromCode(item.languageCode)
    var menuExpanded by remember { mutableStateOf(false) }

    WalkmanGlassCard(
        modifier = modifier,
        onClick = { actions.onOpen(item) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 8.dp else 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(sourceGradient(source))
            )
            Spacer(modifier = Modifier.height(if (compact) 8.dp else 10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SourceBadge(source = source, size = if (compact) 34.dp else 42.dp)
                if (!compact) {
                    LanguageChip(lang.shortBadge)
                } else {
                    Text(
                        text = lang.shortBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = WalkmanCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.title,
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                color = WalkmanTextPrimary,
                maxLines = if (compact) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!compact) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.processedText.ifBlank { item.rawText },
                    style = MaterialTheme.typography.bodySmall,
                    color = WalkmanTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (item.durationSeconds > 0) formatDuration(item.durationSeconds) else shortDate(item.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = WalkmanTextMuted,
                    maxLines = 1
                )
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "گزینه‌ها",
                            tint = WalkmanTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    TranscriptActionsMenu(
                        expanded = menuExpanded,
                        onDismiss = { menuExpanded = false },
                        item = item,
                        actions = actions
                    )
                }
            }
        }
    }
}

@Composable
private fun TranscriptActionsMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    item: TranscriptEntity,
    actions: TranscriptCardActions
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = WalkmanNavy
    ) {
        DropdownMenuItem(
            text = { Text("کپی متن") },
            leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
            onClick = {
                onDismiss()
                actions.onCopy(item)
            }
        )
        DropdownMenuItem(
            text = { Text("اشتراک‌گذاری متن") },
            leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
            onClick = {
                onDismiss()
                actions.onShareText(item)
            }
        )
        if (!item.sourceUri.isNullOrBlank()) {
            DropdownMenuItem(
                text = { Text("تبدیل دوباره با همین مدل") },
                leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null, tint = WalkmanCyan) },
                onClick = {
                    onDismiss()
                    actions.onRetranscribe(item)
                }
            )
        }
        DropdownMenuItem(
            text = { Text("خروجی TXT") },
            leadingIcon = { Icon(Icons.Filled.Description, contentDescription = null) },
            onClick = {
                onDismiss()
                actions.onExport(item, ExportFormat.TXT)
            }
        )
        DropdownMenuItem(
            text = { Text("خروجی PDF") },
            leadingIcon = { Icon(Icons.Filled.PictureAsPdf, contentDescription = null) },
            onClick = {
                onDismiss()
                actions.onExport(item, ExportFormat.PDF)
            }
        )
        DropdownMenuItem(
            text = { Text("خروجی Word (DOCX)") },
            leadingIcon = { Icon(Icons.Filled.Description, contentDescription = null, tint = WalkmanBlue) },
            onClick = {
                onDismiss()
                actions.onExport(item, ExportFormat.DOCX)
            }
        )
        DropdownMenuItem(
            text = { Text("حذف", color = WalkmanError) },
            leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = WalkmanError) },
            onClick = {
                onDismiss()
                actions.onDelete(item)
            }
        )
    }
}

@Composable
fun SourceBadge(source: SourceType, size: androidx.compose.ui.unit.Dp) {
    val icon: ImageVector = when (source) {
        SourceType.MICROPHONE -> Icons.Filled.Mic
        SourceType.AUDIO_FILE -> Icons.Filled.AudioFile
        SourceType.VIDEO_FILE -> Icons.Filled.VideoFile
        SourceType.TELEGRAM_VOICE -> Icons.Filled.Send
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(sourceGradient(source)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = source.labelFa,
            tint = Color.White,
            modifier = Modifier.size(size * 0.5f)
        )
    }
}

private fun sourceGradient(source: SourceType): Brush = when (source) {
    SourceType.MICROPHONE -> Brush.linearGradient(listOf(WalkmanBlue, WalkmanPurple))
    SourceType.AUDIO_FILE -> Brush.linearGradient(listOf(WalkmanPurple, WalkmanPink))
    SourceType.VIDEO_FILE -> Brush.linearGradient(listOf(WalkmanCyan, WalkmanBlue))
    SourceType.TELEGRAM_VOICE -> Brush.linearGradient(listOf(WalkmanBlue, WalkmanCyan))
}

@Composable
fun LanguageChip(code: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = WalkmanPurple.copy(alpha = 0.24f)
    ) {
        Text(
            text = code,
            style = MaterialTheme.typography.labelSmall,
            color = WalkmanCyan,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

private fun shortDate(timestamp: Long): String {
    return SimpleDateFormat("MM/dd HH:mm", Locale.US).format(Date(timestamp))
}
