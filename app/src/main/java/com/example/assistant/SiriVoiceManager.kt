package com.example.assistant

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.model.Qwen3Voice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

class SiriVoiceManager(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.Main.immediate)
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speakingPulseJob: Job? = null
    private var currentUtteranceDoneCallback: (() -> Unit)? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private var onFinalResultCallback: ((String) -> Unit)? = null
    private var onErrorCallback: ((String) -> Unit)? = null

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                engine.language = Locale.getDefault()
                engine.setSpeechRate(1.05f)
                engine.setPitch(1.0f)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                        startSpeakingPulse()
                    }

                    override fun onDone(utteranceId: String?) {
                        stopSpeakingPulse()
                        _isSpeaking.value = false
                        _audioLevel.value = 0f
                        val callback = currentUtteranceDoneCallback
                        currentUtteranceDoneCallback = null
                        if (callback != null) {
                            scope.launch { callback() }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        stopSpeakingPulse()
                        _isSpeaking.value = false
                        _audioLevel.value = 0f
                        currentUtteranceDoneCallback = null
                    }
                })
                ttsReady = true
            }
        }
    }

    private fun startSpeakingPulse() {
        speakingPulseJob?.cancel()
        speakingPulseJob = scope.launch {
            var tick = 0
            while (isActive && _isSpeaking.value) {
                val wave = 0.35f + 0.45f * kotlin.math.abs(kotlin.math.sin(tick * 0.45)).toFloat()
                _audioLevel.value = wave
                tick++
                delay(70)
            }
        }
    }

    private fun stopSpeakingPulse() {
        speakingPulseJob?.cancel()
        speakingPulseJob = null
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context)
    }

    fun startListening(
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopSpeaking()
        onFinalResultCallback = onFinalResult
        onErrorCallback = onError
        _partialTranscript.value = ""

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("On-device speech recognition is unavailable here. Use Type to Siri below.")
            return
        }

        runCatching {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                    }

                    override fun onBeginningOfSpeech() {
                        _isListening.value = true
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
                        _audioLevel.value = normalized
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _audioLevel.value = 0f
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _audioLevel.value = 0f
                        val message = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap the orb or type to Siri."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Try again or type below."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is needed to listen."
                            SpeechRecognizer.ERROR_AUDIO -> "Microphone is busy or unavailable."
                            SpeechRecognizer.ERROR_NETWORK,
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech service network timeout. You can type to Siri below."
                            else -> "Couldn't hear clearly (code $error). Try typing below."
                        }
                        onErrorCallback?.invoke(message)
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _audioLevel.value = 0f
                        val text = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        _partialTranscript.value = text
                        if (text.isNotEmpty()) {
                            onFinalResultCallback?.invoke(text)
                        } else {
                            onErrorCallback?.invoke("Didn't catch that. Try again.")
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (partial.isNotEmpty()) {
                            _partialTranscript.value = partial
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            _isListening.value = true
            speechRecognizer?.startListening(intent)
        }.onFailure { err ->
            _isListening.value = false
            onError("Could not start microphone: ${err.localizedMessage ?: "unknown error"}")
        }
    }

    fun stopListeningAndSubmit() {
        runCatching {
            speechRecognizer?.stopListening()
        }
        _isListening.value = false
        _audioLevel.value = 0f
    }

    fun cancelListening() {
        runCatching {
            speechRecognizer?.cancel()
        }
        _isListening.value = false
        _audioLevel.value = 0f
        _partialTranscript.value = ""
    }

    fun speak(
        text: String,
        voice: Qwen3Voice = Qwen3Voice.SERENA,
        rateMultiplier: Float = 1.05f,
        pitchMultiplier: Float = 1.0f,
        onDone: (() -> Unit)? = null
    ) {
        if (!ttsReady || text.isBlank()) {
            onDone?.invoke()
            return
        }

        currentUtteranceDoneCallback = onDone
        val engine = tts ?: return

        // Configure Qwen 3 acoustic profile
        val effectiveRate = (voice.speechRateMultiplier * rateMultiplier).coerceIn(0.6f, 2.0f)
        val effectivePitch = (voice.pitchMultiplier * pitchMultiplier).coerceIn(0.6f, 2.0f)
        engine.setSpeechRate(effectiveRate)
        engine.setPitch(effectivePitch)

        // Try to match high-quality neural voice by gender/locale if available
        runCatching {
            val availableVoices = engine.voices
            if (!availableVoices.isNullOrEmpty()) {
                val match = availableVoices.firstOrNull { v ->
                    val name = v.name.lowercase()
                    v.locale.language == Locale.getDefault().language &&
                        if (voice.gender == "Female") name.contains("female") || name.contains("f0") || name.contains("eva")
                        else name.contains("male") || name.contains("m0") || name.contains("david")
                } ?: availableVoices.firstOrNull { it.locale.language == Locale.getDefault().language }
                if (match != null) {
                    engine.voice = match
                }
            }
        }

        val clean = cleanTextForQwen3Tts(text)
        val utteranceId = UUID.randomUUID().toString()
        engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    private fun cleanTextForQwen3Tts(raw: String): String {
        return raw
            .replace(Regex("\\[ACTION:[^\\]]+\\]"), "")
            .replace(Regex("https?://([a-zA-Z0-9.-]+)[^\\s]*"), "$1")
            .replace(Regex("[*_`#>]"), " ")
            .replace("ETA:", "estimated arrival time")
            .replace("mph", "miles per hour")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(650)
    }

    fun stopSpeaking() {
        stopSpeakingPulse()
        _isSpeaking.value = false
        _audioLevel.value = 0f
        runCatching { tts?.stop() }
    }

    fun destroy() {
        stopSpeaking()
        runCatching {
            speechRecognizer?.destroy()
            tts?.shutdown()
        }
        speechRecognizer = null
        tts = null
    }
}
