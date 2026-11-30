package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // PREFERENCE, FACT, PERSON, GOAL
    val content: String,
    val source: String = "Conversation",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String = "default",
    val role: String, // "user" | "assistant"
    val chatText: String,
    val speechText: String = "",
    val imageUri: String? = null,
    val intentType: String? = null,
    val intentSummary: String? = null,
    val isPinned: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "portfolio_holdings")
data class PortfolioHoldingEntity(
    @PrimaryKey val symbol: String,
    val companyName: String,
    val shares: Double,
    val averageCostUsd: Double,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "trade_orders")
data class TradeOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val companyName: String,
    val side: String, // BUY | SELL
    val shares: Double,
    val priceUsd: Double,
    val totalUsd: Double,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "paper_wallet")
data class PaperWalletEntity(
    @PrimaryKey val id: Int = 1,
    val cashBalanceUsd: Double = 100_000.0,
    val updatedAt: Long = System.currentTimeMillis()
)
