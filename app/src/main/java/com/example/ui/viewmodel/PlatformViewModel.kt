package com.example.ui.viewmodel

import android.app.Application
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.automation.VoiceCommandRouter
import com.example.data.local.AppDatabase
import com.example.data.local.AssistantRepository
import com.example.data.remote.GeminiApiClient
import com.example.data.remote.firebase.FirebaseAiService
import com.example.data.remote.firebase.ImageStudioModel
import com.example.data.remote.firebase.StudioAspectRatio
import com.example.data.remote.firestore.AccountStatus
import com.example.data.remote.firestore.AiRateLimiter
import com.example.data.remote.firestore.AppThemeMode
import com.example.data.remote.firestore.CloudAuditLog
import com.example.data.remote.firestore.CloudBackupSnapshot
import com.example.data.remote.firestore.CloudMemory
import com.example.data.remote.firestore.CloudStudioHistory
import com.example.data.remote.firestore.CloudTodoTask
import com.example.data.remote.firestore.CloudUserProfile
import com.example.data.remote.firestore.CloudWorkflow
import com.example.data.remote.firestore.GoogleAuthManager
import com.example.data.remote.firestore.PlatformFirestoreRepository
import com.example.data.remote.firestore.PlatformSystemConfig
import com.example.data.remote.firestore.StudioType
import com.example.data.remote.firestore.TodoPriority
import com.example.data.remote.firestore.UserRole
import com.example.data.security.ApiSettingsRepository
import androidx.credentials.CredentialManager
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val _isSigningIn = MutableStateFlow(false)
    val isSigningIn: StateFlow<Boolean> = _isSigningIn.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private var attemptedSilent = false

    fun tryAutoSignInIfNeeded(activityContext: android.content.Context) {
        if (attemptedSilent || Firebase.auth.currentUser != null) return
        attemptedSilent = true
        val credentialManager = CredentialManager.create(activityContext)
        _isSigningIn.value = true
        GoogleAuthManager.attemptAutoSignIn(
            context = activityContext,
            credentialManager = credentialManager,
            scope = viewModelScope,
            onAuthSuccess = {
                _authError.value = null
                _isSigningIn.value = false
            },
            onUnauthenticated = {
                _isSigningIn.value = false
            }
        )
    }

    fun signInWithGoogle(activityContext: android.content.Context) {
        val credentialManager = CredentialManager.create(activityContext)
        _isSigningIn.value = true
        _authError.value = null
        GoogleAuthManager.signInWithGoogle(
            context = activityContext,
            credentialManager = credentialManager,
            scope = viewModelScope,
            onAuthSuccess = {
                _authError.value = null
                _isSigningIn.value = false
            },
            onAuthError = { msg ->
                _authError.value = msg
                _isSigningIn.value = false
            },
            onAuthCancelled = {
                _isSigningIn.value = false
            }
        )
    }

    fun clearAuthError() {
        _authError.value = null
    }
}

