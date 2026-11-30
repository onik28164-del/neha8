package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VoiceMacroDao {
    @Query("SELECT * FROM voice_macros ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<VoiceMacroEntity>>

    @Query("SELECT * FROM voice_macros")
    suspend fun getAll(): List<VoiceMacroEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(macro: VoiceMacroEntity): Long

    @Update
    suspend fun update(macro: VoiceMacroEntity)

    @Query("DELETE FROM voice_macros WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SmartReminderDao {
    @Query("SELECT * FROM smart_reminders ORDER BY isCompleted ASC, createdAt DESC")
    fun observeAll(): Flow<List<SmartReminderEntity>>

    @Query("SELECT * FROM smart_reminders WHERE isCompleted = 0")
    suspend fun getPending(): List<SmartReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: SmartReminderEntity): Long

    @Update
    suspend fun update(reminder: SmartReminderEntity)

    @Query("DELETE FROM smart_reminders WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface VoiceNoteDao {
    @Query("SELECT * FROM voice_notes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<VoiceNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: VoiceNoteEntity): Long

    @Query("DELETE FROM voice_notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface TradingJournalDao {
    @Query("SELECT * FROM trading_journal ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<TradingJournalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: TradingJournalEntity): Long

    @Update
    suspend fun update(entry: TradingJournalEntity)

    @Query("DELETE FROM trading_journal WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface WatchlistNoteDao {
    @Query("SELECT * FROM watchlist_notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<WatchlistNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: WatchlistNoteEntity)

    @Query("DELETE FROM watchlist_notes WHERE symbol = :symbol")
    suspend fun deleteBySymbol(symbol: String)
}

@Dao
interface PromptTemplateDao {
    @Query("SELECT * FROM prompt_templates ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<PromptTemplateEntity>>

    @Query("SELECT COUNT(*) FROM prompt_templates")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(template: PromptTemplateEntity): Long

    @Query("DELETE FROM prompt_templates WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface VerificationCheckDao {
    @Query("SELECT * FROM verification_checks ORDER BY checkedAt DESC LIMIT 50")
    fun observeAll(): Flow<List<VerificationCheckEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(check: VerificationCheckEntity): Long

    @Query("DELETE FROM verification_checks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM verification_checks")
    suspend fun clearAll()
}
