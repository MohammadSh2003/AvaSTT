package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transcripts")
data class TranscriptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val rawText: String,
    val processedText: String,
    val languageCode: String,
    val modelName: String,
    val sourceType: String,
    val sourceFileName: String? = null,
    val sourceUri: String? = null,
    val mimeType: String? = null,
    val durationSeconds: Int = 0,
    val fileSizeBytes: Long = 0L,
    val needsModelDecoding: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "glossary_terms")
data class GlossaryTermEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val canonicalWord: String,
    val wrongVariant: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "support_tickets")
data class SupportTicketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val subject: String,
    val category: String,
    val message: String,
    val contact: String,
    val status: String,
    val serverResponse: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
