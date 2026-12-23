package com.example

import android.app.Application
import com.example.data.local.AvaDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.remote.SupportTicketApi
import com.example.data.repository.AvaRepository
import com.example.domain.DocumentExporter
import com.example.domain.ModelDownloadManager
import com.example.domain.SherpaOnnxEngine

class AvaApplication : Application() {
    val database by lazy { AvaDatabase.getInstance(this) }
    val preferences by lazy { PreferencesRepository(this) }
    val ticketApi by lazy { SupportTicketApi() }
    val exporter by lazy { DocumentExporter(this) }
    val modelDownloadManager by lazy { ModelDownloadManager(this) }
    val sherpaEngine by lazy { SherpaOnnxEngine(this) }
    val repository by lazy {
        AvaRepository(
            transcriptDao = database.transcriptDao(),
            glossaryDao = database.glossaryDao(),
            ticketDao = database.supportTicketDao(),
            ticketApi = ticketApi
        )
    }
}
