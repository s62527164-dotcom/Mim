package com.example.data.local

import android.content.Context
import com.example.data.model.AppLanguage
import com.example.data.model.JarvisSettings
import com.example.data.model.ResponseStyle
import com.example.data.model.VoiceProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<JarvisSettings> = _settings.asStateFlow()

    private fun loadSettings(): JarvisSettings {
        val langCode = prefs.getString(KEY_LANGUAGE, AppLanguage.ENGLISH.code)
        val voiceId = prefs.getString(KEY_VOICE_PROFILE, VoiceProfile.CLASSIC.id)
        val styleId = prefs.getString(KEY_RESPONSE_STYLE, ResponseStyle.BALANCED.id)

        return JarvisSettings(
            isDarkTheme = prefs.getBoolean(KEY_DARK_THEME, true),
            language = AppLanguage.entries.firstOrNull { it.code == langCode }
                ?: AppLanguage.ENGLISH,
            voiceProfile = VoiceProfile.entries.firstOrNull { it.id == voiceId }
                ?: VoiceProfile.CLASSIC,
            responseStyle = ResponseStyle.entries.firstOrNull { it.id == styleId }
                ?: ResponseStyle.BALANCED,
            autoSpeakReplies = prefs.getBoolean(KEY_AUTO_SPEAK, true),
            typingAnimationEnabled = prefs.getBoolean(KEY_TYPING_ANIM, true),
            showSystemTelemetry = prefs.getBoolean(KEY_TELEMETRY, true),
            speechRate = prefs.getFloat(KEY_SPEECH_RATE, VoiceProfile.CLASSIC.defaultRate),
            voicePitch = prefs.getFloat(KEY_VOICE_PITCH, VoiceProfile.CLASSIC.defaultPitch),
        )
    }

    fun updateSettings(transform: (JarvisSettings) -> JarvisSettings) {
        _settings.update { current ->
            val updated = transform(current)
            prefs.edit()
                .putBoolean(KEY_DARK_THEME, updated.isDarkTheme)
                .putString(KEY_LANGUAGE, updated.language.code)
                .putString(KEY_VOICE_PROFILE, updated.voiceProfile.id)
                .putString(KEY_RESPONSE_STYLE, updated.responseStyle.id)
                .putBoolean(KEY_AUTO_SPEAK, updated.autoSpeakReplies)
                .putBoolean(KEY_TYPING_ANIM, updated.typingAnimationEnabled)
                .putBoolean(KEY_TELEMETRY, updated.showSystemTelemetry)
                .putFloat(KEY_SPEECH_RATE, updated.speechRate)
                .putFloat(KEY_VOICE_PITCH, updated.voicePitch)
                .apply()
            updated
        }
    }

    companion object {
        private const val PREFS_NAME = "jarvis_ai_settings"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_VOICE_PROFILE = "voice_profile"
        private const val KEY_RESPONSE_STYLE = "response_style"
        private const val KEY_AUTO_SPEAK = "auto_speak"
        private const val KEY_TYPING_ANIM = "typing_anim"
        private const val KEY_TELEMETRY = "show_telemetry"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_VOICE_PITCH = "voice_pitch"
    }
}
