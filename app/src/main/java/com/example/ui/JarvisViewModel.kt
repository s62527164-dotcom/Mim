package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.JarvisAiService
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatRepository
import com.example.data.local.JarvisDatabase
import com.example.data.local.SettingsRepository
import com.example.data.model.AppLanguage
import com.example.data.model.AssistantPhase
import com.example.data.model.DashboardModal
import com.example.data.model.JarvisSettings
import com.example.data.model.JarvisTab
import com.example.data.model.ResponseStyle
import com.example.data.model.SystemDiagnostics
import com.example.data.model.VoiceProfile
import com.example.data.system.SystemDiagnosticsProvider
import com.example.voice.JarvisVoiceManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

private const val TAG = "JarvisViewModel"

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val database = JarvisDatabase.getInstance(application)
    private val chatRepository = ChatRepository(database.chatMessageDao())
    private val settingsRepository = SettingsRepository(application)
    private val aiService = JarvisAiService()
    val voiceManager = JarvisVoiceManager(application)

    val settings: StateFlow<JarvisSettings> = settingsRepository.settings

    val messages: StateFlow<List<ChatMessageEntity>> = chatRepository.messages
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    private val _activeTab = MutableStateFlow(JarvisTab.HOME)
    val activeTab: StateFlow<JarvisTab> = _activeTab.asStateFlow()

    private val _activeModal = MutableStateFlow(DashboardModal.NONE)
    val activeModal: StateFlow<DashboardModal> = _activeModal.asStateFlow()

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _lastFailedPrompt = MutableStateFlow<String?>(null)
    val lastFailedPrompt: StateFlow<String?> = _lastFailedPrompt.asStateFlow()

    private val _thinkingAudioLevel = MutableStateFlow(0f)

    private val _diagnostics = MutableStateFlow(
        SystemDiagnosticsProvider.collect(
            context = application,
            speechAvailable = voiceManager.isRecognitionAvailable,
            ttsReady = voiceManager.ttsReady.value,
        )
    )
    val diagnostics: StateFlow<SystemDiagnostics> = _diagnostics.asStateFlow()

    val partialTranscript: StateFlow<String> = voiceManager.partialTranscript
    val voiceError: StateFlow<String?> = voiceManager.voiceError
    val isListening: StateFlow<Boolean> = voiceManager.isListening
    val isSpeaking: StateFlow<Boolean> = voiceManager.isSpeaking
    val ttsReady: StateFlow<Boolean> = voiceManager.ttsReady
    val rmsDb: StateFlow<Float> = voiceManager.rmsDb

    val assistantPhase: StateFlow<AssistantPhase> = combine(
        voiceManager.isListening,
        _isThinking,
        voiceManager.isSpeaking,
        _lastError,
    ) { listening, thinking, speaking, error ->
        when {
            listening -> AssistantPhase.LISTENING
            thinking -> AssistantPhase.THINKING
            speaking -> AssistantPhase.SPEAKING
            !error.isNullOrBlank() -> AssistantPhase.ERROR
            else -> AssistantPhase.IDLE
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AssistantPhase.IDLE,
    )

    val audioLevel: StateFlow<Float> = combine(
        voiceManager.audioLevel,
        _thinkingAudioLevel,
        assistantPhase,
    ) { voiceLevel, thinkLevel, phase ->
        when (phase) {
            AssistantPhase.LISTENING, AssistantPhase.SPEAKING -> voiceLevel
            AssistantPhase.THINKING -> thinkLevel
            else -> 0f
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0f,
    )

    private var activeGenerationJob: Job? = null
    private var thinkingPulseJob: Job? = null

    init {
        refreshDiagnostics()
    }

    fun selectTab(tab: JarvisTab) {
        _activeTab.value = tab
        _activeModal.value = DashboardModal.NONE
    }

    fun openModal(modal: DashboardModal) {
        _activeModal.value = modal
        if (modal == DashboardModal.SYSTEM_INFO) {
            refreshDiagnostics()
        }
    }

    fun closeModal() {
        _activeModal.value = DashboardModal.NONE
    }

    fun refreshDiagnostics() {
        _diagnostics.value = SystemDiagnosticsProvider.collect(
            context = getApplication(),
            speechAvailable = voiceManager.isRecognitionAvailable,
            ttsReady = voiceManager.ttsReady.value,
        )
    }

    fun sendMessage(
        rawText: String,
        navigateToChat: Boolean = false,
        speakReplyOverride: Boolean? = null,
    ) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        if (navigateToChat) {
            _activeTab.value = JarvisTab.CHAT
            _activeModal.value = DashboardModal.NONE
        }

        voiceManager.stopListening()
        voiceManager.stopSpeaking()
        _lastError.value = null
        _lastFailedPrompt.value = null

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            val currentSettings = settings.value
            val previousHistory = chatRepository.getAllMessages()

            // Persist user turn immediately
            chatRepository.saveMessage(
                role = "user",
                content = text,
                languageCode = currentSettings.language.code,
            )

            _isThinking.value = true
            _streamingReply.value = ""
            startThinkingPulse()

            try {
                val finalReply = aiService.streamReply(
                    prompt = text,
                    historyEntities = previousHistory,
                    settings = currentSettings,
                    onChunk = { accumulated ->
                        _streamingReply.value = accumulated
                    },
                )

                _streamingReply.value = ""
                _isThinking.value = false
                stopThinkingPulse()

                chatRepository.saveMessage(
                    role = "model",
                    content = finalReply,
                    languageCode = currentSettings.language.code,
                )

                val shouldSpeak = speakReplyOverride ?: currentSettings.autoSpeakReplies
                if (shouldSpeak) {
                    speakText(finalReply, currentSettings.language)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI response timed out after fallback attempt", e)
                handleGenerationFailure(
                    prompt = text,
                    message = "Connection timed out waiting for JARVIS core. Please try again.",
                    languageCode = currentSettings.language.code,
                )
            } catch (e: CancellationException) {
                _streamingReply.value = ""
                _isThinking.value = false
                stopThinkingPulse()
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI response generation failed", e)
                val friendly = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Unable to reach JARVIS AI core. Check your internet connection and try again."
                handleGenerationFailure(
                    prompt = text,
                    message = friendly,
                    languageCode = currentSettings.language.code,
                )
            }
        }
    }

    private suspend fun handleGenerationFailure(
        prompt: String,
        message: String,
        languageCode: String,
    ) {
        _streamingReply.value = ""
        _isThinking.value = false
        stopThinkingPulse()
        _lastError.value = message
        _lastFailedPrompt.value = prompt
        chatRepository.saveMessage(
            role = "model",
            content = message,
            languageCode = languageCode,
            isError = true,
        )
    }

    fun retryLastMessage() {
        val retryText = _lastFailedPrompt.value ?: return
        sendMessage(retryText, navigateToChat = false)
    }

    fun startVoiceInput(
        autoSend: Boolean = true,
        navigateToChatOnResult: Boolean = false,
    ) {
        _lastError.value = null
        voiceManager.startListening(
            language = settings.value.language,
            onFinalResult = { spokenText ->
                if (autoSend && spokenText.isNotBlank()) {
                    sendMessage(
                        rawText = spokenText,
                        navigateToChat = navigateToChatOnResult,
                        speakReplyOverride = true,
                    )
                }
            },
            onError = { errorMsg ->
                Log.w(TAG, "Voice input error: $errorMsg")
            },
        )
    }

    fun stopVoiceInput() {
        voiceManager.stopListening()
    }

    fun stopSpeaking() {
        voiceManager.stopSpeaking()
    }

    fun clearErrorBanner() {
        _lastError.value = null
        voiceManager.clearError()
    }

    fun speakText(text: String, language: AppLanguage = settings.value.language) {
        val s = settings.value
        val detectedLang = if (text.any { it in '\u0980'..'\u09FF' }) {
            AppLanguage.BANGLA
        } else {
            language
        }
        voiceManager.speak(
            text = text,
            language = detectedLang,
            speechRate = s.speechRate,
            pitch = s.voicePitch,
        )
    }

    fun deleteMessage(id: Long) {
        viewModelScope.launch {
            chatRepository.deleteMessage(id)
        }
    }

    fun clearConversation() {
        activeGenerationJob?.cancel()
        voiceManager.stopSpeaking()
        _streamingReply.value = ""
        _isThinking.value = false
        stopThinkingPulse()
        _lastError.value = null
        _lastFailedPrompt.value = null
        viewModelScope.launch {
            chatRepository.clearAll()
        }
    }

    // Settings updates
    fun setDarkTheme(isDark: Boolean) {
        settingsRepository.updateSettings { it.copy(isDarkTheme = isDark) }
    }

    fun setLanguage(language: AppLanguage) {
        settingsRepository.updateSettings { it.copy(language = language) }
    }

    fun setVoiceProfile(profile: VoiceProfile) {
        settingsRepository.updateSettings {
            it.copy(
                voiceProfile = profile,
                speechRate = profile.defaultRate,
                voicePitch = profile.defaultPitch,
            )
        }
    }

    fun setResponseStyle(style: ResponseStyle) {
        settingsRepository.updateSettings { it.copy(responseStyle = style) }
    }

    fun setAutoSpeak(enabled: Boolean) {
        settingsRepository.updateSettings { it.copy(autoSpeakReplies = enabled) }
    }

    fun setTypingAnimation(enabled: Boolean) {
        settingsRepository.updateSettings { it.copy(typingAnimationEnabled = enabled) }
    }

    fun setShowTelemetry(enabled: Boolean) {
        settingsRepository.updateSettings { it.copy(showSystemTelemetry = enabled) }
    }

    fun setSpeechRate(rate: Float) {
        settingsRepository.updateSettings { it.copy(speechRate = rate.coerceIn(0.65f, 1.45f)) }
    }

    fun setVoicePitch(pitch: Float) {
        settingsRepository.updateSettings { it.copy(voicePitch = pitch.coerceIn(0.65f, 1.35f)) }
    }

    private fun startThinkingPulse() {
        thinkingPulseJob?.cancel()
        thinkingPulseJob = viewModelScope.launch {
            var phase = 0f
            while (isActive && _isThinking.value) {
                phase += 0.22f
                _thinkingAudioLevel.value = (0.32f + 0.30f * abs(sin(phase))).coerceIn(0.18f, 0.72f)
                delay(60L)
            }
        }
    }

    private fun stopThinkingPulse() {
        thinkingPulseJob?.cancel()
        thinkingPulseJob = null
        _thinkingAudioLevel.value = 0f
    }

    override fun onCleared() {
        super.onCleared()
        activeGenerationJob?.cancel()
        thinkingPulseJob?.cancel()
        voiceManager.release()
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(JarvisViewModel::class.java)) {
                return JarvisViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
