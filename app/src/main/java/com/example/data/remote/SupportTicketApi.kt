package com.example.data.remote

import android.os.Build
import com.example.data.local.SupportTicketEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed interface TicketSubmitResult {
    data class Sent(val serverInfo: String) : TicketSubmitResult
    data class StoredLocally(val reason: String) : TicketSubmitResult
    data class Failed(val error: String) : TicketSubmitResult
}

/**
 * Real OkHttp JSON client for online support ticket delivery.
 * Works with any HTTPS webhook backend:
 *  - Cloudflare Worker -> GitHub Issues API
 *  - Formspree endpoint (https://formspree.io/f/xxxx)
 *  - Supabase Edge Function
 *  - Telegram Bot webhook proxy
 */
class SupportTicketApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun submitTicket(
        webhookUrl: String,
        ticket: SupportTicketEntity,
        activeLanguage: String,
        appVersion: String = "1.0"
    ): TicketSubmitResult = withContext(Dispatchers.IO) {
        val cleanUrl = webhookUrl.trim()
        if (cleanUrl.isBlank()) {
            return@withContext TicketSubmitResult.StoredLocally(
                "تیکت با موفقیت در صف محلی ذخیره شد. برای ارسال آنلاین، آدرس سرور/وب‌هوک پشتیبانی را در تنظیمات تیکت وارد کنید."
            )
        }
        if (!cleanUrl.startsWith("https://")) {
            return@withContext TicketSubmitResult.Failed("آدرس سرور پشتیبانی باید با https:// شروع شود.")
        }

        runCatching {
            val payload = JSONObject().apply {
                put("_subject", "[آوا - ${ticket.category}] ${ticket.subject}")
                put("subject", ticket.subject)
                put("category", ticket.category)
                put("message", ticket.message)
                put("contact", ticket.contact)
                if (ticket.contact.contains("@")) {
                    put("email", ticket.contact.trim())
                }
                put("language", activeLanguage)
                put("app_version", appVersion)
                put("device", "${Build.MANUFACTURER} ${Build.MODEL} (API ${Build.VERSION.SDK_INT})")
                put("created_at", ticket.createdAt)
            }
            val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url(cleanUrl)
                .header("Accept", "application/json")
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    TicketSubmitResult.Sent("کد پاسخ سرور: ${response.code}")
                } else {
                    TicketSubmitResult.Failed("سرور خطا برگرداند (${response.code})")
                }
            }
        }.getOrElse { ex ->
            TicketSubmitResult.Failed("خطای شبکه: ${ex.localizedMessage ?: "نامشخص"}")
        }
    }
}
