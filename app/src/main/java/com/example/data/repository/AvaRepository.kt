package com.example.data.repository

import com.example.data.local.GlossaryDao
import com.example.data.local.GlossaryTermEntity
import com.example.data.local.SupportTicketDao
import com.example.data.local.SupportTicketEntity
import com.example.data.local.TranscriptDao
import com.example.data.local.TranscriptEntity
import com.example.data.model.TicketStatus
import com.example.data.remote.SupportTicketApi
import com.example.data.remote.TicketSubmitResult
import kotlinx.coroutines.flow.Flow

class AvaRepository(
    private val transcriptDao: TranscriptDao,
    private val glossaryDao: GlossaryDao,
    private val ticketDao: SupportTicketDao,
    private val ticketApi: SupportTicketApi
) {
    val transcripts: Flow<List<TranscriptEntity>> = transcriptDao.observeAll()
    val glossaryTerms: Flow<List<GlossaryTermEntity>> = glossaryDao.observeAll()
    val tickets: Flow<List<SupportTicketEntity>> = ticketDao.observeAll()

    fun observeTranscript(id: Long): Flow<TranscriptEntity?> = transcriptDao.observeById(id)

    suspend fun getTranscript(id: Long): TranscriptEntity? = transcriptDao.getById(id)

    suspend fun saveTranscript(item: TranscriptEntity): Long = transcriptDao.insert(item)

    suspend fun updateTranscript(item: TranscriptEntity) = transcriptDao.update(item)

    suspend fun deleteTranscript(id: Long) = transcriptDao.deleteById(id)

    suspend fun getGlossaryOnce(): List<GlossaryTermEntity> = glossaryDao.getAllOnce()

    suspend fun addGlossaryTerm(canonical: String, wrongVariant: String, note: String): Long {
        return glossaryDao.insert(
            GlossaryTermEntity(
                canonicalWord = canonical.trim(),
                wrongVariant = wrongVariant.trim(),
                note = note.trim()
            )
        )
    }

    suspend fun deleteGlossaryTerm(term: GlossaryTermEntity) = glossaryDao.delete(term)

    suspend fun submitSupportTicket(
        subject: String,
        category: String,
        message: String,
        contact: String,
        webhookUrl: String,
        activeLanguage: String
    ): TicketSubmitResult {
        val draft = SupportTicketEntity(
            subject = subject.trim(),
            category = category,
            message = message.trim(),
            contact = contact.trim(),
            status = TicketStatus.PENDING.key
        )
        val rowId = ticketDao.insert(draft)
        val saved = draft.copy(id = rowId)

        val result = ticketApi.submitTicket(webhookUrl, saved, activeLanguage)
        val updated = when (result) {
            is TicketSubmitResult.Sent -> saved.copy(
                status = TicketStatus.SENT.key,
                serverResponse = result.serverInfo
            )
            is TicketSubmitResult.StoredLocally -> saved.copy(
                status = TicketStatus.LOCAL_ONLY.key,
                serverResponse = result.reason
            )
            is TicketSubmitResult.Failed -> saved.copy(
                status = TicketStatus.FAILED.key,
                serverResponse = result.error
            )
        }
        ticketDao.update(updated)
        return result
    }

    suspend fun retryTicket(
        ticket: SupportTicketEntity,
        webhookUrl: String,
        activeLanguage: String
    ): TicketSubmitResult {
        val result = ticketApi.submitTicket(webhookUrl, ticket, activeLanguage)
        val updated = when (result) {
            is TicketSubmitResult.Sent -> ticket.copy(
                status = TicketStatus.SENT.key,
                serverResponse = result.serverInfo
            )
            is TicketSubmitResult.StoredLocally -> ticket.copy(
                status = TicketStatus.LOCAL_ONLY.key,
                serverResponse = result.reason
            )
            is TicketSubmitResult.Failed -> ticket.copy(
                status = TicketStatus.FAILED.key,
                serverResponse = result.error
            )
        }
        ticketDao.update(updated)
        return result
    }

    suspend fun deleteTicket(id: Long) = ticketDao.deleteById(id)
}
