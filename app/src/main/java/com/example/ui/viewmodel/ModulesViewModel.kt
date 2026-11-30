package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.automation.DeviceSecurityAuditor
import com.example.automation.SecurityCheckItem
import com.example.data.local.AppDatabase
import com.example.data.local.AssistantRepository
import com.example.data.local.PaperWalletEntity
import com.example.data.local.PortfolioHoldingEntity
import com.example.data.local.TradeOrderEntity
import com.example.data.remote.GeminiApiClient
import com.example.data.remote.MarketNewsItem
import com.example.data.remote.StockMarketClient
import com.example.data.remote.StockQuote
import com.example.data.security.ApiSettingsRepository
import com.example.data.security.VoiceLanguage
import com.example.voice.AudioPlaybackManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

class ModulesViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val repository = AssistantRepository(db.memoryDao(), db.chatMessageDao(), db.tradingDao())
    private val settingsRepo = ApiSettingsRepository(application)
    private val stockClient = StockMarketClient()
    private val geminiClient = GeminiApiClient()
    private val audioPlayer = AudioPlaybackManager(application)

    val wallet: StateFlow<PaperWalletEntity?> = repository.walletFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PaperWalletEntity())

    val holdings: StateFlow<List<PortfolioHoldingEntity>> = repository.holdingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tradeOrders: StateFlow<List<TradeOrderEntity>> = repository.ordersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Stock Market state
    private val _selectedQuote = MutableStateFlow<StockQuote?>(null)
    val selectedQuote: StateFlow<StockQuote?> = _selectedQuote.asStateFlow()

    private val _marketNews = MutableStateFlow<List<MarketNewsItem>>(emptyList())
    val marketNews: StateFlow<List<MarketNewsItem>> = _marketNews.asStateFlow()

    private val _stockAiReport = MutableStateFlow("")
    val stockAiReport: StateFlow<String> = _stockAiReport.asStateFlow()

    private val _isLoadingStock = MutableStateFlow(false)
    val isLoadingStock: StateFlow<Boolean> = _isLoadingStock.asStateFlow()

    private val _stockError = MutableStateFlow<String?>(null)
    val stockError: StateFlow<String?> = _stockError.asStateFlow()

    private val _tradeFeedback = MutableStateFlow<String?>(null)
    val tradeFeedback: StateFlow<String?> = _tradeFeedback.asStateFlow()

    // Cybersecurity state
    private val _securityChecks = MutableStateFlow<List<SecurityCheckItem>>(emptyList())
    val securityChecks: StateFlow<List<SecurityCheckItem>> = _securityChecks.asStateFlow()

    private val _cyberAiReport = MutableStateFlow("")
    val cyberAiReport: StateFlow<String> = _cyberAiReport.asStateFlow()

    private val _isLoadingCyber = MutableStateFlow(false)
    val isLoadingCyber: StateFlow<Boolean> = _isLoadingCyber.asStateFlow()

    // Photo Vision Lab state
    private val _visionImageUri = MutableStateFlow<Uri?>(null)
    val visionImageUri: StateFlow<Uri?> = _visionImageUri.asStateFlow()

    private val _visionReport = MutableStateFlow("")
    val visionReport: StateFlow<String> = _visionReport.asStateFlow()

    private val _isLoadingVision = MutableStateFlow(false)
    val isLoadingVision: StateFlow<Boolean> = _isLoadingVision.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureWalletInitialized()
        }
    }

    fun ensureInitialStockLoaded() {
        if (_selectedQuote.value == null && !_isLoadingStock.value) {
            loadStock("AAPL")
        }
    }

    fun ensureSecurityAuditLoaded() {
        if (_securityChecks.value.isEmpty()) {
            refreshDeviceSecurityAudit()
        }
    }

    fun loadStock(symbol: String) {
        viewModelScope.launch {
            _isLoadingStock.value = true
            _stockError.value = null
            _stockAiReport.value = ""
            val quoteRes = stockClient.fetchQuote(symbol)
            quoteRes.onSuccess { quote ->
                _selectedQuote.value = quote
                val newsRes = stockClient.fetchMarketNews("${quote.symbol} ${quote.companyName}")
                newsRes.onSuccess { _marketNews.value = it }
            }.onFailure { err ->
                _stockError.value = err.localizedMessage ?: "Could not load stock quote."
            }
            _isLoadingStock.value = false
        }
    }

    fun analyzeSelectedStockWithAi() {
        val quote = _selectedQuote.value ?: return
        viewModelScope.launch {
            _isLoadingStock.value = true
            _stockError.value = null
            val gConfig = settingsRepo.getGeminiSnapshot()
            val prompt = """
Analyze ${quote.companyName} (${quote.symbol}) traded on ${quote.exchange}.
Current Price: ${quote.currency} ${quote.currentPrice}
Change: ${String.format("%+.2f", quote.changeAmount)} (${String.format("%+.2f", quote.changePercent)}%)
Day Range: ${quote.dayLow} - ${quote.dayHigh}

Provide:
1. Company Overview & Business Moat
2. Technical Momentum & Risk Analysis
3. Bull vs Bear Catalysts
4. Clear educational disclaimer (never personalized investment advice).
            """.trimIndent()

            val res = geminiClient.generatePlainAnalysis(
                apiKey = gConfig.apiKey,
                modelId = gConfig.modelId,
                systemInstruction = "You are Nehastyle Financial Research AI. Give concise, structured, objective stock & risk analysis.",
                prompt = prompt
            )
            res.onSuccess { _stockAiReport.value = it }
                .onFailure { _stockError.value = it.localizedMessage }
            _isLoadingStock.value = false
        }
    }

    fun executePaperTrade(side: String, sharesText: String) {
        val quote = _selectedQuote.value ?: return
        val shares = sharesText.toDoubleOrNull() ?: 0.0
        viewModelScope.launch {
            val res = repository.executePaperOrder(
                symbol = quote.symbol,
                companyName = quote.companyName,
                side = side,
                shares = shares,
                priceUsd = quote.currentPrice
            )
            _tradeFeedback.value = res.fold(
                onSuccess = { "Executed Paper Order: $it" },
                onFailure = { it.localizedMessage ?: "Order failed" }
            )
        }
    }

    fun resetPaperPortfolio() {
        viewModelScope.launch {
            repository.resetPaperPortfolio()
            _tradeFeedback.value = "Paper trading account reset to $100,000.00"
        }
    }

    fun clearTradeFeedback() {
        _tradeFeedback.value = null
    }

    fun refreshDeviceSecurityAudit() {
        _securityChecks.value = DeviceSecurityAuditor.runAudit(getApplication())
    }

    fun runEthicalCyberQuery(userInput: String) {
        val clean = userInput.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _isLoadingCyber.value = true
            val gConfig = settingsRepo.getGeminiSnapshot()
            val checksSummary = _securityChecks.value.joinToString("\n") { "- ${it.title}: ${it.status}" }
            val res = geminiClient.generatePlainAnalysis(
                apiKey = gConfig.apiKey,
                modelId = gConfig.modelId,
                systemInstruction = """
You are Nehastyle Ethical Cybersecurity Mentor.
Strictly follow defensive & legal ethical hacking principles:
- Explain vulnerabilities, OWASP concepts, device hardening, and authorized security report findings clearly.
- Teach ethical security concepts only for legal lab environments (TryHackMe, Hack The Box, OWASP Juice Shop, local VMs).
- REFUSE any request for unauthorized access, malware creation, phishing lures, or account compromise.
                """.trimIndent(),
                prompt = "Device Audit Context:\n$checksSummary\n\nUser Question / Authorized Log:\n$clean"
            )
            _cyberAiReport.value = res.getOrElse { it.localizedMessage ?: "Cybersecurity analysis failed." }
            _isLoadingCyber.value = false
        }
    }

    fun setVisionImageUri(uri: Uri?) {
        _visionImageUri.value = uri
        _visionReport.value = ""
    }

    fun analyzeVisionImage(prompt: String, speakResult: Boolean = false) {
        val uri = _visionImageUri.value ?: return
        viewModelScope.launch {
            _isLoadingVision.value = true
            val bitmap = withContext(Dispatchers.IO) { loadBitmap(uri) }
            if (bitmap == null) {
                _visionReport.value = "Unable to decode selected image."
                _isLoadingVision.value = false
                return@launch
            }
            val gConfig = settingsRepo.getGeminiSnapshot()
            val prefs = settingsRepo.getPreferencesSnapshot()
            val res = geminiClient.generatePlainAnalysis(
                apiKey = gConfig.apiKey,
                modelId = gConfig.modelId,
                systemInstruction = "You are Nehastyle Vision AI. Provide accurate object identification, scene description, OCR text extraction, and document insights. Respond in ${prefs.chatLanguage.label}.",
                prompt = prompt.ifBlank { "Identify all objects, describe the scene, and transcribe any visible text." },
                bitmap = bitmap
            )
            val text = res.getOrElse { it.localizedMessage ?: "Vision analysis failed." }
            _visionReport.value = text
            _isLoadingVision.value = false

            if (speakResult && res.isSuccess) {
                val elConfig = settingsRepo.getElevenLabsSnapshot()
                audioPlayer.speak(
                    text = text.take(800),
                    elevenLabsConfig = elConfig,
                    voiceLanguage = VoiceLanguage.ENGLISH,
                    allowDeviceFallback = prefs.useDeviceTtsFallback
                )
            }
        }
    }

    private fun loadBitmap(uri: Uri, maxEdgePx: Int = 1280): Bitmap? {
        return try {
            val resolver = getApplication<Application>().contentResolver
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val width = info.size.width
                    val height = info.size.height
                    val longest = max(width, height)
                    if (longest > maxEdgePx && width > 0 && height > 0) {
                        val scale = maxEdgePx.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            max(1, (width * scale).roundToInt()),
                            max(1, (height * scale).roundToInt())
                        )
                    }
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sampleSize = 1
                val longest = max(bounds.outWidth, bounds.outHeight)
                while (longest / sampleSize > maxEdgePx) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            }
        } catch (_: Exception) {
            null
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}
