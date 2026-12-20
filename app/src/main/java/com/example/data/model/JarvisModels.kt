package com.example.data.model

enum class AppLanguage(
    val code: String,
    val localeTag: String,
    val displayName: String,
    val shortCode: String,
) {
    ENGLISH("en", "en-US", "English", "EN"),
    BANGLA("bn", "bn-BD", "বাংলা (Bangla)", "BN"),
}

enum class VoiceProfile(
    val id: String,
    val label: String,
    val description: String,
    val defaultPitch: Float,
    val defaultRate: Float,
) {
    CLASSIC("classic", "JARVIS Classic", "Composed, crisp British-style cadence", 0.90f, 1.00f),
    CALM("calm", "Neural Calm", "Warm, measured executive tone", 0.85f, 0.92f),
    RAPID("rapid", "Rapid Briefing", "Fast, high-efficiency telemetry voice", 1.02f, 1.18f),
}

enum class ResponseStyle(
    val id: String,
    val label: String,
    val description: String,
    val instruction: String,
) {
    CONCISE(
        "concise",
        "Concise",
        "Direct, sharp answers in 1–3 sentences",
        "Keep answers concise, crisp, and direct (typically 1 to 3 sentences unless the user explicitly asks for detail)."
    ),
    BALANCED(
        "balanced",
        "Balanced",
        "Clear, structured, helpful explanations",
        "Provide clear, balanced, well-structured answers with practical detail."
    ),
    DETAILED(
        "detailed",
        "Detailed",
        "In-depth analysis and step-by-step guidance",
        "Provide comprehensive, step-by-step technical and strategic explanations when appropriate."
    ),
}

enum class AssistantPhase {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR,
}

enum class JarvisTab(val route: String, val label: String) {
    HOME("home", "HOME"),
    CHAT("chat", "CHAT"),
    VOICE("voice", "VOICE"),
    SETTINGS("settings", "SETTINGS"),
}

enum class DashboardModal {
    NONE,
    CHAT_HISTORY,
    SYSTEM_INFO,
    ABOUT,
}

data class JarvisSettings(
    val isDarkTheme: Boolean = true,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val voiceProfile: VoiceProfile = VoiceProfile.CLASSIC,
    val responseStyle: ResponseStyle = ResponseStyle.BALANCED,
    val autoSpeakReplies: Boolean = true,
    val typingAnimationEnabled: Boolean = true,
    val showSystemTelemetry: Boolean = true,
    val speechRate: Float = 1.00f,
    val voicePitch: Float = 0.90f,
)

data class SystemDiagnostics(
    val androidVersion: String = "",
    val apiLevel: Int = 0,
    val deviceModel: String = "",
    val cpuCores: Int = 0,
    val ramUsedGb: Float = 0f,
    val ramTotalGb: Float = 0f,
    val storageUsedGb: Float = 0f,
    val storageTotalGb: Float = 0f,
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val networkStatus: String = "Checking…",
    val isOnline: Boolean = false,
    val speechRecognizerAvailable: Boolean = false,
    val ttsReady: Boolean = false,
    val aiModelPrimary: String = "gemini-4-hydrogen",
    val aiModelFallback: String = "gemini-3.5-flash-lite",
)
