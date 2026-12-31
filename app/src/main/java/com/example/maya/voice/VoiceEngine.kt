package com.example.maya.voice

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.maya.model.VoiceLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * Handles real Android SpeechRecognizer (Hindi/Hinglish/English) with live RMS level
 * and real Android TextToSpeech preferring a natural female Hindi (hi-IN) voice.
 */
class VoiceEngine(
    private val context: Context,
    private val onResult: (String) -> Unit,
    private val onPartial: (String) -> Unit,
    private val onListeningChanged: (Boolean) -> Unit,
    private val onSpeakingChanged: (Boolean) -> Unit,
    private val onError: (String) -> Unit
) : TextToSpeech.OnInitListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var ttsReady = false
    private var selectedVoiceLabel = "Initializing..."

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _activeVoiceName = MutableStateFlow("Hindi Female (hi-IN)")
    val activeVoiceName: StateFlow<String> = _activeVoiceName.asStateFlow()

    private val _isSpeechAvailable = MutableStateFlow(SpeechRecognizer.isRecognitionAvailable(context))
    val isSpeechAvailable: StateFlow<Boolean> = _isSpeechAvailable.asStateFlow()

    private var speechRate = 1.02f
    private var speechPitch = 1.08f

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            configureHindiFemaleVoice()
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    mainHandler.post { onSpeakingChanged(true) }
                }

                override fun onDone(utteranceId: String?) {
                    mainHandler.post { onSpeakingChanged(false) }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    mainHandler.post { onSpeakingChanged(false) }
                }
            })
        } else {
            Log.w(TAG, "TTS initialization failed: $status")
            _activeVoiceName.value = "TTS unavailable"
        }
    }

    private fun configureHindiFemaleVoice() {
        val engine = tts ?: return
        val hindiLocale = Locale.forLanguageTag("hi-IN")
        val langResult = engine.setLanguage(hindiLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.forLanguageTag("en-IN"))
        }

        // Prefer a natural high-quality female Hindi voice installed on device
        val voices = try {
            engine.voices.orEmpty()
        } catch (_: Exception) {
            emptySet()
        }
        val bestVoice: Voice? = voices
            .filter { it.locale.language == "hi" }
            .sortedByDescending { v ->
                var score = 0
                val n = v.name.lowercase()
                if (n.contains("hia") || n.contains("hid") || n.contains("female") || n.contains("wavenet-a") || n.contains("wavenet-d")) score += 40
                if (n.contains("network") && !n.contains("local")) score += 10
                if (v.quality >= Voice.QUALITY_HIGH) score += 25
                if (!v.isNetworkConnectionRequired) score += 15 // Prefer offline for privacy & speed
                score
            }
            .firstOrNull()

        if (bestVoice != null) {
            engine.voice = bestVoice
            selectedVoiceLabel = "${bestVoice.name} (${bestVoice.locale.toLanguageTag()})"
        } else {
            selectedVoiceLabel = "Default Hindi (hi-IN)"
        }
        engine.setPitch(speechPitch)
        engine.setSpeechRate(speechRate)
        _activeVoiceName.value = selectedVoiceLabel
    }

    fun updateVoiceTuning(rate: Float, pitch: Float) {
        speechRate = rate.coerceIn(0.75f, 1.35f)
        speechPitch = pitch.coerceIn(0.85f, 1.35f)
        tts?.setSpeechRate(speechRate)
        tts?.setPitch(speechPitch)
    }

    fun playWakeChime() {
        try {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 55)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 120)
            mainHandler.postDelayed({ tone.release() }, 200)
        } catch (_: Exception) {
            // Non-critical
        }
    }

    fun speak(text: String) {
        if (!ttsReady || text.isBlank()) return
        val cleanText = text
            .replace(Regex("""\[.*?]"""), "")
            .replace("•", "")
            .trim()
        val id = UUID.randomUUID().toString()
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    fun stopSpeaking() {
        tts?.stop()
        onSpeakingChanged(false)
    }

    fun startListening(language: VoiceLanguage) {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _isSpeechAvailable.value = false
                onError("Speech recognition service not available on this device. You can type commands below.")
                return@post
            }
            _isSpeechAvailable.value = true
            stopListeningInternal()

            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    onListeningChanged(true)
                }

                override fun onBeginningOfSpeech() = Unit

                override fun onRmsChanged(rmsdB: Float) {
                    // Normalize dB (-2..10) into smooth 0f..1f energy
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    _rmsLevel.value = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _rmsLevel.value = 0f
                    onListeningChanged(false)
                }

                override fun onError(error: Int) {
                    _rmsLevel.value = 0f
                    onListeningChanged(false)
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Please speak again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy, please retry."
                        else -> "Voice input paused (code $error)."
                    }
                    onError(msg)
                }

                override fun onResults(results: Bundle?) {
                    _rmsLevel.value = 0f
                    onListeningChanged(false)
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull()?.trim().orEmpty()
                    if (best.isNotEmpty()) {
                        onResult(best)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partial = matches?.firstOrNull()?.trim().orEmpty()
                    if (partial.isNotEmpty()) {
                        onPartial(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.bcp47)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.bcp47)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            try {
                recognizer.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start listening", e)
                onListeningChanged(false)
                onError("Unable to start microphone listener.")
            }
        }
    }

    fun stopListening() {
        mainHandler.post { stopListeningInternal() }
    }

    private fun stopListeningInternal() {
        _rmsLevel.value = 0f
        onListeningChanged(false)
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    fun release() {
        stopListeningInternal()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    companion object {
        private const val TAG = "MayaVoiceEngine"
    }
}
