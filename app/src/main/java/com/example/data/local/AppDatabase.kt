package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MemoryEntity::class,
        ChatSessionEntity::class,
        ChatMessageEntity::class,
        PortfolioHoldingEntity::class,
        TradeOrderEntity::class,
        PaperWalletEntity::class,
        VoiceMacroEntity::class,
        SmartReminderEntity::class,
        VoiceNoteEntity::class,
        TradingJournalEntity::class,
        WatchlistNoteEntity::class,
        PromptTemplateEntity::class,
        VerificationCheckEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao
    abstract fun chatSessionDao(): ChatSessionDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun tradingDao(): TradingDao
    abstract fun voiceMacroDao(): VoiceMacroDao
    abstract fun smartReminderDao(): SmartReminderDao
    abstract fun voiceNoteDao(): VoiceNoteDao
    abstract fun tradingJournalDao(): TradingJournalDao
    abstract fun watchlistNoteDao(): WatchlistNoteDao
    abstract fun promptTemplateDao(): PromptTemplateDao
    abstract fun verificationCheckDao(): VerificationCheckDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nehastyle_ai.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
