package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TranscriptDao {
    @Query("SELECT * FROM transcripts ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<TranscriptEntity>>

    @Query("SELECT * FROM transcripts WHERE id = :id")
    fun observeById(id: Long): Flow<TranscriptEntity?>

    @Query("SELECT * FROM transcripts WHERE id = :id")
    suspend fun getById(id: Long): TranscriptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TranscriptEntity): Long

    @Update
    suspend fun update(item: TranscriptEntity)

    @Query("DELETE FROM transcripts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM transcripts")
    fun observeCount(): Flow<Int>
}

@Dao
interface GlossaryDao {
    @Query("SELECT * FROM glossary_terms ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<GlossaryTermEntity>>

    @Query("SELECT * FROM glossary_terms ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<GlossaryTermEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(term: GlossaryTermEntity): Long

    @Update
    suspend fun update(term: GlossaryTermEntity)

    @Delete
    suspend fun delete(term: GlossaryTermEntity)
}

@Dao
interface SupportTicketDao {
    @Query("SELECT * FROM support_tickets ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SupportTicketEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(ticket: SupportTicketEntity): Long

    @Update
    suspend fun update(ticket: SupportTicketEntity)

    @Query("DELETE FROM support_tickets WHERE id = :id")
    suspend fun deleteById(id: Long)
}
