package com.example.data.local

import kotlinx.coroutines.flow.Flow

class AssistantRepository(
    private val memoryDao: MemoryDao,
    private val chatDao: ChatMessageDao,
    private val tradingDao: TradingDao,
    private val chatSessionDao: ChatSessionDao? = null
) {
    val memoriesFlow: Flow<List<MemoryEntity>> = memoryDao.observeAllMemories()
    val messagesFlow: Flow<List<ChatMessageEntity>> = chatDao.observeAllMessages()
    val sessionsFlow: Flow<List<ChatSessionEntity>>? = chatSessionDao?.observeAllSessions()
    val walletFlow: Flow<PaperWalletEntity?> = tradingDao.observeWallet()
    val holdingsFlow: Flow<List<PortfolioHoldingEntity>> = tradingDao.observeHoldings()
    val ordersFlow: Flow<List<TradeOrderEntity>> = tradingDao.observeOrders()

    suspend fun getRecentMemories(limit: Int = 25): List<MemoryEntity> =
        memoryDao.getRecentMemories(limit)

    suspend fun ensureCreatorIdentitySeeded(alreadySeededCheck: Boolean, markSeeded: () -> Unit) {
        if (alreadySeededCheck) return
        val existing = memoryDao.getRecentMemories(50)
        if (existing.none { it.content.contains("Onik", ignoreCase = true) }) {
            memoryDao.insertMemory(
                MemoryEntity(
                    category = "PERSON",
                    content = "Onik is my creator and boss.",
                    source = "Core Identity"
                )
            )
        }
        markSeeded()
    }

    suspend fun ensureDefaultSession() {
        val dao = chatSessionDao ?: return
        if (dao.getSessionById("default") == null) {
            dao.upsertSession(ChatSessionEntity(id = "default", title = "Main Assistant"))
        }
    }

    suspend fun createSession(title: String = "New Chat"): ChatSessionEntity {
        val id = "session_${System.currentTimeMillis()}"
        val session = ChatSessionEntity(id = id, title = title.trim().ifBlank { "New Chat" })
        chatSessionDao?.upsertSession(session)
        return session
    }

    suspend fun renameSession(id: String, title: String) {
        val clean = title.trim()
        if (clean.isNotBlank()) {
            chatSessionDao?.renameSession(id, clean)
        }
    }

    suspend fun setSessionPinned(id: String, pinned: Boolean) {
        chatSessionDao?.setSessionPinned(id, pinned)
    }

    suspend fun touchSessionWithPreview(id: String, userMessage: String) {
        val dao = chatSessionDao ?: return
        val existing = dao.getSessionById(id)
        if (existing == null) {
            dao.upsertSession(ChatSessionEntity(id = id, title = userMessage.trim().take(36).ifBlank { "Chat Session" }))
        } else if (existing.title == "New Chat" || existing.title == "Main Assistant") {
            val preview = userMessage.trim().take(36)
            if (preview.isNotBlank() && existing.id != "default") {
                dao.renameSession(id, preview)
            } else {
                dao.touchSession(id)
            }
        } else {
            dao.touchSession(id)
        }
    }

    suspend fun deleteSession(id: String) {
        chatDao.deleteMessagesForSession(id)
        chatSessionDao?.deleteSessionById(id)
        if (id == "default") {
            ensureDefaultSession()
        }
    }

    suspend fun saveMemory(category: String, content: String, source: String = "Conversation") {
        val trimmed = content.trim()
        if (trimmed.isBlank()) return
        memoryDao.insertMemory(
            MemoryEntity(
                category = category.uppercase(),
                content = trimmed,
                source = source
            )
        )
    }

    suspend fun updateMemory(memory: MemoryEntity, newContent: String, newCategory: String) {
        memoryDao.updateMemory(
            memory.copy(
                content = newContent.trim(),
                category = newCategory.uppercase(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteMemory(id: Long) = memoryDao.deleteMemoryById(id)
    suspend fun clearAllMemories() = memoryDao.deleteAllMemories()

    suspend fun getRecentMessages(limit: Int = 16): List<ChatMessageEntity> =
        chatDao.getRecentMessages(limit).reversed()

    suspend fun getRecentMessagesForSession(sessionId: String, limit: Int = 16): List<ChatMessageEntity> =
        chatDao.getRecentMessagesForSession(sessionId, limit).reversed()

    suspend fun addMessage(message: ChatMessageEntity): Long = chatDao.insertMessage(message)
    suspend fun setMessagePinned(id: Long, pinned: Boolean) = chatDao.setMessagePinned(id, pinned)
    suspend fun deleteMessage(id: Long) = chatDao.deleteMessageById(id)
    suspend fun clearChatHistory(keepPinned: Boolean = false) {
        if (keepPinned) chatDao.clearUnpinnedMessages() else chatDao.clearAllMessages()
    }

    suspend fun clearChatHistoryForSession(sessionId: String, keepPinned: Boolean = false) {
        if (keepPinned) {
            chatDao.clearUnpinnedMessagesForSession(sessionId)
        } else {
            chatDao.deleteMessagesForSession(sessionId)
        }
    }

    suspend fun ensureWalletInitialized() {
        if (tradingDao.getWallet() == null) {
            tradingDao.upsertWallet(PaperWalletEntity(id = 1, cashBalanceUsd = 100_000.0))
        }
    }

    suspend fun executePaperOrder(
        symbol: String,
        companyName: String,
        side: String,
        shares: Double,
        priceUsd: Double
    ): Result<String> {
        if (shares <= 0.0 || priceUsd <= 0.0) {
            return Result.failure(IllegalArgumentException("Invalid share quantity or price."))
        }
        ensureWalletInitialized()
        val wallet = tradingDao.getWallet() ?: PaperWalletEntity()
        val total = shares * priceUsd
        val upperSymbol = symbol.trim().uppercase()

        if (side == "BUY") {
            if (wallet.cashBalanceUsd < total) {
                return Result.failure(IllegalStateException("Insufficient virtual cash balance."))
            }
            val existing = tradingDao.getHolding(upperSymbol)
            val newShares = (existing?.shares ?: 0.0) + shares
            val newAvgCost = if (existing == null) {
                priceUsd
            } else {
                ((existing.shares * existing.averageCostUsd) + total) / newShares
            }
            tradingDao.upsertWallet(wallet.copy(cashBalanceUsd = wallet.cashBalanceUsd - total, updatedAt = System.currentTimeMillis()))
            tradingDao.upsertHolding(
                PortfolioHoldingEntity(
                    symbol = upperSymbol,
                    companyName = companyName,
                    shares = newShares,
                    averageCostUsd = newAvgCost
                )
            )
        } else {
            val existing = tradingDao.getHolding(upperSymbol)
                ?: return Result.failure(IllegalStateException("You do not hold $upperSymbol."))
            if (existing.shares + 1e-6 < shares) {
                return Result.failure(IllegalStateException("Not enough shares of $upperSymbol to sell."))
            }
            val remaining = existing.shares - shares
            tradingDao.upsertWallet(wallet.copy(cashBalanceUsd = wallet.cashBalanceUsd + total, updatedAt = System.currentTimeMillis()))
            if (remaining <= 0.0001) {
                tradingDao.deleteHolding(upperSymbol)
            } else {
                tradingDao.upsertHolding(existing.copy(shares = remaining, updatedAt = System.currentTimeMillis()))
            }
        }

        tradingDao.insertOrder(
            TradeOrderEntity(
                symbol = upperSymbol,
                companyName = companyName,
                side = side,
                shares = shares,
                priceUsd = priceUsd,
                totalUsd = total
            )
        )
        return Result.success("$side $shares $upperSymbol @ $${String.format("%.2f", priceUsd)}")
    }

    suspend fun resetPaperPortfolio() {
        tradingDao.clearHoldings()
        tradingDao.clearOrders()
        tradingDao.upsertWallet(PaperWalletEntity(id = 1, cashBalanceUsd = 100_000.0))
    }
}
