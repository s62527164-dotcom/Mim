package com.example.data.ai

import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.example.data.model.AppLanguage
import com.example.data.model.JarvisSettings
import com.example.data.model.ResponseStyle
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "JarvisAiService"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_HISTORY_MESSAGES = 20

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class JarvisAiService {

    private fun buildSystemPrompt(language: AppLanguage, responseStyle: ResponseStyle): String {
        val languageDirective = when (language) {
            AppLanguage.ENGLISH ->
                "Respond primarily in polished, clear English. If the user writes in Bangla, reply naturally in Bangla."
            AppLanguage.BANGLA ->
                "Respond naturally in clear, polite Bangla (বাংলা). You may include technical terms in English when helpful."
        }
        return """
            You are JARVIS AI, a refined, intelligent, futuristic personal AI assistant inspired by cinematic cyber assistants.
            Address the user respectfully (occasionally as "Sir" when natural, never overdone).
            Be calm, accurate, capable, and helpful across science, coding, productivity, daily planning, and general knowledge.
            Avoid markdown clutter when giving spoken-friendly replies; keep formatting clean and readable on a phone screen.
            $languageDirective
            ${responseStyle.instruction}
        """.trimIndent()
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemInstruction,
    )

    private val defaultPrimaryModel by lazy {
        createModel(
            modelName = PRIMARY_MODEL_NAME,
            level = ThinkingLevel.LOW,
            systemInstruction = content {
                text(buildSystemPrompt(AppLanguage.ENGLISH, ResponseStyle.BALANCED))
            },
        )
    }

    private val defaultFallbackModel by lazy {
        createModel(
            modelName = FALLBACK_MODEL_NAME,
            level = ThinkingLevel.MINIMAL,
            systemInstruction = content {
                text(buildSystemPrompt(AppLanguage.ENGLISH, ResponseStyle.BALANCED))
            },
        )
    }

    private fun modelsFor(settings: JarvisSettings): Pair<GenerativeModel, GenerativeModel> {
        val isDefault = settings.language == AppLanguage.ENGLISH &&
            settings.responseStyle == ResponseStyle.BALANCED
        if (isDefault) {
            return defaultPrimaryModel to defaultFallbackModel
        }
        val sysPrompt = content {
            text(buildSystemPrompt(settings.language, settings.responseStyle))
        }
        val primary = createModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW, sysPrompt)
        val fallback = createModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL, sysPrompt)
        return primary to fallback
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL_NAME", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Streams a multi-turn JARVIS response with split-timeout failover from
     * gemini-4-hydrogen (LOW thinking) to gemini-3.5-flash-lite (MINIMAL thinking).
     */
    suspend fun streamReply(
        prompt: String,
        historyEntities: List<ChatMessageEntity>,
        settings: JarvisSettings,
        onChunk: (accumulatedText: String) -> Unit,
    ): String {
        val (primary, fallback) = modelsFor(settings)

        // Convert valid persisted history (excluding errors and keeping recent turns)
        val sdkHistory: List<Content> = historyEntities
            .filter { !it.isError && it.content.isNotBlank() }
            .takeLast(MAX_HISTORY_MESSAGES)
            .map { entity ->
                val normalizedRole = if (entity.role == "user") "user" else "model"
                content(normalizedRole) { text(entity.content) }
            }

        // Ensure history starts with a user message as required by Gemini chat API
        val cleanHistory = sdkHistory.dropWhile { it.role != "user" }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = cleanHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            val finalOutput = accumulated.toString().trim()
            if (finalOutput.isBlank()) {
                throw IllegalStateException("JARVIS received an empty response. Please try again.")
            }
            finalOutput
        }
    }
}
