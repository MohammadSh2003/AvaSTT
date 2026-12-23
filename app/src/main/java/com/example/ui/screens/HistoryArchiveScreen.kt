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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.TranscriptEntity
import com.example.data.model.HistoryLayoutMode
import com.example.data.model.SourceType
import com.example.ui.components.TranscriptCardActions
import com.example.ui.components.TranscriptHistorySection
import com.example.ui.components.WalkmanGlassCard
import com.example.ui.theme.WalkmanBlue
import com.example.ui.theme.WalkmanOutline
import com.example.ui.theme.WalkmanPurple
import com.example.ui.theme.WalkmanSurface
import com.example.ui.theme.WalkmanTextMuted
import com.example.ui.theme.WalkmanTextPrimary
import com.example.ui.theme.WalkmanTextSecondary

@Composable
fun HistoryArchiveScreen(
    items: List<TranscriptEntity>,
    layoutMode: HistoryLayoutMode,
    onLayoutChange: (HistoryLayoutMode) -> Unit,
    cardActions: TranscriptCardActions,
    bottomContentPadding: Dp = 132.dp,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedSource by remember { mutableStateOf<SourceType?>(null) }

    val filtered = remember(items, searchQuery, selectedSource) {
        items.filter { item ->
            val matchesSource = selectedSource == null || item.sourceType == selectedSource?.key
            val matchesSearch = searchQuery.isBlank() ||
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.processedText.contains(searchQuery, ignoreCase = true) ||
                item.rawText.contains(searchQuery, ignoreCase = true)
            matchesSource && matchesSearch
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "آرشیو تبدیل‌ها",
                    style = MaterialTheme.typography.headlineMedium,
                    color = WalkmanTextPrimary
                )
                Row {
                    LayoutIconButton(
                        mode = HistoryLayoutMode.LIST,
                        selected = layoutMode == HistoryLayoutMode.LIST,
                        onClick = { onLayoutChange(HistoryLayoutMode.LIST) }
                    )
                    LayoutIconButton(
                        mode = HistoryLayoutMode.GRID_2X2,
                        selected = layoutMode == HistoryLayoutMode.GRID_2X2,
                        onClick = { onLayoutChange(HistoryLayoutMode.GRID_2X2) }
                    )
                    LayoutIconButton(
                        mode = HistoryLayoutMode.GRID_3X4,
                        selected = layoutMode == HistoryLayoutMode.GRID_3X4,
                        onClick = { onLayoutChange(HistoryLayoutMode.GRID_3X4) }
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("جستجو در عنوان یا متن...", color = WalkmanTextMuted) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = WalkmanBlue) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "پاک کردن جستجو")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = WalkmanSurface.copy(alpha = 0.85f),
                    unfocusedContainerColor = WalkmanSurface.copy(alpha = 0.7f),
                    focusedBorderColor = WalkmanBlue,
                    unfocusedBorderColor = WalkmanOutline
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedSource == null,
                        onClick = { selectedSource = null },
                        label = { Text("همه (${items.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = WalkmanPurple.copy(alpha = 0.35f),
                            selectedLabelColor = WalkmanTextPrimary
                        )
                    )
                }
                items(SourceType.entries) { src ->
                    FilterChip(
                        selected = selectedSource == src,
                        onClick = { selectedSource = if (selectedSource == src) null else src },
                        label = { Text(src.labelFa) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = WalkmanPurple.copy(alpha = 0.35f),
                            selectedLabelColor = WalkmanTextPrimary
                        )
                    )
                }
            }
        }

        item {
            if (filtered.isEmpty()) {
                WalkmanGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (items.isEmpty()) "آرشیو شما خالی است" else "موردی با این فیلتر پیدا نشد",
                            style = MaterialTheme.typography.titleMedium,
                            color = WalkmanTextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "از تب ضبط، صدای خود یا یک فایل صوتی/ویدیویی را تبدیل کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WalkmanTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                TranscriptHistorySection(
                    items = filtered,
                    layoutMode = layoutMode,
                    actions = cardActions
                )
            }
        }
    }
}

@Composable
private fun LayoutIconButton(
    mode: HistoryLayoutMode,
    selected: Boolean,
    onClick: () -> Unit
) {
    val icon = when (mode) {
        HistoryLayoutMode.LIST -> Icons.AutoMirrored.Filled.ViewList
        HistoryLayoutMode.GRID_2X2 -> Icons.Filled.GridView
        HistoryLayoutMode.GRID_3X4 -> Icons.Filled.ViewModule
    }
    IconButton(onClick = onClick) {
        Icon(
            imageVector = icon,
            contentDescription = mode.labelFa,
            tint = if (selected) WalkmanBlue else WalkmanTextMuted,
            modifier = Modifier.size(22.dp)
        )
    }
}
