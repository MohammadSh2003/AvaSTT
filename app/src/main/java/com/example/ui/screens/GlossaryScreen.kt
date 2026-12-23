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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.GlossaryTermEntity
import com.example.ui.components.WalkmanGlassCard
import com.example.ui.theme.WalkmanBlue
import com.example.ui.theme.WalkmanCyan
import com.example.ui.theme.WalkmanError
import com.example.ui.theme.WalkmanNavy
import com.example.ui.theme.WalkmanPurple
import com.example.ui.theme.WalkmanTextMuted
import com.example.ui.theme.WalkmanTextPrimary
import com.example.ui.theme.WalkmanTextSecondary

@Composable
fun GlossaryScreen(
    terms: List<GlossaryTermEntity>,
    onBack: () -> Unit,
    onAddTerm: (canonical: String, wrongVariant: String, note: String) -> Unit,
    onDeleteTerm: (GlossaryTermEntity) -> Unit,
    bottomPadding: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomPadding + 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    text = "واژه‌نامه شخصی",
                    style = MaterialTheme.typography.headlineMedium,
                    color = WalkmanTextPrimary
                )
            }
        }

        // Exact user-requested description & Add Word button
        item {
            WalkmanGlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Book,
                            contentDescription = null,
                            tint = WalkmanBlue,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = "کلمات ثابت و تخصصی که باید درست نوشته بشن",
                            style = MaterialTheme.typography.titleSmall,
                            color = WalkmanTextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "اسامی خاص، برندها و اصطلاحات علمی را ثبت کنید تا موتور اصلاح متن آوا همیشه آن‌ها را دقیقاً مطابق املای مورد نظر شما بنویسد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WalkmanTextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = WalkmanPurple),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("glossary_add_word_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("افزودن کلمه", color = Color.White)
                    }
                }
            }
        }

        if (terms.isEmpty()) {
            item {
                WalkmanGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "هنوز کلمه‌ای به واژه‌نامه اضافه نشده است.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WalkmanTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    )
                }
            }
        } else {
            items(terms, key = { it.id }) { term ->
                WalkmanGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = term.canonicalWord,
                                style = MaterialTheme.typography.titleMedium,
                                color = WalkmanCyan
                            )
                            if (term.wrongVariant.isNotBlank()) {
                                Text(
                                    text = "جایگزینی از: ${term.wrongVariant}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WalkmanTextSecondary
                                )
                            }
                            if (term.note.isNotBlank()) {
                                Text(
                                    text = term.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WalkmanTextMuted
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteTerm(term) }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "حذف کلمه",
                                tint = WalkmanError
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var canonical by remember { mutableStateOf("") }
        var wrong by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = WalkmanNavy,
            title = { Text("افزودن کلمه جدید", color = WalkmanTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = canonical,
                        onValueChange = { canonical = it },
                        label = { Text("کلمه درست و تخصصی *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = wrong,
                        onValueChange = { wrong = it },
                        label = { Text("شکل اشتباه رایج (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("توضیح کوتاه (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddTerm(canonical, wrong, note)
                        showAddDialog = false
                    },
                    enabled = canonical.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = WalkmanPurple)
                ) {
                    Text("ثبت در واژه‌نامه", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("انصراف", color = WalkmanTextSecondary)
                }
            }
        )
    }
}
