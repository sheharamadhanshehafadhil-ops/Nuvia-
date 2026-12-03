package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.OpeningPreferences
import com.example.data.local.entity.ConversationEntity
import com.example.data.local.entity.ImageCreationEntity
import com.example.data.local.entity.MemoryEntity
import com.example.data.local.entity.MessageEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.VideoCreationEntity
import com.example.data.model.MovieGenreInfo
import com.example.data.model.MovieGenres
import com.example.data.model.MovieScene
import com.example.data.model.MovieStoryScript
import com.example.data.remote.FirestoreGenerationJobDoc
import com.example.data.remote.FirestoreGenerationRepository
import com.example.data.remote.GoogleAuthHelper
import com.example.data.remote.MovieStoryGenerator
import com.example.data.remote.SubscriptionManagementService
import com.example.data.remote.VideoBackendConfig
import com.example.data.remote.engine.AiProviderRegistry
import com.example.data.remote.engine.ApiUsageMonitor
import com.example.data.remote.engine.ApiUsageSnapshot
import com.example.data.remote.engine.ImageAspectRatio
import com.example.data.remote.engine.ImageEditOperation
import com.example.data.remote.engine.ImageResolution
import com.example.data.remote.engine.ResponseSpeedMode
import com.example.data.remote.engine.RuntimeProviderConfig
import com.example.data.repository.AdminDashboardMetrics
import com.example.data.repository.AdminRepository
import com.example.data.repository.ApiBillingAndRevenueManager
import com.example.data.repository.AppFeature
import com.example.data.repository.AppOwnerSecurity
import com.example.data.repository.AuthRepository
import com.example.data.repository.ChatRepository
import com.example.data.repository.FeatureAccessResult
import com.example.data.repository.FeatureGatingManager
import com.example.data.repository.MemoryRepository
import com.example.data.repository.SubscriptionPlan
import com.example.data.repository.SubscriptionRepository
import com.example.data.repository.VideoRepository
import com.example.util.AudioRecorderManager
import com.example.util.AudioRecordingState
import com.example.util.AudioFxItem
import com.example.util.MediaDownloadManager
import com.example.util.MovieAudioFxManager
import com.example.util.VoiceFilterItem
import com.example.util.MultilingualManager
import com.example.util.SupportedLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

enum class AppNavTab(val title: String) {
    HOME("Home"),
    CHAT("Chat"),
    HISTORY("History"),
    SAVED_PROJECTS("Saved Projects"),
    PROFILE("Profile"),
    EXPLORE("Explore Tools"),
    AI_STUDIO("AI Studio"),
    VIDEO_STUDIO("Video Studio"),
    SETTINGS("Settings")
}

