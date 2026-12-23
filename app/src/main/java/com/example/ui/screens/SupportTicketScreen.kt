package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.SupportTicketEntity
import com.example.data.model.TicketCategory
import com.example.data.model.TicketStatus
import com.example.ui.components.WalkmanGlassCard
import com.example.ui.theme.WalkmanBlue
import com.example.ui.theme.WalkmanCyan
import com.example.ui.theme.WalkmanError
import com.example.ui.theme.WalkmanPurple
import com.example.ui.theme.WalkmanSuccess
import com.example.ui.theme.WalkmanTextMuted
import com.example.ui.theme.WalkmanTextPrimary
import com.example.ui.theme.WalkmanTextSecondary
import com.example.ui.theme.WalkmanWarning

@Composable
fun SupportTicketScreen(
    tickets: List<SupportTicketEntity>,
    webhookUrl: String,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onSaveWebhook: (String) -> Unit,
    onSubmitTicket: (subject: String, category: TicketCategory, message: String, contact: String) -> Unit,
    onRetryTicket: (SupportTicketEntity) -> Unit,
    onDeleteTicket: (Long) -> Unit,
    bottomPadding: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(TicketCategory.BUG) }
    var showServerConfig by remember { mutableStateOf(false) }
    var draftWebhook by remember(webhookUrl) { mutableStateOf(webhookUrl) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomPadding + 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = WalkmanTextPrimary
                        )
                    }
                    Text(
                        text = "تیکت پشتیبانی آنلاین",
                        style = MaterialTheme.typography.headlineMedium,
                        color = WalkmanTextPrimary
                    )
                }
                IconButton(onClick = { showServerConfig = !showServerConfig }) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = "تنظیم آدرس سرور پشتیبانی",
                        tint = if (webhookUrl.isNotBlank()) WalkmanSuccess else WalkmanTextSecondary
                    )
                }
            }
        }

        // Configurable HTTPS webhook endpoint for open-source backend flexibility
        item {
            AnimatedVisibility(visible = showServerConfig) {
                WalkmanGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = WalkmanCyan, modifier = Modifier.size(18.dp))
                            Text(
                                text = "اتصال سرور تیکت (HTTPS Webhook)",
                                style = MaterialTheme.typography.titleSmall,
                                color = WalkmanTextPrimary
                            )
                        }
                        Text(
                            text = "آدرس HTTPS سرور پشتیبانی خود را وارد کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WalkmanTextSecondary
                        )
                        OutlinedTextField(
                            value = draftWebhook,
                            onValueChange = { draftWebhook = it },
                            label = { Text("https://example.com/ticket-endpoint") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { onSaveWebhook(draftWebhook) }) {
                                Text("ذخیره آدرس", color = WalkmanBlue)
                            }
                        }
                    }
                }
            }
        }

        // New Ticket Form
        item {
            WalkmanGlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "ارسال تیکت جدید",
                        style = MaterialTheme.typography.titleMedium,
                        color = WalkmanTextPrimary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TicketCategory.entries) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.labelFa) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WalkmanPurple.copy(alpha = 0.38f),
                                    selectedLabelColor = WalkmanTextPrimary
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("موضوع تیکت *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = contact,
                        onValueChange = { contact = it },
                        label = { Text("ایمیل یا آیدی تلگرام (برای پاسخ)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("شرح مشکل یا پیشنهاد *") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSubmitTicket(subject, category, message, contact)
                            subject = ""
                            message = ""
                        },
                        enabled = !isSubmitting && subject.isNotBlank() && message.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = WalkmanPurple),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_ticket_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ثبت و ارسال تیکت", color = Color.White)
                        }
                    }
                }
            }
        }

        // Ticket History
        if (tickets.isNotEmpty()) {
            item {
                Text(
                    text = "تیکت‌های ثبت‌شده (${tickets.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = WalkmanTextPrimary
                )
            }
            items(tickets, key = { it.id }) { ticket ->
                val status = TicketStatus.fromKey(ticket.status)
                val statusColor = when (status) {
                    TicketStatus.SENT -> WalkmanSuccess
                    TicketStatus.PENDING, TicketStatus.LOCAL_ONLY -> WalkmanWarning
                    TicketStatus.FAILED -> WalkmanError
                }
                WalkmanGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ticket.subject,
                                style = MaterialTheme.typography.titleSmall,
                                color = WalkmanTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = statusColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = status.labelFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = ticket.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = WalkmanTextSecondary
                        )
                        if (ticket.serverResponse.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = ticket.serverResponse,
                                style = MaterialTheme.typography.labelSmall,
                                color = WalkmanTextMuted
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (status != TicketStatus.SENT) {
                                OutlinedButton(
                                    onClick = { onRetryTicket(ticket) },
                                    modifier = Modifier.padding(end = 4.dp)
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ارسال مجدد")
                                }
                            }
                            IconButton(onClick = { onDeleteTicket(ticket.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "حذف تیکت",
                                    tint = WalkmanError
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
