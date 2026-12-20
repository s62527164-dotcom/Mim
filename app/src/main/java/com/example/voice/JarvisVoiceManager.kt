package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.model.AppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sin

private const val TAG = "JarvisVoiceManager"

class JarvisVoiceManager(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var speakingWaveJob: Job? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _ttsReady = MutableStateFlow(false)
    val ttsReady: StateFlow<Boolean> = _ttsReady.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _rmsDb = MutableStateFlow(0f)
    val rmsDb: StateFlow<Float> = _rmsDb.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    val isRecognitionAvailable: Boolean
        get() = runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)

    init {
        initTextToSpeech()
    }

    private fun initTextToSpeech() {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    _ttsReady.value = true
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post {
                                _isSpeaking.value = true
                                startSpeakingWaveEnvelope()
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                _isSpeaking.value = false
                                stopSpeakingWaveEnvelope()
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                _isSpeaking.value = false
                                stopSpeakingWaveEnvelope()
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            mainHandler.post {
                                _isSpeaking.value = false
                                stopSpeakingWaveEnvelope()
                            }
                        }
                    })
                    Log.d(TAG, "TTS engine initialized successfully.")
                } else {
                    Log.w(TAG, "TTS initialization returned status: $status")
                    _ttsReady.value = false
                }
            }
        }.onFailure { e ->
            Log.e(TAG, "Failed to initialize TTS engine", e)
            _ttsReady.value = false
        }
    }

    private fun startSpeakingWaveEnvelope() {
        speakingWaveJob?.cancel()
        speakingWaveJob = scope.launch {
            var phase = 0f
            while (isActive && _isSpeaking.value) {
                phase += 0.28f
                val wave = (0.45f + 0.32f * abs(sin(phase)) + 0.22f * abs(sin(phase * 2.3f)))
                    .coerceIn(0.18f, 0.98f)
                _audioLevel.value = wave
                _rmsDb.value = wave * 10f
                delay(55L)
            }
        }
    }

    private fun stopSpeakingWaveEnvelope() {
        speakingWaveJob?.cancel()
        speakingWaveJob = null
        if (!_isListening.value) {
            _audioLevel.value = 0f
            _rmsDb.value = 0f
        }
    }

    fun startListening(
        language: AppLanguage,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        stopSpeaking()
        _voiceError.value = null
        _partialTranscript.value = ""

        if (!isRecognitionAvailable) {
            val msg = "Speech recognition service is unavailable on this device. You can still type your command below."
            _voiceError.value = msg
            onError(msg)
            return
        }

        mainHandler.post {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            _isListening.value = true
                            _voiceError.value = null
                        }

                        override fun onBeginningOfSpeech() {
                            _isListening.value = true
                        }

                        override fun onRmsChanged(rmsdB: Float) {
                            // Android SpeechRecognizer rmsdB typically ranges from ~-2f to 10f
                            _rmsDb.value = rmsdB.coerceAtLeast(0f)
                            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                            // Boost sensitivity slightly for natural pulsing response
                            _audioLevel.value = (normalized * 1.15f).coerceIn(0f, 1f)
                        }

                        override fun onBufferReceived(buffer: ByteArray?) = Unit

                        override fun onEndOfSpeech() {
                            _isListening.value = false
                            _audioLevel.value = 0f
                        }

                        override fun onError(error: Int) {
                            _isListening.value = false
                            _audioLevel.value = 0f
                            _rmsDb.value = 0f
                            val errorMsg = mapSpeechError(error)
                            if (error != SpeechRecognizer.ERROR_CLIENT) {
                                _voiceError.value = errorMsg
                                onError(errorMsg)
                            }
                        }

                        override fun onResults(results: Bundle?) {
                            _isListening.value = false
                            _audioLevel.value = 0f
                            _rmsDb.value = 0f
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val text = matches?.firstOrNull()?.trim().orEmpty()
                            _partialTranscript.value = text
                            if (text.isNotEmpty()) {
                                onFinalResult(text)
                            } else {
                                val msg = "No speech detected. Please try again."
                                _voiceError.value = msg
                                onError(msg)
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val partial = partialResults
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                .orEmpty()
                            if (partial.isNotBlank()) {
                                _partialTranscript.value = partial
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) = Unit
                    })
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.localeTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }

                speechRecognizer?.startListening(intent)
                _isListening.value = true
            } catch (e: Exception) {
                Log.e(TAG, "Error starting SpeechRecognizer", e)
                _isListening.value = false
                val msg = e.localizedMessage ?: "Unable to start microphone listener."
                _voiceError.value = msg
                onError(msg)
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching {
                speechRecognizer?.stopListening()
            }
            _isListening.value = false
            _audioLevel.value = 0f
            _rmsDb.value = 0f
        }
    }

    fun speak(
        text: String,
        language: AppLanguage,
        speechRate: Float,
        pitch: Float,
    ) {
        val engine = tts
        if (engine == null || !_ttsReady.value || text.isBlank()) return

        mainHandler.post {
            runCatching {
                val targetLocale = when (language) {
                    AppLanguage.BANGLA -> resolveBanglaLocale(engine)
                    AppLanguage.ENGLISH -> resolveEnglishLocale(engine)
                }
                engine.language = targetLocale
                engine.setSpeechRate(speechRate.coerceIn(0.65f, 1.5f))
                engine.setPitch(pitch.coerceIn(0.65f, 1.4f))

                // Strip common markdown symbols so TTS sounds natural
                val cleanText = text
                    .replace(Regex("[*_`#~]+"), "")
                    .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
                    .trim()

                val utteranceId = UUID.randomUUID().toString()
                engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            }.onFailure { e ->
                Log.e(TAG, "TTS speak failed", e)
                _isSpeaking.value = false
                stopSpeakingWaveEnvelope()
            }
        }
    }

    private fun resolveBanglaLocale(engine: TextToSpeech): Locale {
        val bd = Locale.forLanguageTag("bn-BD")
        val bdStatus = engine.isLanguageAvailable(bd)
        if (bdStatus >= TextToSpeech.LANG_AVAILABLE) return bd

        val india = Locale.forLanguageTag("bn-IN")
        val inStatus = engine.isLanguageAvailable(india)
        if (inStatus >= TextToSpeech.LANG_AVAILABLE) return india

        return Locale.forLanguageTag("bn")
    }

    private fun resolveEnglishLocale(engine: TextToSpeech): Locale {
        val gb = Locale.UK
        if (engine.isLanguageAvailable(gb) >= TextToSpeech.LANG_AVAILABLE) return gb
        return Locale.US
    }

    fun stopSpeaking() {
        mainHandler.post {
            runCatching { tts?.stop() }
            _isSpeaking.value = false
            stopSpeakingWaveEnvelope()
        }
    }

    fun clearError() {
        _voiceError.value = null
    }

    fun release() {
        speakingWaveJob?.cancel()
        mainHandler.post {
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
            tts = null
        }
    }

    private fun mapSpeechError(errorCode: Int): String = when (errorCode) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error. Check your microphone."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Network issue during voice recognition. Check your connection."
        SpeechRecognizer.ERROR_NO_MATCH -> "I didn't catch that, Sir. Please try speaking again."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Voice core is busy. Please wait a moment."
        SpeechRecognizer.ERROR_SERVER -> "Speech recognition server encountered an error."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No voice input detected."
        else -> "Voice recognition interrupted (code $errorCode)."
    }
}