data class AttachmentState(
    val type: String? = null, // "image", "document", "audio"
    val uriString: String? = null,
    val name: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    init {
        AiProviderRegistry.initialize(application)
    }

    private val db = AppDatabase.getInstance(application)
    val firestoreGenRepo = FirestoreGenerationRepository(application)
    val memoryRepo = MemoryRepository(db.memoryDao())
    val authRepo = AuthRepository(db.userDao(), application)
    val chatRepo = ChatRepository(db.conversationDao(), db.messageDao(), db.userDao(), memoryRepo, db.imageCreationDao())
    val subscriptionRepo = SubscriptionRepository(
        db.userDao(),
        SubscriptionManagementService(db.userDao(), context = application)
    )
    val videoRepo = VideoRepository(db.videoCreationDao(), db.userDao(), subscriptionRepo)
    val billingManager = ApiBillingAndRevenueManager(db.userDao())
    val adminRepo = AdminRepository(
        userDao = db.userDao(),
        conversationDao = db.conversationDao(),
        messageDao = db.messageDao(),
        videoCreationDao = db.videoCreationDao(),
        subscriptionRepo = subscriptionRepo,
        billingManager = billingManager,
        usageStatDao = db.usageStatDao()
    )
    val featureGating = FeatureGatingManager(db.userDao(), subscriptionRepo)
    val audioRecorder = AudioRecorderManager(application)
    val movieAudioFxManager = MovieAudioFxManager(application)
    val openingPrefs = OpeningPreferences(application)

    // Audio Recording / STT State
    val audioRecordingState: StateFlow<AudioRecordingState> = audioRecorder.recordingState
    val audioAmplitude: StateFlow<Float> = audioRecorder.amplitudeFlow
    val audioRecordingDurationMs: StateFlow<Long> = audioRecorder.recordingDurationMs

    // Opening Experience: Only show if user has not logged in with an email yet
    private val _showOpeningExperience = MutableStateFlow(!authRepo.isUserLoggedIn())
    val showOpeningExperience = _showOpeningExperience.asStateFlow()

    private val _isFirstTimeUser = MutableStateFlow(!openingPrefs.hasSeenWelcome.value)
    val isFirstTimeUser = _isFirstTimeUser.asStateFlow()

    val soundEnabled = openingPrefs.soundEnabled

    // Active Navigation
    private val _currentTab = MutableStateFlow(AppNavTab.HOME)
    val currentTab = _currentTab.asStateFlow()

    private val _exploreToolsQuery = MutableStateFlow("")
    val exploreToolsQuery = _exploreToolsQuery.asStateFlow()

    fun setExploreToolsQuery(query: String) {
        _exploreToolsQuery.value = query
    }

    // Sub-screens & modals
    private val _showAdminScreen = MutableStateFlow(false)
    val showAdminScreen = _showAdminScreen.asStateFlow()

    private val _showUpgradeScreen = MutableStateFlow(false)
    val showUpgradeScreen = _showUpgradeScreen.asStateFlow()

    private val _showMemoryScreen = MutableStateFlow(false)
    val showMemoryScreen = _showMemoryScreen.asStateFlow()

    private val _showApiGuideDialog = MutableStateFlow(false)
    val showApiGuideDialog = _showApiGuideDialog.asStateFlow()

    private val _showLanguageDialog = MutableStateFlow(false)
    val showLanguageDialog = _showLanguageDialog.asStateFlow()

    private val _showPromptLibraryDialog = MutableStateFlow(false)
    val showPromptLibraryDialog = _showPromptLibraryDialog.asStateFlow()

    private val _showQuickToolsDialog = MutableStateFlow(false)
    val showQuickToolsDialog = _showQuickToolsDialog.asStateFlow()

    private val _quickToolsInitialType = MutableStateFlow(com.example.ui.components.QuickToolType.AD_POSTER_CREATOR)
    val quickToolsInitialType = _quickToolsInitialType.asStateFlow()

    private val _showLiveVoiceDialog = MutableStateFlow(false)
    val showLiveVoiceDialog = _showLiveVoiceDialog.asStateFlow()

    private val _liveVoiceTranscript = MutableStateFlow("")
    val liveVoiceTranscript = _liveVoiceTranscript.asStateFlow()

    private val _lastAiSpokenReply = MutableStateFlow<String?>(null)
    val lastAiSpokenReply = _lastAiSpokenReply.asStateFlow()

    private val _isSpeakingTts = MutableStateFlow(false)
    val isSpeakingTts = _isSpeakingTts.asStateFlow()

    private val _voiceRmsLevel = MutableStateFlow(0f)
    val voiceRmsLevel = _voiceRmsLevel.asStateFlow()

    private val _exportSessionState = MutableStateFlow<ExportSessionData?>(null)
    val exportSessionState = _exportSessionState.asStateFlow()

    private val _showEmailAuthDialog = MutableStateFlow(false)
    val showEmailAuthDialog = _showEmailAuthDialog.asStateFlow()

    // User State
    val currentUser: StateFlow<UserEntity?> = authRepo.currentUserId
        .flatMapLatest { userId -> authRepo.getCurrentUserFlow(userId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Conversations & Messages
    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId = _activeConversationId.asStateFlow()

    val conversationList: StateFlow<List<ConversationEntity>> = authRepo.currentUserId
        .flatMapLatest { userId -> chatRepo.getConversations(userId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeMessages: StateFlow<List<MessageEntity>> = combine(
        _activeConversationId.flatMapLatest { convId ->
            if (convId != null) chatRepo.getMessages(convId) else MutableStateFlow(emptyList())
        },
        chatRepo.liveStreamingMessage
    ) { dbMessages, streamingDelta ->
        if (streamingDelta == null) {
            dbMessages
        } else {
            dbMessages.map { msg ->
                if (msg.id == streamingDelta.messageId && msg.conversationId == streamingDelta.conversationId) {
                    msg.copy(
                        content = streamingDelta.partialContent,
                        language = streamingDelta.languageCode
                    )
                } else {
                    msg
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Chat Composer
    private val _messageInput = MutableStateFlow("")
    val messageInput = _messageInput.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating = _isGenerating.asStateFlow()

    private val _attachment = MutableStateFlow(AttachmentState())
    val attachment = _attachment.asStateFlow()

    private val _historySearchQuery = MutableStateFlow("")
    val historySearchQuery = _historySearchQuery.asStateFlow()

    // Video Studio
    val userVideos: StateFlow<List<VideoCreationEntity>> = authRepo.currentUserId
        .flatMapLatest { userId -> videoRepo.getVideos(userId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _videoPrompt = MutableStateFlow("")
    val videoPrompt = _videoPrompt.asStateFlow()

    private val _videoDuration = MutableStateFlow("5s")
    val videoDuration = _videoDuration.asStateFlow()

    private val _videoAspectRatio = MutableStateFlow("9:16")
    val videoAspectRatio = _videoAspectRatio.asStateFlow()

    private val _videoStyle = MutableStateFlow("Cinematic")
    val videoStyle = _videoStyle.asStateFlow()

    private val _videoQuality = MutableStateFlow("1080p")
    val videoQuality = _videoQuality.asStateFlow()

    private val _videoCameraMovement = MutableStateFlow("Pan Right")
    val videoCameraMovement = _videoCameraMovement.asStateFlow()

    private val _videoSourceImage = MutableStateFlow<String?>(null)
    val videoSourceImage = _videoSourceImage.asStateFlow()

    // AI Any Person / Character Studio Custom Controls
    private val _characterRoleInput = MutableStateFlow("")
    val characterRoleInput = _characterRoleInput.asStateFlow()

    private val _characterDialogueInput = MutableStateFlow("")
    val characterDialogueInput = _characterDialogueInput.asStateFlow()

    private val _characterActionSelection = MutableStateFlow("Kuzungumza na Kutabasamu")
    val characterActionSelection = _characterActionSelection.asStateFlow()

    private val _characterLocationSelection = MutableStateFlow("Mtaa wa Dar es Salaam")
    val characterLocationSelection = _characterLocationSelection.asStateFlow()

    private val _characterCostumeSelection = MutableStateFlow("Mavazi ya Kawaida")
    val characterCostumeSelection = _characterCostumeSelection.asStateFlow()

    private val _characterEmotionSelection = MutableStateFlow("Tabasamu la Furaha")
    val characterEmotionSelection = _characterEmotionSelection.asStateFlow()

    private val _movieLeadActorImage = MutableStateFlow<String?>(null)
    val movieLeadActorImage = _movieLeadActorImage.asStateFlow()

    private val _isVideoGenerating = MutableStateFlow(false)
    val isVideoGenerating = _isVideoGenerating.asStateFlow()

    private val _videoGenStatus = MutableStateFlow("PREPARING")
    val videoGenStatus = _videoGenStatus.asStateFlow()

    private val _videoGenProgress = MutableStateFlow(0)
    val videoGenProgress = _videoGenProgress.asStateFlow()

    private val _selectedVideo = MutableStateFlow<VideoCreationEntity?>(null)
    val selectedVideo = _selectedVideo.asStateFlow()

    // AI Movie Studio & Multilingual Storytelling
    private val _movieStoryScript = MutableStateFlow<MovieStoryScript?>(null)
    val movieStoryScript = _movieStoryScript.asStateFlow()

    private val _isGeneratingMovie = MutableStateFlow(false)
    val isGeneratingMovie = _isGeneratingMovie.asStateFlow()

    private val _selectedMovieGenre = MutableStateFlow(MovieGenres.ALL.first())
    val selectedMovieGenre = _selectedMovieGenre.asStateFlow()

    private val _selectedMovieLanguage = MutableStateFlow(
        MultilingualManager.LANGUAGES.firstOrNull { it.code == "sw" } ?: MultilingualManager.LANGUAGES[1]
    )
    val selectedMovieLanguage = _selectedMovieLanguage.asStateFlow()

    private val _moviePlotInput = MutableStateFlow("")
    val moviePlotInput = _moviePlotInput.asStateFlow()

    private val _movieSceneCount = MutableStateFlow(4)
    val movieSceneCount = _movieSceneCount.asStateFlow()

    private val _renderingSceneIndex = MutableStateFlow<Int?>(null)
    val renderingSceneIndex = _renderingSceneIndex.asStateFlow()

    // Movie Sound FX & Custom Voiceover State
    val currentlyPlayingFxId: StateFlow<String?> = movieAudioFxManager.currentlyPlayingFxId
    val isPlayingUserVoice: StateFlow<Boolean> = movieAudioFxManager.isPlayingUserVoice

    private val _isRecordingMovieVoice = MutableStateFlow(false)
    val isRecordingMovieVoice = _isRecordingMovieVoice.asStateFlow()

    private val _movieVoicePath = MutableStateFlow<String?>(null)
    val movieVoicePath = _movieVoicePath.asStateFlow()

    private val _selectedVoiceFilter = MutableStateFlow(MovieAudioFxManager.ALL_VOICE_FILTERS.first())
    val selectedVoiceFilter = _selectedVoiceFilter.asStateFlow()

    private val _selectedGlobalSfxId = MutableStateFlow<String?>("boom_impact")
    val selectedGlobalSfxId = _selectedGlobalSfxId.asStateFlow()

    private val _isDictatingMovieIdea = MutableStateFlow(false)
    val isDictatingMovieIdea = _isDictatingMovieIdea.asStateFlow()
    private var movieSpeechRecognizer: SpeechRecognizer? = null

    // Memories
    val memories: StateFlow<List<MemoryEntity>> = authRepo.currentUserId
        .flatMapLatest { userId -> memoryRepo.getMemories(userId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memoryEnabled = memoryRepo.memoryEnabled

    // Admin & Live Gemini Quota/Cost Telemetry
    val adminMetrics: StateFlow<AdminDashboardMetrics?> = adminRepo.metricsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val apiUsageSnapshot: StateFlow<ApiUsageSnapshot> = ApiUsageMonitor.snapshot

    // Language, Adaptive Speed, Custom Instructions & Voice Settings
    private val _selectedLanguage = MutableStateFlow(MultilingualManager.AUTO_DETECT)
    val selectedLanguage = _selectedLanguage.asStateFlow()

    private val _responseSpeedMode = MutableStateFlow(
        ResponseSpeedMode.fromId(getChatPrefs().getString("response_speed_mode", ResponseSpeedMode.ADAPTIVE.id))
    )
    val responseSpeedMode: StateFlow<ResponseSpeedMode> = _responseSpeedMode.asStateFlow()

    private val _customInstructions = MutableStateFlow(
        getChatPrefs().getString("custom_instructions", "") ?: ""
    )
    val customInstructions: StateFlow<String> = _customInstructions.asStateFlow()

    private val _showCustomInstructionsDialog = MutableStateFlow(false)
    val showCustomInstructionsDialog: StateFlow<Boolean> = _showCustomInstructionsDialog.asStateFlow()

    val activeThinkingLanguageCode: StateFlow<String> = combine(
        chatRepo.liveStreamingMessage,
        _selectedLanguage
    ) { delta, lang ->
        delta?.languageCode ?: if (lang.code != "auto") lang.code else Locale.getDefault().language.ifBlank { "en" }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "en")

    val activeIsDeepReasoning: StateFlow<Boolean> = chatRepo.liveStreamingMessage
        .map { it?.isDeepReasoning == true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _autoSpeakResponses = MutableStateFlow(false)
    val autoSpeakResponses = _autoSpeakResponses.asStateFlow()

    private val _voicePitch = MutableStateFlow(1.0f)
    val voicePitch = _voicePitch.asStateFlow()

    private val _voiceSpeed = MutableStateFlow(1.0f)
    val voiceSpeed = _voiceSpeed.asStateFlow()

    // Notification message / Toast
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage = _toastMessage.asStateFlow()

    // Text To Speech Engine
    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    // Speech Recognizer
    private var speechRecognizer: SpeechRecognizer? = null
    private val _isListeningVoice = MutableStateFlow(false)
    val isListeningVoice = _isListeningVoice.asStateFlow()

    // Hands-Free Voice Activation (Wake Phrase Detection)
    private var voiceActivationRecognizer: SpeechRecognizer? = null
    private val _isVoiceActivationEnabled = MutableStateFlow(false)
    val isVoiceActivationEnabled = _isVoiceActivationEnabled.asStateFlow()

    private val _isHandsFreeRecording = MutableStateFlow(false)
    val isHandsFreeRecording = _isHandsFreeRecording.asStateFlow()

    private val _voiceActivationStatus = MutableStateFlow("Voice activation ready. Say 'Hey Nuvia' or 'Start Recording'...")
    val voiceActivationStatus = _voiceActivationStatus.asStateFlow()

    // Google Veo Configuration State
    private val _veoApiEndpoint = MutableStateFlow(com.example.data.remote.VideoProviderRegistry.getVeoEngine().getEndpointUrl())
    val veoApiEndpoint = _veoApiEndpoint.asStateFlow()

    private val _veoModelName = MutableStateFlow(com.example.data.remote.VideoProviderRegistry.getVeoEngine().getModelName())
    val veoModelName = _veoModelName.asStateFlow()

    // AI Studio Delegate & State (Image Gen, Image Editing, Bg Remove/Replace)
    private val studioDelegate = ImageStudioDelegate(
        application = application,
        imageCreationDao = db.imageCreationDao(),
        firestoreGenRepo = firestoreGenRepo,
        scope = viewModelScope,
        toastEmitter = _toastMessage
    )
    val imageStudioState: StateFlow<ImageStudioUiState> = studioDelegate.uiState
    val runtimeProviderConfig: StateFlow<RuntimeProviderConfig> = AiProviderRegistry.config

    private val _studioInitialSubTab = MutableStateFlow(StudioSubTab.CREATE_IMAGE)
    val studioInitialSubTab: StateFlow<StudioSubTab> = _studioInitialSubTab.asStateFlow()

    val userImages: StateFlow<List<ImageCreationEntity>> = authRepo.currentUserId
        .flatMapLatest { userId -> db.imageCreationDao().getImagesForUser(userId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            authRepo.initializeDefaultUser()
            subscriptionRepo.checkAndExpireAllOverdue()
            val userId = authRepo.currentUserId.value
            subscriptionRepo.syncUserWithFirestore(userId)
            memoryRepo.initializeDefaultMemories(userId)
            videoRepo.initializeSampleCreations(userId)
            initFirstConversation(userId)
        }
        viewModelScope.launch {
            firestoreGenRepo.observeRuntimeProviderConfig().collect { remoteConfig ->
                if (remoteConfig != null) {
                    adminRepo.updateRuntimeProviders(remoteConfig)
                }
            }
        }
        initTts(application)
    }

    private fun initTts(context: Context) {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = MultilingualManager.getLocaleForLanguage(_selectedLanguage.value)
                isTtsReady = true
            }
        }
    }

    private fun getChatPrefs(): SharedPreferences {
        return getApplication<Application>().getSharedPreferences("nuvia_chat_prefs", Context.MODE_PRIVATE)
    }

    private suspend fun initFirstConversation(userId: String) {
        val prefs = getChatPrefs()
        val savedConvId = prefs.getString("last_active_conv_$userId", null)

        var targetConvId: String? = null
        if (!savedConvId.isNullOrBlank()) {
            val conv = chatRepo.getConversationById(savedConvId)
            if (conv != null && conv.userId == userId) {
                targetConvId = conv.id
            }
        }

        if (targetConvId == null) {
            val latest = chatRepo.getLatestConversation(userId)
            if (latest != null) {
                targetConvId = latest.id
            } else {
                val newConv = chatRepo.createNewConversation(userId, "Welcome to Nuvia AI")
                targetConvId = newConv.id
            }
        }

        _activeConversationId.value = targetConvId
        if (targetConvId != null) {
            prefs.edit().putString("last_active_conv_$userId", targetConvId).apply()
        }
    }

    fun setNavTab(tab: AppNavTab) {
        _currentTab.value = tab
        _showAdminScreen.value = false
        _showUpgradeScreen.value = false
        _showMemoryScreen.value = false
        if (tab == AppNavTab.VIDEO_STUDIO || tab == AppNavTab.PROFILE || tab == AppNavTab.AI_STUDIO) {
            viewModelScope.launch {
                subscriptionRepo.checkAndExpireAllOverdue()
                val userId = authRepo.currentUserId.value
                subscriptionRepo.syncUserWithFirestore(userId)
            }
        }
    }

    fun openAiStudio(subTab: StudioSubTab = StudioSubTab.CREATE_IMAGE) {
        _studioInitialSubTab.value = subTab
        setNavTab(AppNavTab.AI_STUDIO)
    }

    fun setStudioImagePrompt(prompt: String) = studioDelegate.setPrompt(prompt)
    fun setStudioImageStyle(style: String) = studioDelegate.setStyle(style)
    fun setStudioAspectRatio(ratio: ImageAspectRatio) = studioDelegate.setAspectRatio(ratio)
    fun setStudioResolution(res: ImageResolution) = studioDelegate.setResolution(res)
    fun setStudioReferenceImage(uri: String?) = studioDelegate.setReferenceImageUri(uri)
    fun setStudioEditSourceImage(uri: String?) = studioDelegate.setEditSourceImageUri(uri)
    fun setStudioEditOperation(op: ImageEditOperation) = studioDelegate.setEditOperation(op)
    fun setStudioEditInstruction(inst: String) = studioDelegate.setEditInstruction(inst)
    fun setStudioReplacementBgPrompt(prompt: String) = studioDelegate.setReplacementBackgroundPrompt(prompt)
    fun previewStudioImage(entity: ImageCreationEntity) = studioDelegate.previewSavedImage(entity)

    fun generateStudioImage() = studioDelegate.generateImage(authRepo.currentUserId.value)
    fun editStudioImage() = studioDelegate.editImage(authRepo.currentUserId.value)
    fun retryLastImageAction() = studioDelegate.retryLastAction(authRepo.currentUserId.value)
    fun downloadStudioImage(context: Context, sourceUri: String, prompt: String) =
        studioDelegate.saveToDeviceGallery(context, sourceUri, prompt)
    fun shareStudioImage(context: Context, sourceUri: String, caption: String) =
        studioDelegate.shareImage(context, sourceUri, caption)
    fun deleteStudioImage(imageId: String) = studioDelegate.deleteImage(imageId)

    fun selectStudioImageForEdit(entity: ImageCreationEntity) {
        studioDelegate.setEditSourceImageUri(entity.localImagePath ?: entity.sourceImageUri)
        _studioInitialSubTab.value = StudioSubTab.EDIT_IMAGE
    }

    fun sendStudioImageToVideoStudio(entity: ImageCreationEntity) {
        val src = entity.localImagePath ?: entity.sourceImageUri
        _videoSourceImage.value = src
        _videoPrompt.value = entity.prompt
        setNavTab(AppNavTab.VIDEO_STUDIO)
    }

    fun openAdminScreen() {
        val user = currentUser.value
        if (AppOwnerSecurity.isAuthorizedOwner(user?.email) || user?.isAdmin == true) {
            _showAdminScreen.value = true
        } else {
            _toastMessage.value = "Ufikiaji umefungwa. Sehemu hii ni ya mmiliki pekee."
        }
    }

    fun closeAdminScreen() {
        _showAdminScreen.value = false
    }

    fun openUpgradeScreen() {
        viewModelScope.launch {
            subscriptionRepo.checkAndExpireAllOverdue()
            val userId = authRepo.currentUserId.value
            subscriptionRepo.syncUserWithFirestore(userId)
        }
        _showUpgradeScreen.value = true
    }

    fun closeUpgradeScreen() {
        _showUpgradeScreen.value = false
    }

    fun openMemoryScreen() {
        _showMemoryScreen.value = true
    }

    fun closeMemoryScreen() {
        _showMemoryScreen.value = false
    }

    fun openPromptLibrary() {
        _showPromptLibraryDialog.value = true
    }

    fun closePromptLibrary() {
        _showPromptLibraryDialog.value = false
    }

    fun openQuickTools(type: com.example.ui.components.QuickToolType = com.example.ui.components.QuickToolType.AD_POSTER_CREATOR) {
        showQuickTools(type)
    }

    fun showQuickTools(type: com.example.ui.components.QuickToolType = com.example.ui.components.QuickToolType.AD_POSTER_CREATOR) {
        _quickToolsInitialType.value = type
        _showQuickToolsDialog.value = true
        _currentTab.value = AppNavTab.CHAT
    }

    fun closeQuickTools() {
        _showQuickToolsDialog.value = false
    }

    fun hideQuickTools() {
        _showQuickToolsDialog.value = false
    }

    fun toggleQuickTools() {
        _showQuickToolsDialog.value = !_showQuickToolsDialog.value
    }

    fun openLiveVoice() {
        _showLiveVoiceDialog.value = true
    }

    fun closeLiveVoice() {
        stopVoiceInput()
        stopSpeaking()
        _showLiveVoiceDialog.value = false
    }

    fun saveMessageAsMemory(content: String, category: String = "AI Insight") {
        viewModelScope.launch {
            val userId = authRepo.currentUserId.value
            val summary = if (content.length > 70) content.take(67) + "..." else content
            memoryRepo.addMemory(userId, "Kumbukumbu: $summary", content, category)
            _toastMessage.value = "Ujumbe umehifadhiwa kwenye Kumbukumbu za NUVIA (Saved to Memory)!"
        }
    }

    fun openExportActiveSession() {
        val convId = _activeConversationId.value
        val conv = conversationList.value.firstOrNull { it.id == convId }
        val title = conv?.title ?: "NUVIA AI Chat Session"
        val msgs = activeMessages.value
        if (msgs.isEmpty()) {
            _toastMessage.value = "Hakuna ujumbe kwenye mazungumzo haya (No messages to export)."
            return
        }
        _exportSessionState.value = ExportSessionData(
            conversationId = convId ?: "active",
            title = title,
            messages = msgs,
            languageName = _selectedLanguage.value.name
        )
    }

    fun openExportSession(conversation: ConversationEntity) {
        viewModelScope.launch {
            val msgs = chatRepo.getMessagesForConversationOnce(conversation.id)
            if (msgs.isEmpty()) {
                _toastMessage.value = "Hakuna ujumbe kwenye mazungumzo ya \"${conversation.title}\"."
                return@launch
            }
            _exportSessionState.value = ExportSessionData(
                conversationId = conversation.id,
                title = conversation.title,
                messages = msgs,
                languageName = _selectedLanguage.value.name
            )
        }
    }

    fun closeExportDialog() {
        _exportSessionState.value = null
    }

    fun exportActiveChatAsText(): String {
        val messages = activeMessages.value
        if (messages.isEmpty()) return "Hakuna mazungumzo ya ku-export."
        val sb = StringBuilder()
        sb.append("# NUVIA AI - Mazungumzo Rasmi\n")
        sb.append("Lugha: ${_selectedLanguage.value.name}\n")
        sb.append("Tarehe: ${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}\n\n")
        messages.forEach { msg ->
            val sender = if (msg.sender == "user") "👤 Wewe" else "✨ NUVIA AI"
            sb.append("### $sender:\n")
            sb.append("${msg.content}\n\n")
        }
        return sb.toString()
    }

    fun setApiGuideDialogVisible(visible: Boolean) {
        _showApiGuideDialog.value = visible
    }

    fun openLanguagePicker() {
        _showLanguageDialog.value = true
    }

    fun closeLanguagePicker() {
        _showLanguageDialog.value = false
    }

    fun openCustomInstructionsDialog() {
        _showCustomInstructionsDialog.value = true
    }

    fun closeCustomInstructionsDialog() {
        _showCustomInstructionsDialog.value = false
    }

    fun setResponseSpeedMode(mode: ResponseSpeedMode) {
        _responseSpeedMode.value = mode
        getChatPrefs().edit().putString("response_speed_mode", mode.id).apply()
        _toastMessage.value = "Response mode set to: ${mode.label}"
    }

    fun saveCustomPreferences(instructions: String, speedMode: ResponseSpeedMode) {
        val clean = instructions.trim()
        _customInstructions.value = clean
        _responseSpeedMode.value = speedMode
        getChatPrefs().edit()
            .putString("custom_instructions", clean)
            .putString("response_speed_mode", speedMode.id)
            .apply()
        _toastMessage.value = "Custom instructions & speed mode saved."
    }

    fun selectLanguage(lang: SupportedLanguage) {
        _selectedLanguage.value = lang
        try {
            tts?.language = MultilingualManager.getLocaleForLanguage(lang)
        } catch (e: Exception) {
            // fallback
        }
        _toastMessage.value = "Language set to: ${lang.name}"
    }

    fun setMessageInput(text: String) {
        _messageInput.value = text
    }

    fun setAttachment(type: String?, uri: String?, name: String?) {
        _attachment.value = AttachmentState(type, uri, name)
    }

    fun clearAttachment() {
        _attachment.value = AttachmentState()
    }

    fun setHistorySearchQuery(query: String) {
        _historySearchQuery.value = query
    }

    fun selectConversation(conversationId: String) {
        _activeConversationId.value = conversationId
        val userId = authRepo.currentUserId.value
        getChatPrefs().edit().putString("last_active_conv_$userId", conversationId).apply()
        _currentTab.value = AppNavTab.CHAT
    }

    fun createNewChat(navigateToHome: Boolean = true) {
        viewModelScope.launch {
            val userId = authRepo.currentUserId.value
            val conv = chatRepo.createNewConversation(userId, "New Chat")
            _activeConversationId.value = conv.id
            getChatPrefs().edit().putString("last_active_conv_$userId", conv.id).apply()
            _messageInput.value = ""
            clearAttachment()
            _currentTab.value = if (navigateToHome) AppNavTab.HOME else AppNavTab.CHAT
            _showAdminScreen.value = false
            _showUpgradeScreen.value = false
            _showMemoryScreen.value = false
        }
    }

    fun renameConversation(id: String, newTitle: String) {
        viewModelScope.launch {
            chatRepo.renameConversation(id, newTitle)
            _toastMessage.value = "Conversation renamed."
        }
    }

    fun togglePinConversation(id: String) {
        viewModelScope.launch {
            chatRepo.togglePinConversation(id)
        }
    }

    fun deleteConversation(id: String) {
        viewModelScope.launch {
            chatRepo.deleteConversation(id)
            if (_activeConversationId.value == id) {
                val userId = authRepo.currentUserId.value
                val remaining = chatRepo.createNewConversation(userId, "New Chat")
                _activeConversationId.value = remaining.id
            }
            _toastMessage.value = "Conversation deleted."
        }
    }

    fun clearAllChatHistory() {
        viewModelScope.launch {
            val userId = authRepo.currentUserId.value
            chatRepo.clearAllHistory(userId)
            val newChat = chatRepo.createNewConversation(userId, "New Chat")
            _activeConversationId.value = newChat.id
            getChatPrefs().edit().putString("last_active_conv_$userId", newChat.id).apply()
            _toastMessage.value = "Chat history cleared."
        }
    }

    fun sendMessageFromHome(customPrompt: String? = null) {
        if (_isGenerating.value) return
        val promptToSend = (customPrompt ?: _messageInput.value).trim()
        val att = _attachment.value
        if (promptToSend.isBlank() && att.uriString == null) {
            _currentTab.value = AppNavTab.CHAT
            return
        }

        val userId = authRepo.currentUserId.value
        _messageInput.value = ""
        clearAttachment()
        _isGenerating.value = true
        _currentTab.value = AppNavTab.CHAT

        viewModelScope.launch {
            val currentConvId = _activeConversationId.value
            val existingMessages = if (currentConvId != null) {
                chatRepo.getMessagesForConversationOnce(currentConvId)
            } else {
                emptyList()
            }

            val targetConvId = if (currentConvId != null && existingMessages.isEmpty()) {
                currentConvId
            } else {
                val freshConv = chatRepo.createNewConversation(userId, "New Chat")
                _activeConversationId.value = freshConv.id
                getChatPrefs().edit().putString("last_active_conv_$userId", freshConv.id).apply()
                freshConv.id
            }

            val result = chatRepo.sendMessage(
                context = getApplication(),
                userId = userId,
                conversationId = targetConvId,
                content = if (promptToSend.isNotBlank()) promptToSend else "Please analyze this attachment.",
                preferredLanguageCode = _selectedLanguage.value.code,
                attachmentType = att.type,
                attachmentUri = att.uriString,
                attachmentName = att.name,
                speedMode = _responseSpeedMode.value,
                customInstructions = _customInstructions.value
            )

            _isGenerating.value = false

            result.onSuccess { msg ->
                if (_autoSpeakResponses.value) {
                    speakText(msg.content)
                }
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Failed to get response."
            }
        }
    }

    fun sendMessage(customPrompt: String? = null) {
        if (_isGenerating.value) return
        val promptToSend = (customPrompt ?: _messageInput.value).trim()
        if (promptToSend.isBlank() && _attachment.value.uriString == null) return

        val convId = _activeConversationId.value ?: return
        val userId = authRepo.currentUserId.value
        val att = _attachment.value

        _messageInput.value = ""
        clearAttachment()
        _isGenerating.value = true

        viewModelScope.launch {
            val result = chatRepo.sendMessage(
                context = getApplication(),
                userId = userId,
                conversationId = convId,
                content = if (promptToSend.isNotBlank()) promptToSend else "Please analyze this attachment.",
                preferredLanguageCode = _selectedLanguage.value.code,
                attachmentType = att.type,
                attachmentUri = att.uriString,
                attachmentName = att.name,
                speedMode = _responseSpeedMode.value,
                customInstructions = _customInstructions.value
            )

            _isGenerating.value = false

            result.onSuccess { msg ->
                if (_autoSpeakResponses.value) {
                    speakText(msg.content)
                }
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Failed to get response."
            }
        }
    }

    fun regenerateMessage(aiMessageId: String) {
        if (_isGenerating.value) return
        val convId = _activeConversationId.value ?: return
        val userId = authRepo.currentUserId.value
        _isGenerating.value = true

        viewModelScope.launch {
            val result = chatRepo.regenerateMessage(
                context = getApplication(),
                userId = userId,
                conversationId = convId,
                aiMessageId = aiMessageId,
                preferredLanguageCode = _selectedLanguage.value.code,
                speedMode = _responseSpeedMode.value,
                customInstructions = _customInstructions.value
            )

            _isGenerating.value = false

            result.onSuccess { msg ->
                if (_autoSpeakResponses.value) {
                    speakText(msg.content)
                }
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Failed to regenerate response."
            }
        }
    }

    fun speakText(text: String) {
        if (!isTtsReady || text.isBlank()) return
        val cleanText = text.replace(Regex("[*#`_~]"), "")
        _lastAiSpokenReply.value = cleanText
        _isSpeakingTts.value = true
        try {
            val targetLanguage = if (_selectedLanguage.value.code == "auto") {
                MultilingualManager.detectLanguageFromText(cleanText)
            } else {
                _selectedLanguage.value
            }
            val targetLocale = MultilingualManager.getLocaleForLanguage(targetLanguage)
            tts?.language = targetLocale
            tts?.setPitch(_voicePitch.value)
            tts?.setSpeechRate(_voiceSpeed.value)
            tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "nuvia_tts")
        } catch (e: Exception) {
            _isSpeakingTts.value = false
        }
    }

    fun stopSpeaking() {
        _isSpeakingTts.value = false
        tts?.stop()
    }

    fun startVoiceInput(context: Context) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _toastMessage.value = "Speech recognition is not supported on this device."
            return
        }

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListeningVoice.value = true
                    _liveVoiceTranscript.value = ""
                    _voiceRmsLevel.value = 0f
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {
                    _voiceRmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    _isListeningVoice.value = false
                    _voiceRmsLevel.value = 0f
                }
                override fun onError(error: Int) {
                    _isListeningVoice.value = false
                    _voiceRmsLevel.value = 0f
                    val errorMsg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Try speaking again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timed out."
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                        SpeechRecognizer.ERROR_NETWORK -> "Network connection required for speech."
                        else -> "Voice input cancelled."
                    }
                    _toastMessage.value = errorMsg
                }
                override fun onResults(results: Bundle?) {
                    _isListeningVoice.value = false
                    _voiceRmsLevel.value = 0f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        val spoken = matches[0]
                        _liveVoiceTranscript.value = spoken
                        _messageInput.value = if (_messageInput.value.isBlank()) spoken else "${_messageInput.value} $spoken"
                        if (_showLiveVoiceDialog.value) {
                            // If in live voice mode, auto-send the spoken query
                            sendMessage(spoken)
                        }
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        _liveVoiceTranscript.value = matches[0]
                    }
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val lang = _selectedLanguage.value
        val langTag = if (lang.code == "auto") Locale.getDefault().toLanguageTag().ifBlank { "en-US" } else lang.speechLocaleTag
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to NUVIA AI (${if (lang.code == "auto") "Auto" else lang.name})...")
        }
        try {
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _isListeningVoice.value = false
            _toastMessage.value = "Voice input error: ${e.message}"
        }
    }

    fun stopVoiceInput() {
        _isListeningVoice.value = false
        _voiceRmsLevel.value = 0f
        speechRecognizer?.stopListening()
    }

    // Hands-Free Voice Activation Engine
    fun toggleVoiceActivation(context: Context) {
        if (_isVoiceActivationEnabled.value) {
            stopVoiceActivation()
            _toastMessage.value = "Hands-free voice activation paused."
        } else {
            startVoiceActivation(context)
            _toastMessage.value = "Hands-free voice activation active! Say 'Hey Nuvia' or 'Start Recording'."
        }
    }

    fun startVoiceActivation(context: Context) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _toastMessage.value = "Speech recognition is not supported on this device."
            return
        }
        _isVoiceActivationEnabled.value = true
        _isHandsFreeRecording.value = false
        _voiceActivationStatus.value = "Listening for voice trigger: 'Hey Nuvia', 'Start Recording', or 'Sikiliza'..."
        listenForVoiceTrigger(context)
    }

    fun stopVoiceActivation() {
        _isVoiceActivationEnabled.value = false
        _isHandsFreeRecording.value = false
        _voiceActivationStatus.value = "Voice activation idle."
        try {
            voiceActivationRecognizer?.stopListening()
            voiceActivationRecognizer?.destroy()
        } catch (_: Exception) {}
        voiceActivationRecognizer = null
    }

    private fun listenForVoiceTrigger(context: Context) {
        if (!_isVoiceActivationEnabled.value) return

        try {
            voiceActivationRecognizer?.destroy()
        } catch (_: Exception) {}

        voiceActivationRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _voiceActivationStatus.value = if (_isHandsFreeRecording.value) {
                        "🎙️ Recording active... Say 'Send' or 'Stop' to finish."
                    } else {
                        "Listening for wake phrase: 'Hey Nuvia', 'Start Recording', or 'Sikiliza'..."
                    }
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {
                    if (_isHandsFreeRecording.value) {
                        _voiceRmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    }
                }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    if (_isVoiceActivationEnabled.value) {
                        viewModelScope.launch {
                            kotlinx.coroutines.delay(400)
                            if (_isVoiceActivationEnabled.value) {
                                listenForVoiceTrigger(context)
                            }
                        }
                    }
                }
                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        handleVoiceActivationSpeech(context, matches[0])
                    } else {
                        if (_isVoiceActivationEnabled.value) {
                            listenForVoiceTrigger(context)
                        }
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty() && _isHandsFreeRecording.value) {
                        _liveVoiceTranscript.value = matches[0]
                    }
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val lang = _selectedLanguage.value
        val langTag = if (lang.code == "auto") Locale.getDefault().toLanguageTag().ifBlank { "en-US" } else lang.speechLocaleTag
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }

        try {
            voiceActivationRecognizer?.startListening(intent)
        } catch (_: Exception) {
            if (_isVoiceActivationEnabled.value) {
                viewModelScope.launch {
                    kotlinx.coroutines.delay(1000)
                    if (_isVoiceActivationEnabled.value) listenForVoiceTrigger(context)
                }
            }
        }
    }

    private fun handleVoiceActivationSpeech(context: Context, rawSpoken: String) {
        val spoken = rawSpoken.trim()
        val lower = spoken.lowercase()

        val startTriggers = listOf(
            "hey nuvia", "nuvia", "start recording", "record", "listen", "start voice",
            "sikiliza", "anza kurekodi", "rekodi", "ongea", "anza", "fungua"
        )
        val stopTriggers = listOf(
            "stop recording", "stop", "acha kurekodi", "simama", "maliza", "done", "finish"
        )
        val sendTriggers = listOf(
            "send", "send message", "tuma", "tuma ujumbe", "peleka"
        )

        if (!_isHandsFreeRecording.value) {
            val matchesTrigger = startTriggers.any { lower.contains(it) }
            if (matchesTrigger) {
                _isHandsFreeRecording.value = true
                _voiceActivationStatus.value = "🎙️ Voice trigger detected! Recording started. Say 'Send' or 'Stop' to finish."
                _toastMessage.value = "Voice Activated: Recording started hands-free!"
                var promptContent = spoken
                for (trigger in startTriggers) {
                    val idx = promptContent.indexOf(trigger, ignoreCase = true)
                    if (idx != -1) {
                        promptContent = promptContent.substring(idx + trigger.length).trim()
                    }
                }
                if (promptContent.isNotBlank()) {
                    _messageInput.value = if (_messageInput.value.isBlank()) promptContent else "${_messageInput.value} $promptContent"
                }
            }
        } else {
            if (sendTriggers.any { lower.endsWith(it) || lower == it }) {
                _isHandsFreeRecording.value = false
                _voiceActivationStatus.value = "Message sent via voice command! Listening for next wake phrase..."
                var cleanText = spoken
                for (trigger in sendTriggers) {
                    cleanText = cleanText.replace(Regex("(?i)\\b$trigger\\b"), "").trim()
                }
                if (cleanText.isNotBlank()) {
                    _messageInput.value = if (_messageInput.value.isBlank()) cleanText else "${_messageInput.value} $cleanText"
                }
                sendMessage()
                _toastMessage.value = "Sent hands-free via voice command!"
            } else if (stopTriggers.any { lower.endsWith(it) || lower == it }) {
                _isHandsFreeRecording.value = false
                _voiceActivationStatus.value = "Recording stopped. Say 'Hey Nuvia' to start again or 'Send' to submit."
                var cleanText = spoken
                for (trigger in stopTriggers) {
                    cleanText = cleanText.replace(Regex("(?i)\\b$trigger\\b"), "").trim()
                }
                if (cleanText.isNotBlank()) {
                    _messageInput.value = if (_messageInput.value.isBlank()) cleanText else "${_messageInput.value} $cleanText"
                }
                _toastMessage.value = "Recording stopped hands-free."
            } else {
                _messageInput.value = if (_messageInput.value.isBlank()) spoken else "${_messageInput.value} $spoken"
                _voiceActivationStatus.value = "🎙️ Captured: \"$spoken\" (Say 'Send' to submit)"
            }
        }

        if (_isVoiceActivationEnabled.value) {
            viewModelScope.launch {
                kotlinx.coroutines.delay(350)
                if (_isVoiceActivationEnabled.value) {
                    listenForVoiceTrigger(context)
                }
            }
        }
    }

    // Google Veo Configuration Updates
    fun updateVeoEndpoint(url: String) {
        if (url.isNotBlank()) {
            com.example.data.remote.VideoProviderRegistry.getVeoEngine().setCustomEndpoint(url)
            _veoApiEndpoint.value = url.trim()
            _toastMessage.value = "Google Veo endpoint updated: $url"
        }
    }

    fun updateVeoApiKey(key: String) {
        com.example.data.remote.VideoProviderRegistry.getVeoEngine().setCustomApiKey(key)
        _toastMessage.value = "Google Veo API key updated."
    }

    fun updateVeoModelName(modelName: String) {
        if (modelName.isNotBlank()) {
            com.example.data.remote.VideoProviderRegistry.getVeoEngine().setModelName(modelName)
            _veoModelName.value = modelName.trim()
            _toastMessage.value = "Veo model updated: $modelName"
        }
    }

    fun startAudioRecording(): Result<File> {
        val result = audioRecorder.startRecording()
        result.onFailure {
            _toastMessage.value = it.message ?: "Failed to start audio recording."
        }
        return result
    }

    fun pauseAudioRecording() {
        audioRecorder.pauseRecording()
    }

    fun resumeAudioRecording() {
        audioRecorder.resumeRecording()
    }

    fun stopAudioRecording(): File? {
        val file = audioRecorder.stopRecording()
        if (file != null) {
            setAttachment(type = "audio", uri = file.toURI().toString(), name = file.name)
            _toastMessage.value = "Sauti imerekodiwa tayari kwa STT na uchambuzi."
        }
        return file
    }

    fun cancelAudioRecording() {
        audioRecorder.cancelRecording()
    }

    // Video Studio Controls
    fun setVideoPrompt(p: String) { _videoPrompt.value = p }
    fun setVideoDuration(d: String) { _videoDuration.value = d }
    fun setVideoAspectRatio(ar: String) { _videoAspectRatio.value = ar }
    fun setVideoStyle(s: String) { _videoStyle.value = s }
    fun setVideoQuality(q: String) { _videoQuality.value = q }
    fun setVideoCameraMovement(cm: String) { _videoCameraMovement.value = cm }
    fun setVideoSourceImage(uri: String?) { _videoSourceImage.value = uri }
    fun selectVideo(video: VideoCreationEntity?) { _selectedVideo.value = video }

    // Any Person & Character Video Setters
    fun setCharacterRoleInput(role: String) { _characterRoleInput.value = role }
    fun setCharacterDialogueInput(dialogue: String) { _characterDialogueInput.value = dialogue }
    fun setCharacterActionSelection(action: String) { _characterActionSelection.value = action }
    fun setCharacterLocationSelection(location: String) { _characterLocationSelection.value = location }
    fun setCharacterCostumeSelection(costume: String) { _characterCostumeSelection.value = costume }
    fun setCharacterEmotionSelection(emotion: String) { _characterEmotionSelection.value = emotion }
    fun setMovieLeadActorImage(uri: String?) { _movieLeadActorImage.value = uri }

    fun compileAndGenerateCharacterVideo() {
        val role = _characterRoleInput.value.trim()
        val dialogue = _characterDialogueInput.value.trim()
        val action = _characterActionSelection.value
        val location = _characterLocationSelection.value
        val costume = _characterCostumeSelection.value
        val emotion = _characterEmotionSelection.value
        val customFreeText = _videoPrompt.value.trim()

        val promptBuilder = StringBuilder()
        promptBuilder.append("Photorealistic 4K cinematic video of the person from the uploaded photo")
        if (role.isNotBlank()) promptBuilder.append(" starring as $role")
        promptBuilder.append(". Action: $action")
        if (dialogue.isNotBlank()) promptBuilder.append(", speaking dialogue: \"$dialogue\"")
        promptBuilder.append(", emotion: $emotion")
        promptBuilder.append(", location: $location")
        promptBuilder.append(", attire/costume: $costume")
        if (customFreeText.isNotBlank()) promptBuilder.append(". Custom directions: $customFreeText")
        promptBuilder.append(". 35mm cinema prime lens, natural micro-expressions, volumetric studio lighting, coherent identity preservation.")

        _videoPrompt.value = promptBuilder.toString()
        generateVideo()
    }

    fun generateVideo() {
        val prompt = _videoPrompt.value.trim()
        if (prompt.isBlank()) {
            _toastMessage.value = "Tafadhali andika maelezo ya video unayotaka kutengeneza."
            return
        }

        val userId = authRepo.currentUserId.value

        viewModelScope.launch {
            // Strict Expiry & Feature Gating Check
            val accessResult = featureGating.evaluateFeatureAccess(userId, AppFeature.AI_VIDEO_STUDIO_GENERATE)
            when (accessResult) {
                is FeatureAccessResult.Expired -> {
                    _toastMessage.value = accessResult.message
                    _showUpgradeScreen.value = true
                    return@launch
                }
                is FeatureAccessResult.RequiresUpgrade -> {
                    _toastMessage.value = accessResult.message
                    _showUpgradeScreen.value = true
                    return@launch
                }
                is FeatureAccessResult.DailyLimitReached -> {
                    _toastMessage.value = accessResult.message
                    return@launch
                }
                is FeatureAccessResult.Granted -> {
                    // Allowed - continue to generate
                }
            }

            _isVideoGenerating.value = true
            _videoGenProgress.value = 5
            _videoGenStatus.value = "PREPARING"

            val result = videoRepo.generateVideo(
                userId = userId,
                prompt = prompt,
                duration = _videoDuration.value,
                aspectRatio = _videoAspectRatio.value,
                style = _videoStyle.value,
                quality = _videoQuality.value,
                cameraMovement = _videoCameraMovement.value,
                sourceImageUri = _videoSourceImage.value,
                onProgressUpdate = { status, progress ->
                    _videoGenStatus.value = status
                    _videoGenProgress.value = progress
                }
            )

            _isVideoGenerating.value = false

            result.onSuccess { completed ->
                _selectedVideo.value = completed
                _toastMessage.value = "Video imetengenezwa kikamilifu!"
                firestoreGenRepo.saveGenerationJob(
                    FirestoreGenerationJobDoc(
                        id = completed.id,
                        userId = userId,
                        mediaType = "video",
                        operationType = if (completed.sourceImageUri != null) "img_to_video" else "text_to_video",
                        prompt = completed.prompt,
                        aspectRatio = completed.aspectRatio,
                        resolution = completed.quality,
                        providerId = completed.providerId,
                        modelName = completed.modelName,
                        status = completed.status,
                        videoUrl = completed.videoUrl
                    )
                )
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Utengenezaji wa video umeshindikana."
            }
        }
    }

    fun retryVideoJob(videoId: String) {
        if (_isVideoGenerating.value) return
        viewModelScope.launch {
            _isVideoGenerating.value = true
            _videoGenProgress.value = 10
            _videoGenStatus.value = "PREPARING"
            val result = videoRepo.retryVideoJob(
                videoId = videoId,
                onProgressUpdate = { status, progress ->
                    _videoGenStatus.value = status
                    _videoGenProgress.value = progress
                }
            )
            _isVideoGenerating.value = false
            result.onSuccess { completed ->
                _selectedVideo.value = completed
                _toastMessage.value = "Video rendered successfully!"
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Video retry failed."
            }
        }
    }

    fun downloadVideoToGallery(context: Context, video: VideoCreationEntity) {
        val source = video.localVideoPath?.takeIf { it.isNotBlank() } ?: video.videoUrl.orEmpty()
        if (source.isBlank()) {
            _toastMessage.value = "This video has no rendered file URL yet."
            return
        }
        viewModelScope.launch {
            _toastMessage.value = "Downloading video to Movies/NuviaAI..."
            val res = MediaDownloadManager.downloadVideoToGallery(context, source)
            res.onSuccess { uri ->
                videoRepo.updateLocalVideoPath(video.id, uri.toString())
                _toastMessage.value = "Video saved to Movies/NuviaAI!"
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to download video."
            }
        }
    }

    fun deleteVideo(id: String) {
        viewModelScope.launch {
            videoRepo.deleteVideo(id)
            firestoreGenRepo.deleteGenerationJob(id)
            if (_selectedVideo.value?.id == id) {
                _selectedVideo.value = null
            }
            _toastMessage.value = "Video deleted."
        }
    }

    // AI Movie Studio Controls & Global Multilingual Generation
    fun setMoviePlotInput(plot: String) {
        _moviePlotInput.value = plot
    }

    fun setSelectedMovieGenre(genre: MovieGenreInfo) {
        _selectedMovieGenre.value = genre
    }

    fun setSelectedMovieLanguage(language: SupportedLanguage) {
        _selectedMovieLanguage.value = language
    }

    fun setMovieSceneCount(count: Int) {
        _movieSceneCount.value = count
    }

    fun generateRandomMoviePlot() {
        val idea = MovieStoryGenerator.getRandomIdea(_selectedMovieGenre.value, _selectedMovieLanguage.value)
        _moviePlotInput.value = idea
        _toastMessage.value = "💡 Wazo la movie limewekwa! Unaweza kubonyeza Tengeneza Story."
    }

    fun generateMovieStory() {
        val plot = _moviePlotInput.value.trim()
        val genre = _selectedMovieGenre.value
        val lang = _selectedMovieLanguage.value
        val sceneCount = _movieSceneCount.value

        viewModelScope.launch {
            _isGeneratingMovie.value = true
            try {
                val script = MovieStoryGenerator.generateMovieScript(
                    plotIdea = plot,
                    genre = genre,
                    language = lang,
                    sceneCount = sceneCount
                )
                _movieStoryScript.value = script
                _toastMessage.value = "🎬 Story na Script ya Movie (${script.title}) imetengenezwa kwa lugha ya ${lang.name}!"
            } catch (e: Exception) {
                _toastMessage.value = "Hitilafu ya script: ${e.message}"
            } finally {
                _isGeneratingMovie.value = false
            }
        }
    }

    fun renderMovieScene(sceneIndex: Int) {
        val currentScript = _movieStoryScript.value ?: return
        if (sceneIndex !in currentScript.scenes.indices) return
        val scene = currentScript.scenes[sceneIndex]

        val userId = authRepo.currentUserId.value

        viewModelScope.launch {
            // Strict Expiry & Feature Gating Check
            val accessResult = featureGating.evaluateFeatureAccess(userId, AppFeature.AI_VIDEO_STUDIO_GENERATE)
            when (accessResult) {
                is FeatureAccessResult.Expired -> {
                    _toastMessage.value = accessResult.message
                    _showUpgradeScreen.value = true
                    return@launch
                }
                is FeatureAccessResult.RequiresUpgrade -> {
                    _toastMessage.value = accessResult.message
                    _showUpgradeScreen.value = true
                    return@launch
                }
                is FeatureAccessResult.DailyLimitReached -> {
                    _toastMessage.value = accessResult.message
                    return@launch
                }
                is FeatureAccessResult.Granted -> {}
            }

            _renderingSceneIndex.value = sceneIndex
            _isVideoGenerating.value = true
            _videoGenProgress.value = 10
            _videoGenStatus.value = "PREPARING SCENE ${scene.sceneNumber}"

            // Enhance scene visual prompt
            val promptToRender = "${scene.visualPrompt}, cinematic lighting, photorealistic 8K render, master shot"

            val result = videoRepo.generateVideo(
                userId = userId,
                prompt = promptToRender,
                duration = "5s",
                aspectRatio = "16:9",
                style = "Cinematic",
                quality = "4K Cinema",
                cameraMovement = scene.cameraAngle,
                sourceImageUri = _movieLeadActorImage.value,
                onProgressUpdate = { status, progress ->
                    _videoGenStatus.value = status
                    _videoGenProgress.value = progress
                }
            )

            _renderingSceneIndex.value = null
            _isVideoGenerating.value = false

            result.onSuccess { videoEntity ->
                val updatedScenes = currentScript.scenes.toMutableList()
                updatedScenes[sceneIndex] = scene.copy(
                    isRendering = false,
                    renderedVideoId = videoEntity.id,
                    renderedVideoUrl = videoEntity.videoUrl
                )
                _movieStoryScript.value = currentScript.copy(scenes = updatedScenes)
                _selectedVideo.value = videoEntity
                _toastMessage.value = "🎬 Scene ${scene.sceneNumber} ya movie imetengenezwa kikamilifu!"
            }.onFailure { err ->
                _toastMessage.value = "Utengenezaji wa Scene ${scene.sceneNumber} umeshindikana: ${err.message}"
            }
        }
    }

    fun renderAllMovieScenes() {
        val currentScript = _movieStoryScript.value ?: return
        viewModelScope.launch {
            for (i in currentScript.scenes.indices) {
                val scene = _movieStoryScript.value?.scenes?.getOrNull(i) ?: continue
                if (scene.renderedVideoId == null) {
                    renderMovieScene(i)
                }
            }
            _toastMessage.value = "🎬 Video za movie zimekamilika!"
        }
    }

    fun copyMovieScript(context: Context) {
        val script = _movieStoryScript.value ?: return
        val builder = StringBuilder()
        builder.append("🎬 NUVIA AI MOVIE PRODUCTION\n")
        builder.append("TITLE: ${script.title}\n")
        builder.append("GENRE: ${script.genre}\n")
        builder.append("LANGUAGE: ${script.language}\n")
        builder.append("LOGLINE: ${script.logline}\n\n")
        builder.append("SYNOPSIS:\n${script.synopsis}\n\n")
        builder.append("CHARACTERS: ${script.characters.joinToString(", ")}\n\n")
        builder.append("=====================================\n\n")

        script.scenes.forEach { scene ->
            builder.append("${scene.heading}\n")
            builder.append("NARRATION: ${scene.storyNarration}\n")
            builder.append("DIALOGUE: ${scene.dialogue}\n")
            builder.append("CAMERA: ${scene.cameraAngle}\n")
            builder.append("LIGHTING: ${scene.lightingAndAtmosphere}\n")
            builder.append("SOUNDTRACK: ${scene.soundtrackMood}\n")
            builder.append("VISUAL PROMPT: ${scene.visualPrompt}\n\n")
        }

        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val clip = android.content.ClipData.newPlainText("NUVIA Movie Script", builder.toString())
            clipboard.setPrimaryClip(clip)
            _toastMessage.value = "📋 Script yote ya movie imenakiliwa kwenye clipboard!"
        } catch (e: Exception) {
            _toastMessage.value = "Imeshindikana kunakili: ${e.message}"
        }
    }

    // Sound FX, Custom Voiceover & Audio Engine
    fun playSoundEffect(fxId: String) {
        movieAudioFxManager.playSoundEffect(fxId)
    }

    fun stopAllMovieAudio() {
        movieAudioFxManager.stopAllAudio()
    }

    fun setSelectedVoiceFilter(filter: VoiceFilterItem) {
        _selectedVoiceFilter.value = filter
        val currentScript = _movieStoryScript.value
        if (currentScript != null) {
            _movieStoryScript.value = currentScript.copy(userVoiceFxFilter = filter.name)
        }
    }

    fun setSelectedGlobalSfx(fxId: String) {
        _selectedGlobalSfxId.value = fxId
        val currentScript = _movieStoryScript.value
        if (currentScript != null) {
            _movieStoryScript.value = currentScript.copy(globalSoundEffectId = fxId)
        }
    }

    fun assignSoundEffectToScene(sceneIndex: Int, fxId: String, fxName: String) {
        val currentScript = _movieStoryScript.value ?: return
        if (sceneIndex !in currentScript.scenes.indices) return
        val updated = currentScript.scenes.toMutableList()
        val scene = updated[sceneIndex]
        updated[sceneIndex] = scene.copy(
            selectedSoundEffectId = fxId,
            selectedSoundEffectName = fxName
        )
        _movieStoryScript.value = currentScript.copy(scenes = updated)
        _toastMessage.value = "🔊 Effect ya '$fxName' imewekwa kwenye Scene ${scene.sceneNumber}!"
    }

    fun startMovieVoiceRecording() {
        if (_isRecordingMovieVoice.value) return
        movieAudioFxManager.stopAllAudio()
        val result = audioRecorder.startRecording("MOVIE_VOICE_${System.currentTimeMillis()}.m4a")
        result.onSuccess {
            _isRecordingMovieVoice.value = true
            _toastMessage.value = "🎙️ Kurekodi sauti yako ya movie kumeanza... Ongea sasa!"
        }.onFailure { e ->
            _toastMessage.value = "Imeshindikana kuanza kurekodi: ${e.message}"
        }
    }

    fun stopMovieVoiceRecording() {
        if (!_isRecordingMovieVoice.value) return
        val file = audioRecorder.stopRecording()
        _isRecordingMovieVoice.value = false
        if (file != null && file.exists()) {
            _movieVoicePath.value = file.absolutePath
            val currentScript = _movieStoryScript.value
            if (currentScript != null) {
                _movieStoryScript.value = currentScript.copy(
                    userCustomVoicePath = file.absolutePath,
                    userVoiceFxFilter = _selectedVoiceFilter.value.name
                )
            }
            _toastMessage.value = "🎙️ Sauti yako ya movie imehifadhiwa kikamilifu! Bonyeza Play kusikiliza."
        } else {
            _toastMessage.value = "Hitilafu ya kurekodi: Sauti haikuhifadhiwa."
        }
    }

    fun playRecordedMovieVoice() {
        val path = _movieVoicePath.value
        if (path.isNullOrBlank()) {
            _toastMessage.value = "Hujarekodi sauti bado. Bonyeza kitufe cha mic kurekodi sauti yako."
            return
        }
        val filter = _selectedVoiceFilter.value
        movieAudioFxManager.playUserVoice(path, filter.pitchMultiplier)
    }

    fun clearMovieVoice() {
        movieAudioFxManager.stopAllAudio()
        _movieVoicePath.value = null
        val currentScript = _movieStoryScript.value
        if (currentScript != null) {
            _movieStoryScript.value = currentScript.copy(userCustomVoicePath = null)
        }
        _toastMessage.value = "Sauti ya movie imeondolewa."
    }

    fun startMovieIdeaVoiceInput(context: Context) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _toastMessage.value = "Utambuzi wa sauti haupatikani kwenye kifaa hiki."
            return
        }
        _isDictatingMovieIdea.value = true
        try {
            movieSpeechRecognizer?.destroy()
        } catch (_: Exception) {}

        movieSpeechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _toastMessage.value = "🎙️ Nieleze wazo lako la movie au aina ya movie..."
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    _isDictatingMovieIdea.value = false
                }
                override fun onError(error: Int) {
                    _isDictatingMovieIdea.value = false
                }
                override fun onResults(results: Bundle?) {
                    _isDictatingMovieIdea.value = false
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        val spoken = matches[0].trim()
                        _moviePlotInput.value = if (_moviePlotInput.value.isBlank()) spoken else "${_moviePlotInput.value} $spoken"
                        
                        // Automatically detect spoken movie genres
                        val lower = spoken.lowercase()
                        when {
                            lower.contains("bongo") || lower.contains("mtaa") || lower.contains("uswahili") -> {
                                MovieGenres.ALL.find { it.id == "bongo_movie" }?.let { _selectedMovieGenre.value = it }
                            }
                            lower.contains("vichekesho") || lower.contains("comedy") || lower.contains("kuchekesha") -> {
                                MovieGenres.ALL.find { it.id == "comedy_funny" }?.let { _selectedMovieGenre.value = it }
                            }
                            lower.contains("kutisha") || lower.contains("jini") || lower.contains("horror") || lower.contains("hofu") -> {
                                MovieGenres.ALL.find { it.id == "horror_terror" }?.let { _selectedMovieGenre.value = it }
                            }
                            lower.contains("karate") || lower.contains("kung fu") || lower.contains("mapigano") -> {
                                MovieGenres.ALL.find { it.id == "kung_fu" }?.let { _selectedMovieGenre.value = it }
                            }
                            lower.contains("ujambazi") || lower.contains("mafia") || lower.contains("kachero") || lower.contains("polisi") -> {
                                MovieGenres.ALL.find { it.id == "crime_mafia" }?.let { _selectedMovieGenre.value = it }
                            }
                            lower.contains("sayansi") || lower.contains("cyberpunk") || lower.contains("roboti") -> {
                                MovieGenres.ALL.find { it.id == "sci_fi_cyberpunk" }?.let { _selectedMovieGenre.value = it }
                            }
                            lower.contains("mapenzi") || lower.contains("romance") || lower.contains("hisia") -> {
                                MovieGenres.ALL.find { it.id == "romantic_drama" }?.let { _selectedMovieGenre.value = it }
                            }
                            lower.contains("katuni") || lower.contains("pixar") || lower.contains("animation") -> {
                                MovieGenres.ALL.find { it.id == "pixar_3d" }?.let { _selectedMovieGenre.value = it }
                            }
                            lower.contains("ufalme") || lower.contains("mwafrika") || lower.contains("asili") -> {
                                MovieGenres.ALL.find { it.id == "african_epic" }?.let { _selectedMovieGenre.value = it }
                            }
                            lower.contains("farasi") || lower.contains("cowboy") || lower.contains("western") -> {
                                MovieGenres.ALL.find { it.id == "western_outlaw" }?.let { _selectedMovieGenre.value = it }
                            }
                        }
                        _toastMessage.value = "💡 Wazo la movie limewekwa kwa sauti: \"$spoken\""
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val langTag = if (_selectedMovieLanguage.value.code == "sw") "sw-TZ" else _selectedMovieLanguage.value.speechLocaleTag
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Taja au eleza aina na wazo la movie unayotaka...")
        }
        try {
            movieSpeechRecognizer?.startListening(intent)
        } catch (_: Exception) {
            _isDictatingMovieIdea.value = false
        }
    }

    fun stopMovieIdeaVoiceInput() {
        _isDictatingMovieIdea.value = false
        try {
            movieSpeechRecognizer?.stopListening()
            movieSpeechRecognizer?.destroy()
        } catch (_: Exception) {}
        movieSpeechRecognizer = null
    }

    // Memories
    fun addMemory(key: String, value: String, category: String) {
        viewModelScope.launch {
            val userId = authRepo.currentUserId.value
            memoryRepo.addMemory(userId, key, value, category)
            _toastMessage.value = "Memory saved."
        }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch {
            memoryRepo.deleteMemory(id)
            _toastMessage.value = "Memory deleted."
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            val userId = authRepo.currentUserId.value
            memoryRepo.clearAllMemories(userId)
            _toastMessage.value = "All memories cleared."
        }
    }

    fun toggleMemory(enabled: Boolean) {
        memoryRepo.toggleMemory(enabled)
    }

    // Profile & Auth
    fun openEmailAuthDialog() {
        _showEmailAuthDialog.value = true
    }

    fun closeEmailAuthDialog() {
        _showEmailAuthDialog.value = false
    }

    fun loginOrSignUp(email: String, name: String, code: String? = null) {
        viewModelScope.launch {
            val result = authRepo.login(email, name, code)
            result.onSuccess { user ->
                val greeting = if (user.isAdmin) "Karibu Super Admin! Mamlaka kamili ya Mmiliki yamewashwa." else "Karibu, ${user.displayName}! Umeingia kikamilifu."
                _toastMessage.value = greeting
                _showEmailAuthDialog.value = false
                subscriptionRepo.syncUserWithFirestore(user.id)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Kushindwa kuingia kwa email."
            }
        }
    }

    fun handleGoogleSignInSuccess(email: String, displayName: String, photoUrl: String?, firebaseUid: String) {
        viewModelScope.launch {
            val result = authRepo.login(email, displayName, null)
            result.onSuccess { user ->
                if (!photoUrl.isNullOrBlank()) {
                    authRepo.updateProfile(displayName, photoUrl)
                }
                subscriptionRepo.syncUserWithFirestore(user.id)
                firestoreGenRepo.observeRuntimeProviderConfig()
                val greeting = if (user.isAdmin) {
                    "Karibu Super Admin ($displayName)! Google verification succeeded."
                } else {
                    "Signed in with Google as $displayName"
                }
                _toastMessage.value = greeting
                _showEmailAuthDialog.value = false
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Failed to sync Google account."
            }
        }
    }

    fun updateRuntimeProviderConfig(newConfig: RuntimeProviderConfig) {
        adminRepo.updateRuntimeProviders(newConfig)
        _veoApiEndpoint.value = newConfig.videoGatewayBaseUrl
        _veoModelName.value = newConfig.videoModelName
        viewModelScope.launch {
            val res = firestoreGenRepo.saveRuntimeProviderConfig(newConfig)
            _toastMessage.value = if (res.isSuccess) {
                "AI Provider config saved locally and synced to Firestore."
            } else {
                "AI Provider config saved locally."
            }
        }
    }

    fun logout(context: Context? = null) {
        viewModelScope.launch {
            context?.let { GoogleAuthHelper.signOut(it) }
            authRepo.logout()
            _showOpeningExperience.value = true
            _toastMessage.value = "Signed out successfully."
        }
    }

    fun updateProfile(name: String, avatar: String?) {
        viewModelScope.launch {
            authRepo.updateProfile(name, avatar)
            _toastMessage.value = "Profile updated."
        }
    }

    fun upgradePlan(planId: String) {
        viewModelScope.launch {
            val userId = authRepo.currentUserId.value
            subscriptionRepo.subscribeUser(userId, planId)
            _showUpgradeScreen.value = false
            _toastMessage.value = "NUVIA Video Studio unlocked successfully!"
        }
    }

    fun cancelSubscription() {
        viewModelScope.launch {
            val userId = authRepo.currentUserId.value
            val res = subscriptionRepo.cancelSubscription(userId)
            res.onSuccess {
                _toastMessage.value = it
            }
        }
    }

    fun restoreSubscription() {
        viewModelScope.launch {
            val userId = authRepo.currentUserId.value
            val result = subscriptionRepo.restoreSubscription(userId)
            result.onSuccess {
                _toastMessage.value = it
            }.onFailure {
                _toastMessage.value = it.message ?: "Failed to restore purchase."
            }
        }
    }

    fun updateAdminPricingConfig(
        daily: String,
        weekly: String,
        monthly: String,
        threeMonths: String,
        annual: String,
        dailyLimit: Int,
        cost10s: Int = 800,
        cost15s: Int = 1200,
        provider: String = "Google DeepMind Veo 3.1 / Vertex AI",
        model: String = "veo-3.1-fast-generate-preview"
    ) {
        adminRepo.updateSubscriptionConfig(
            daily = daily,
            weekly = weekly,
            monthly = monthly,
            threeMonths = threeMonths,
            annual = annual,
            dailyLimit = dailyLimit,
            cost10s = cost10s,
            cost15s = cost15s,
            provider = provider,
            model = model
        )
        _toastMessage.value = "Subscription pricing & daily limits updated across NUVIA platform."
    }

    fun updateOwnerPayoutDetails(
        fullName: String,
        method: String,
        account: String,
        autoPayout: Boolean,
        thresholdTSh: Long
    ) {
        billingManager.updateOwnerPayoutDetails(
            fullName = fullName,
            method = method,
            account = account,
            autoPayout = autoPayout,
            thresholdTSh = thresholdTSh
        )
        _toastMessage.value = "Akaunti yako ya mapato na malipo imehifadhiwa kikamilifu."
    }

    fun triggerManualPayout() {
        val result = billingManager.triggerManualPayout()
        result.onSuccess { message ->
            _toastMessage.value = message
        }.onFailure { error ->
            _toastMessage.value = error.message ?: "Kushindwa kutoa faida."
        }
    }

    fun requestCustomWithdrawal(
        amountTSh: Long,
        customPhoneOrAccount: String,
        method: String,
        recipientName: String
    ) {
        val result = billingManager.requestCustomWithdrawal(
            amountTSh = amountTSh,
            customPhoneOrAccount = customPhoneOrAccount,
            method = method,
            recipientName = recipientName
        )
        result.onSuccess { message ->
            _toastMessage.value = message
        }.onFailure { error ->
            _toastMessage.value = error.message ?: "Kushindwa kutoa faida."
        }
    }

    // Settings & Opening Experience
    fun completeOpeningExperience(customStarter: String? = null) {
        openingPrefs.setWelcomeSeen(true)
        _showOpeningExperience.value = false
        _isFirstTimeUser.value = false
        if (!customStarter.isNullOrBlank()) {
            _currentTab.value = AppNavTab.CHAT
            sendMessage(customStarter)
        }
    }

    fun replayOpeningExperience() {
        _isFirstTimeUser.value = true
        _showOpeningExperience.value = true
    }

    fun toggleSoundEnabled() {
        val current = openingPrefs.soundEnabled.value
        openingPrefs.setSoundEnabled(!current)
        _toastMessage.value = if (!current) "App sound enabled 🔊" else "App sound muted 🔇"
    }

    fun setSoundEnabled(enabled: Boolean) {
        openingPrefs.setSoundEnabled(enabled)
    }

    fun setAppLanguage(langNameOrCode: String) {
        val found = MultilingualManager.findLanguageByName(langNameOrCode)
        selectLanguage(found)
    }
    fun setAutoSpeakResponses(auto: Boolean) { _autoSpeakResponses.value = auto }
    fun setVoicePitch(p: Float) { _voicePitch.value = p }
    fun setVoiceSpeed(s: Float) { _voiceSpeed.value = s }

    fun setToastMessage(msg: String?) { _toastMessage.value = msg }
    fun clearToast() { _toastMessage.value = null }

    override fun onCleared() {
        super.onCleared()
        tts?.shutdown()
        speechRecognizer?.destroy()
        voiceActivationRecognizer?.destroy()
        movieSpeechRecognizer?.destroy()
        movieAudioFxManager.stopAllAudio()
    }
}

data class ExportSessionData(
    val conversationId: String,
    val title: String,
    val messages: List<com.example.data.local.entity.MessageEntity>,
    val languageName: String
)