class PlatformViewModel(
    private val application: Application,
    val currentUserId: String,
    private val currentUser: FirebaseUser,
    private val firestoreRepo: PlatformFirestoreRepository = PlatformFirestoreRepository(application),
    private val settingsRepo: ApiSettingsRepository = ApiSettingsRepository(application)
) : AndroidViewModel(application) {

    private val geminiClient = GeminiApiClient()
    private val db = AppDatabase.getInstance(application)
    private val localRepo = AssistantRepository(db.memoryDao(), db.chatMessageDao(), db.tradingDao(), db.chatSessionDao())

    private val _userProfile = MutableStateFlow<CloudUserProfile?>(null)
    val userProfile: StateFlow<CloudUserProfile?> = _userProfile.asStateFlow()

    private val _systemConfig = MutableStateFlow(PlatformSystemConfig())
    val systemConfig: StateFlow<PlatformSystemConfig> = _systemConfig.asStateFlow()

    private val _allUsers = MutableStateFlow<List<CloudUserProfile>>(emptyList())
    val allUsers: StateFlow<List<CloudUserProfile>> = _allUsers.asStateFlow()

    private val _auditLogs = MutableStateFlow<List<CloudAuditLog>>(emptyList())
    val auditLogs: StateFlow<List<CloudAuditLog>> = _auditLogs.asStateFlow()

    private val _todos = MutableStateFlow<List<CloudTodoTask>>(emptyList())
    val todos: StateFlow<List<CloudTodoTask>> = _todos.asStateFlow()

    private val _workflows = MutableStateFlow<List<CloudWorkflow>>(emptyList())
    val workflows: StateFlow<List<CloudWorkflow>> = _workflows.asStateFlow()

    private val _studioHistory = MutableStateFlow<List<CloudStudioHistory>>(emptyList())
    val studioHistory: StateFlow<List<CloudStudioHistory>> = _studioHistory.asStateFlow()

    private val _backups = MutableStateFlow<List<CloudBackupSnapshot>>(emptyList())
    val backups: StateFlow<List<CloudBackupSnapshot>> = _backups.asStateFlow()

    private val _cloudMemories = MutableStateFlow<List<CloudMemory>>(emptyList())
    val cloudMemories: StateFlow<List<CloudMemory>> = _cloudMemories.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _dailySummaryText = MutableStateFlow("")
    val dailySummaryText: StateFlow<String> = _dailySummaryText.asStateFlow()

    // Image Studio
    private val _imagePrompt = MutableStateFlow("")
    val imagePrompt: StateFlow<String> = _imagePrompt.asStateFlow()

    private val _selectedAspectRatio = MutableStateFlow(StudioAspectRatio.SQUARE_1_1)
    val selectedAspectRatio: StateFlow<StudioAspectRatio> = _selectedAspectRatio.asStateFlow()

    private val _selectedImageModel = MutableStateFlow(ImageStudioModel.NANO_BANANA_2_1)
    val selectedImageModel: StateFlow<ImageStudioModel> = _selectedImageModel.asStateFlow()

    private val _sourceImageBitmap = MutableStateFlow<Bitmap?>(null)
    val sourceImageBitmap: StateFlow<Bitmap?> = _sourceImageBitmap.asStateFlow()

    private val _generatedImageBitmap = MutableStateFlow<Bitmap?>(null)
    val generatedImageBitmap: StateFlow<Bitmap?> = _generatedImageBitmap.asStateFlow()

    private val _isGeneratingImage = MutableStateFlow(false)
    val isGeneratingImage: StateFlow<Boolean> = _isGeneratingImage.asStateFlow()

    // Video Studio
    private val _videoUri = MutableStateFlow<Uri?>(null)
    val videoUri: StateFlow<Uri?> = _videoUri.asStateFlow()

    private val _videoTopicInput = MutableStateFlow("")
    val videoTopicInput: StateFlow<String> = _videoTopicInput.asStateFlow()

    private val _videoTone = MutableStateFlow("Cinematic")
    val videoTone: StateFlow<String> = _videoTone.asStateFlow()

    private val _videoOutputText = MutableStateFlow("")
    val videoOutputText: StateFlow<String> = _videoOutputText.asStateFlow()

    private val _videoThumbnailBitmap = MutableStateFlow<Bitmap?>(null)
    val videoThumbnailBitmap: StateFlow<Bitmap?> = _videoThumbnailBitmap.asStateFlow()

    private val _isLoadingVideoAi = MutableStateFlow(false)
    val isLoadingVideoAi: StateFlow<Boolean> = _isLoadingVideoAi.asStateFlow()

    // Coding Studio
    private val _codeLanguage = MutableStateFlow("JavaScript")
    val codeLanguage: StateFlow<String> = _codeLanguage.asStateFlow()

    private val _codePrompt = MutableStateFlow("")
    val codePrompt: StateFlow<String> = _codePrompt.asStateFlow()

    private val _codeEditorText = MutableStateFlow(
        "// Isolated JavaScript Sandbox Ready\nfunction greet(name) {\n  return `Hello \${name}, welcome to Nehastyle Coding Studio!`;\n}\nconsole.log(greet('Creator'));"
    )
    val codeEditorText: StateFlow<String> = _codeEditorText.asStateFlow()

    private val _codeAiNotes = MutableStateFlow("")
    val codeAiNotes: StateFlow<String> = _codeAiNotes.asStateFlow()

    private val _sandboxOutput = MutableStateFlow("Tap 'Run Sandbox' to execute isolated JavaScript safely.")
    val sandboxOutput: StateFlow<String> = _sandboxOutput.asStateFlow()

    private val _isLoadingCodeAi = MutableStateFlow(false)
    val isLoadingCodeAi: StateFlow<Boolean> = _isLoadingCodeAi.asStateFlow()

    // Text & Keyboard Helper
    private val _textHelperInput = MutableStateFlow("")
    val textHelperInput: StateFlow<String> = _textHelperInput.asStateFlow()

    private val _textHelperTone = MutableStateFlow("Professional")
    val textHelperTone: StateFlow<String> = _textHelperTone.asStateFlow()

    private val _textHelperTargetLanguage = MutableStateFlow("English")
    val textHelperTargetLanguage: StateFlow<String> = _textHelperTargetLanguage.asStateFlow()

    private val _textHelperOutput = MutableStateFlow("")
    val textHelperOutput: StateFlow<String> = _textHelperOutput.asStateFlow()

    private val _isLoadingTextHelper = MutableStateFlow(false)
    val isLoadingTextHelper: StateFlow<Boolean> = _isLoadingTextHelper.asStateFlow()

    private var adminWatchJob: Job? = null

    init {
        bootstrapAndObserve()
    }

    private fun bootstrapAndObserve() {
        viewModelScope.launch {
            val prefs = settingsRepo.getPreferencesSnapshot()
            firestoreRepo.ensureUserAndOwnerBootstrap(
                user = currentUser,
                preferredTheme = prefs.themeMode.name,
                preferredLanguage = prefs.primaryLanguage.englishLabel
            ).onFailure { err ->
                _errorBanner.value = err.localizedMessage ?: "Cloud profile sync warning."
            }
        }
        viewModelScope.launch {
            firestoreRepo.observeUserProfile(currentUserId)
                .catch { /* logged by repository */ }
                .collectLatest { prof ->
                    _userProfile.value = prof
                    val admin = prof != null && (UserRole.safeParse(prof.role) != UserRole.USER ||
                        GoogleAuthManager.isOwnerEmail(currentUser.email, currentUser.isEmailVerified))
                    startRoleSpecificObservers(admin)
                }
        }
        viewModelScope.launch {
            firestoreRepo.observeSystemConfig(currentUserId)
                .catch { /* fallback to defaults */ }
                .collectLatest { _systemConfig.value = it }
        }
        viewModelScope.launch {
            firestoreRepo.observeUserTodos(currentUserId)
                .catch { /* ignore transient error */ }
                .collectLatest { _todos.value = it }
        }
        viewModelScope.launch {
            firestoreRepo.observeUserWorkflows(currentUserId)
                .catch { /* ignore transient error */ }
                .collectLatest { _workflows.value = it }
        }
        viewModelScope.launch {
            firestoreRepo.observeStudioHistory(currentUserId)
                .catch { /* ignore transient error */ }
                .collectLatest { _studioHistory.value = it }
        }
        viewModelScope.launch {
            firestoreRepo.observeUserBackups(currentUserId)
                .catch { /* ignore transient error */ }
                .collectLatest { _backups.value = it }
        }
        viewModelScope.launch {
            firestoreRepo.observeUserMemories(currentUserId)
                .catch { /* ignore transient error */ }
                .collectLatest { _cloudMemories.value = it }
        }
    }

    private fun startRoleSpecificObservers(isAdmin: Boolean) {
        adminWatchJob?.cancel()
        adminWatchJob = viewModelScope.launch {
            launch {
                firestoreRepo.observeAuditLogs(currentUserId, isAdmin)
                    .catch { /* logged */ }
                    .collectLatest { _auditLogs.value = it }
            }
            if (isAdmin) {
                launch {
                    firestoreRepo.observeAllUsersForAdmin(currentUserId)
                        .catch { /* logged */ }
                        .collectLatest { _allUsers.value = it }
                }
            }
        }
    }

    fun isCurrentUserAdmin(): Boolean {
        val role = UserRole.safeParse(_userProfile.value?.role)
        return role == UserRole.ADMIN || role == UserRole.OWNER ||
            GoogleAuthManager.isOwnerEmail(currentUser.email, currentUser.isEmailVerified)
    }

    fun clearBanners() {
        _statusBanner.value = null
        _errorBanner.value = null
    }

    private fun checkAiAllowed(featureEnabled: Boolean, featureName: String): Boolean {
        val cfg = _systemConfig.value
        if (cfg.emergencyStopped) {
            _errorBanner.value = "Emergency Stop is active in Admin Control Panel. AI features are paused."
            return false
        }
        if (cfg.maintenanceMode && !isCurrentUserAdmin()) {
            _errorBanner.value = "Platform maintenance mode is active. Please check back shortly."
            return false
        }
        if (!featureEnabled) {
            _errorBanner.value = "$featureName is currently disabled by an administrator."
            return false
        }
        if (!AiRateLimiter.checkAndRecord(cfg.maxRequestsPerMinute)) {
            _errorBanner.value = "Rate limit exceeded (${cfg.maxRequestsPerMinute} requests/min). Please wait briefly."
            return false
        }
        return true
    }

    // --- Image Studio ---
    fun setImagePrompt(v: String) { _imagePrompt.value = v }
    fun setAspectRatio(r: StudioAspectRatio) { _selectedAspectRatio.value = r }
    fun setImageModel(m: ImageStudioModel) { _selectedImageModel.value = m }
    fun clearSourceImage() { _sourceImageBitmap.value = null }

    fun loadSourceImage(uri: Uri) {
        viewModelScope.launch {
            val bmp = decodeBitmap(uri)
            if (bmp == null) _errorBanner.value = "Unable to load selected image."
            else _sourceImageBitmap.value = bmp
        }
    }

    fun generateImage() {
        val prompt = _imagePrompt.value.trim()
        if (prompt.isBlank()) {
            _errorBanner.value = "Enter an image prompt or editing instruction first."
            return
        }
        if (!checkAiAllowed(_systemConfig.value.imageStudioEnabled, "AI Image Studio")) return
        viewModelScope.launch {
            _isGeneratingImage.value = true
            _errorBanner.value = null
            val res = FirebaseAiService.generateOrEditImage(
                prompt = prompt,
                inputBitmap = _sourceImageBitmap.value,
                aspectRatio = _selectedAspectRatio.value,
                modelChoice = _selectedImageModel.value
            )
            res.onSuccess { bmp ->
                _generatedImageBitmap.value = bmp
                _statusBanner.value = "Image generated using ${_selectedImageModel.value.displayName}"
                firestoreRepo.saveStudioHistory(
                    studioType = StudioType.IMAGE,
                    prompt = prompt,
                    resultSummary = "Generated ${_selectedAspectRatio.value.label} image (${bmp.width}x${bmp.height})",
                    modelUsed = _selectedImageModel.value.modelId
                )
                firestoreRepo.logAuditEvent("AI_USAGE", "INFO", "Image Studio: ${prompt.take(80)}")
            }.onFailure { err ->
                _errorBanner.value = err.localizedMessage ?: "Image generation failed."
            }
            _isGeneratingImage.value = false
        }
    }

    fun saveGeneratedImageToGallery() {
        val bmp = _generatedImageBitmap.value ?: return
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val filename = "nehastyle_${System.currentTimeMillis()}.png"
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/NehastyleAI")
                            put(MediaStore.Images.Media.IS_PENDING, 1)
                        }
                    }
                    val resolver = application.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: throw IllegalStateException("Could not create MediaStore entry.")
                    resolver.openOutputStream(uri)?.use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        values.clear()
                        values.put(MediaStore.Images.Media.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                    }
                    filename
                }
            }
            saved.onSuccess { name -> _statusBanner.value = "Saved to Pictures/NehastyleAI/$name" }
                .onFailure { _errorBanner.value = it.localizedMessage ?: "Failed to save image." }
        }
    }

    fun shareGeneratedImage(): Intent? {
        val bmp = _generatedImageBitmap.value ?: return null
        return runCatching {
            val dir = File(application.cacheDir, "shared_exports").apply { mkdirs() }
            val file = File(dir, "nehastyle_art_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
            val uri = FileProvider.getUriForFile(application, "${application.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrNull()
    }

    // --- Video Studio ---
    fun setVideoUri(uri: Uri?) { _videoUri.value = uri }
    fun setVideoTopic(v: String) { _videoTopicInput.value = v }
    fun setVideoTone(v: String) { _videoTone.value = v }

    fun runVideoStudioTask(mode: String) {
        val topic = _videoTopicInput.value.trim()
        if (topic.isBlank()) {
            _errorBanner.value = "Describe your video topic or idea first."
            return
        }
        if (!checkAiAllowed(_systemConfig.value.videoStudioEnabled, "AI Video Studio")) return
        viewModelScope.launch {
            _isLoadingVideoAi.value = true
            _errorBanner.value = null
            val gCfg = settingsRepo.getGeminiSnapshot()
            val prompt = when (mode) {
                "CAPTIONS" -> "Generate 5 viral YouTube/Reels/TikTok titles, engaging caption copy, and 15 targeted hashtags for a ${_videoTone.value} video about: $topic"
                else -> "Write a complete scene-by-scene ${_videoTone.value} video script (Hook, Visual B-roll cues, Voiceover lines, CTA) for: $topic"
            }
            val res = geminiClient.generatePlainAnalysis(
                apiKey = gCfg.apiKey,
                modelId = _systemConfig.value.defaultAiModel,
                systemInstruction = "You are Nehastyle Video Creative Director. Produce sharp, production-ready video scripts, shot lists, titles, captions, and hashtags.",
                prompt = prompt
            )
            res.onSuccess { out ->
                _videoOutputText.value = out
                firestoreRepo.saveStudioHistory(StudioType.VIDEO, "$mode: $topic", out.take(1500), _systemConfig.value.defaultAiModel)
            }.onFailure { _errorBanner.value = it.localizedMessage ?: "Video Studio generation failed." }
            _isLoadingVideoAi.value = false
        }
    }

    fun generateVideoThumbnail() {
        val topic = _videoTopicInput.value.trim()
        if (topic.isBlank()) {
            _errorBanner.value = "Describe your video topic first to design a thumbnail."
            return
        }
        if (!checkAiAllowed(_systemConfig.value.videoStudioEnabled && _systemConfig.value.imageStudioEnabled, "Thumbnail Creator")) return
        viewModelScope.launch {
            _isLoadingVideoAi.value = true
            val res = FirebaseAiService.generateOrEditImage(
                prompt = "High-contrast 16:9 YouTube video thumbnail visual, dramatic ${_videoTone.value} lighting, futuristic composition, clean focal subject representing: $topic. No watermarks.",
                aspectRatio = StudioAspectRatio.LANDSCAPE_16_9,
                modelChoice = ImageStudioModel.NANO_BANANA_2_1
            )
            res.onSuccess { bmp ->
                _videoThumbnailBitmap.value = bmp
                _statusBanner.value = "16:9 Video Thumbnail created!"
            }.onFailure { _errorBanner.value = it.localizedMessage ?: "Thumbnail generation failed." }
            _isLoadingVideoAi.value = false
        }
    }

    // --- Coding Studio ---
    fun setCodeLanguage(lang: String) { _codeLanguage.value = lang }
    fun setCodePrompt(p: String) { _codePrompt.value = p }
    fun setCodeEditorText(code: String) { _codeEditorText.value = code }
    fun updateSandboxOutput(output: String) { _sandboxOutput.value = output }

    fun loadCodeTemplate(templateKey: String) {
        when (templateKey) {
            "JS_ALGO" -> {
                _codeLanguage.value = "JavaScript"
                _codeEditorText.value = "function fibonacci(n) {\n  const seq = [0, 1];\n  for (let i = 2; i < n; i++) seq.push(seq[i-1] + seq[i-2]);\n  return seq.slice(0, n);\n}\nconsole.log('Fibonacci(10):', JSON.stringify(fibonacci(10)));"
            }
            "KOTLIN_VM" -> {
                _codeLanguage.value = "Kotlin"
                _codeEditorText.value = "data class TaskUiState(val items: List<String> = emptyList(), val isLoading: Boolean = false)\n\nfun formatSummary(state: TaskUiState): String {\n    return \"Loaded \${state.items.size} items\"\n}"
            }
            "PYTHON_DATA" -> {
                _codeLanguage.value = "Python"
                _codeEditorText.value = "def moving_average(values, window=3):\n    return [round(sum(values[i:i+window]) / window, 2) for i in range(len(values) - window + 1)]\n\nprint(moving_average([10, 14, 18, 22, 26]))"
            }
            "SQL_QUERY" -> {
                _codeLanguage.value = "SQL"
                _codeEditorText.value = "SELECT user_id, COUNT(*) AS total_tasks,\n       SUM(CASE WHEN completed = 1 THEN 1 ELSE 0 END) AS done_tasks\nFROM todos\nGROUP BY user_id\nORDER BY done_tasks DESC;"
            }
        }
    }

    fun runCodingStudioAction(mode: String) {
        val inputPrompt = _codePrompt.value.trim()
        val currentCode = _codeEditorText.value.trim()
        if (mode == "GENERATE" && inputPrompt.isBlank()) {
            _errorBanner.value = "Describe the code you want to generate."
            return
        }
        if (mode != "GENERATE" && currentCode.isBlank()) {
            _errorBanner.value = "Paste or write code in the editor first."
            return
        }
        if (!checkAiAllowed(_systemConfig.value.codingStudioEnabled, "AI Coding Studio")) return
        viewModelScope.launch {
            _isLoadingCodeAi.value = true
            _errorBanner.value = null
            val gCfg = settingsRepo.getGeminiSnapshot()
            val prompt = when (mode) {
                "GENERATE" -> "Write clean, well-structured ${_codeLanguage.value} code for: $inputPrompt. Include concise comments."
                "EXPLAIN" -> "Explain what this ${_codeLanguage.value} code does step-by-step, including time complexity and edge cases:\n\n```${_codeLanguage.value.lowercase()}\n$currentCode\n```"
                else -> "Debug and fix issues in this ${_codeLanguage.value} code. Explain every bug found and provide the corrected version:\n\n```${_codeLanguage.value.lowercase()}\n$currentCode\n```"
            }
            val res = geminiClient.generatePlainAnalysis(
                apiKey = gCfg.apiKey,
                modelId = _systemConfig.value.defaultAiModel,
                systemInstruction = "You are Nehastyle Principal Software Architect. Provide accurate, secure, production-quality code.",
                prompt = prompt
            )
            res.onSuccess { out ->
                _codeAiNotes.value = out
                if (mode == "GENERATE") {
                    val codeMatch = Regex("```[a-zA-Z0-9_+-]*\\n([\\s\\S]*?)```").find(out)
                    if (codeMatch != null) {
                        _codeEditorText.value = codeMatch.groupValues[1].trim()
                    }
                }
                firestoreRepo.saveStudioHistory(StudioType.CODE, "$mode (${_codeLanguage.value}): ${inputPrompt.ifBlank { currentCode.take(120) }}", out.take(1500), _systemConfig.value.defaultAiModel)
            }.onFailure { _errorBanner.value = it.localizedMessage ?: "Coding Studio failed." }
            _isLoadingCodeAi.value = false
        }
    }

    // --- Text & Keyboard Helper ---
    fun setTextHelperInput(v: String) { _textHelperInput.value = v }
    fun setTextHelperTone(t: String) { _textHelperTone.value = t }
    fun setTextHelperTargetLanguage(l: String) { _textHelperTargetLanguage.value = l }

    fun runTextHelperAction(mode: String) {
        val raw = _textHelperInput.value.trim()
        if (raw.isBlank()) {
            _errorBanner.value = "Enter or dictate text in the helper box first."
            return
        }
        if (!checkAiAllowed(true, "Smart Text Helper")) return
        viewModelScope.launch {
            _isLoadingTextHelper.value = true
            _errorBanner.value = null
            val gCfg = settingsRepo.getGeminiSnapshot()
            val prompt = when (mode) {
                "GRAMMAR" -> "Fix spelling, grammar, and punctuation cleanly while preserving the original language and meaning:\n\n$raw"
                "REWRITE" -> "Rewrite this text in a ${_textHelperTone.value} tone cleanly:\n\n$raw"
                "TRANSLATE" -> "Translate naturally and accurately into ${_textHelperTargetLanguage.value} using a ${_textHelperTone.value} tone:\n\n$raw"
                "REPLIES" -> "Generate 3 ready-to-send smart replies (Short, Warm, and Detailed) matching the message's language:\n\n$raw"
                else -> "Draft a complete, clear email/message in ${_textHelperTargetLanguage.value} with a ${_textHelperTone.value} tone based on these notes:\n\n$raw"
            }
            val res = geminiClient.generatePlainAnalysis(
                apiKey = gCfg.apiKey,
                modelId = _systemConfig.value.defaultAiModel,
                systemInstruction = "You are Nehastyle Writing & Multilingual Keyboard Assistant supporting Bengali, English, Hindi, Malay, Arabic, and all languages.",
                prompt = prompt
            )
            res.onSuccess { _textHelperOutput.value = it }
                .onFailure { _errorBanner.value = it.localizedMessage ?: "Text helper failed." }
            _isLoadingTextHelper.value = false
        }
    }

    // --- Cloud Todos, Workflows, Backups & Admin ---
    fun addTodo(title: String, priority: TodoPriority, dueLabel: String?) {
        viewModelScope.launch {
            firestoreRepo.addTodo(title, null, priority, dueLabel)
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun toggleTodo(item: CloudTodoTask) {
        viewModelScope.launch {
            firestoreRepo.toggleTodoCompleted(item.id, !item.completed)
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun deleteTodo(id: String) {
        viewModelScope.launch {
            firestoreRepo.deleteTodo(id)
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun generateDailyTaskSummary() {
        val list = _todos.value
        if (list.isEmpty()) {
            _dailySummaryText.value = "No tasks added yet. Add tasks to generate your AI priority plan."
            return
        }
        viewModelScope.launch {
            val gCfg = settingsRepo.getGeminiSnapshot()
            val taskText = list.joinToString("\n") {
                "- [${if (it.completed) "DONE" else it.priority}] ${it.title}${it.dueLabel?.let { d -> " ($d)" } ?: ""}"
            }
            val res = geminiClient.generatePlainAnalysis(
                apiKey = gCfg.apiKey,
                modelId = _systemConfig.value.defaultAiModel,
                systemInstruction = "Create a motivating, crisp daily action summary prioritizing high-urgency open tasks.",
                prompt = "Summarize my tasks:\n$taskText"
            )
            _dailySummaryText.value = res.getOrElse { "Summary error: ${it.localizedMessage}" }
        }
    }

    fun saveWorkflow(name: String, triggerPhrase: String, triggerType: String, steps: String, requireConfirm: Boolean) {
        viewModelScope.launch {
            firestoreRepo.saveWorkflow(name, triggerPhrase, triggerType, steps, requireConfirm)
                .onSuccess { _statusBanner.value = "Automation workflow '$name' saved." }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun toggleWorkflowEnabled(wf: CloudWorkflow) {
        viewModelScope.launch {
            firestoreRepo.updateWorkflowEnabled(wf.id, !wf.enabled)
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun executeWorkflowNow(wf: CloudWorkflow) {
        viewModelScope.launch {
            val res = VoiceCommandRouter.runMacroSteps(
                context = application,
                macroName = wf.name,
                stepsText = wf.actionSteps,
                onStepStatus = { _statusBanner.value = it }
            )
            firestoreRepo.incrementWorkflowRun(wf.id)
            firestoreRepo.logAuditEvent("AUTOMATION", "INFO", "Executed workflow: ${wf.name}")
            res.onSuccess { _statusBanner.value = it }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun deleteWorkflow(id: String) {
        viewModelScope.launch {
            firestoreRepo.deleteWorkflow(id)
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun syncMemoryToCloud(category: String, content: String, source: String = "Manual") {
        viewModelScope.launch {
            firestoreRepo.syncMemoryToCloud(category, content, source)
                .onSuccess { _statusBanner.value = "Memory synced to cloud." }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun syncLocalMemoriesToCloud() {
        viewModelScope.launch {
            val local = localRepo.getRecentMemories(50)
            val existing = _cloudMemories.value.map { it.content.trim().lowercase() }.toSet()
            var pushed = 0
            local.forEach { mem ->
                if (mem.content.trim().lowercase() !in existing) {
                    firestoreRepo.syncMemoryToCloud(mem.category, mem.content, mem.source)
                    pushed++
                }
            }
            _statusBanner.value = if (pushed > 0) "Synced $pushed memories to cloud." else "All local memories are already synced."
        }
    }

    fun createCloudBackup(label: String = "Manual Snapshot") {
        viewModelScope.launch {
            val memCount = localRepo.getRecentMemories(200).size.toLong() + _cloudMemories.value.size
            val todoCount = _todos.value.size.toLong()
            val wfCount = _workflows.value.size.toLong()
            firestoreRepo.createCloudBackupSnapshot(
                label = label,
                memoriesCount = memCount,
                todosCount = todoCount,
                workflowsCount = wfCount,
                summary = "Profile ${_userProfile.value?.email.orEmpty()}, theme ${settingsRepo.getPreferencesSnapshot().themeMode.name}"
            ).onSuccess { _statusBanner.value = "Cloud backup snapshot created!" }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun syncThemeToCloud(mode: AppThemeMode, langLabel: String) {
        viewModelScope.launch {
            firestoreRepo.updateUserThemeAndLanguage(mode, langLabel)
        }
    }

    fun updateSystemConfig(updated: PlatformSystemConfig) {
        viewModelScope.launch {
            firestoreRepo.updateSystemConfigAsAdmin(updated)
                .onSuccess { _statusBanner.value = "System configuration updated." }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    fun updateUserRoleOrStatus(target: CloudUserProfile, role: UserRole, status: AccountStatus) {
        viewModelScope.launch {
            firestoreRepo.updateUserRoleOrStatusAsAdmin(target, role, status)
                .onSuccess { _statusBanner.value = "Updated ${target.email} -> ${role.name} (${status.name})" }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }

    suspend fun buildFullDataExportJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("email", currentUser.email)
        root.put("uid", currentUserId)
        root.put("role", _userProfile.value?.role ?: "USER")
        root.put("todos", JSONArray(_todos.value.map { JSONObject().put("title", it.title).put("completed", it.completed).put("priority", it.priority) }))
        root.put("workflows", JSONArray(_workflows.value.map { JSONObject().put("name", it.name).put("trigger", it.triggerPhrase).put("enabled", it.enabled) }))
        root.put("localMemoriesCount", localRepo.getRecentMemories(500).size)
        root.toString(2)
    }

    private suspend fun decodeBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = application.contentResolver
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val longest = max(info.size.width, info.size.height)
                    if (longest > 1024 && info.size.width > 0 && info.size.height > 0) {
                        val s = 1024f / longest
                        decoder.setTargetSize(max(1, (info.size.width * s).roundToInt()), max(1, (info.size.height * s).roundToInt()))
                    }
                }
            } else {
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }
        }.getOrNull()
    }

    class Factory(
        private val application: Application,
        private val user: FirebaseUser
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PlatformViewModel(application, user.uid, user) as T
        }
    }
}
