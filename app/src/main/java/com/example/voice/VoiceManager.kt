package com.example.voice

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.example.data.VoiceBoardPreferences
import com.example.data.VoiceEngineType
import com.example.data.db.AppDatabase
import com.example.data.db.TranscriptionEntity
import com.example.data.db.TranscriptionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import android.net.ConnectivityManager
import android.net.NetworkCapabilities

sealed class VoiceStatus {
    object Idle : VoiceStatus()
    data class Listening(
        val engine: VoiceEngineType,
        val isFallback: Boolean = false,
        val fallbackReason: String? = null
    ) : VoiceStatus()
    data class DetectingLanguage(val engine: VoiceEngineType) : VoiceStatus()
    data class Transcribing(
        val engine: VoiceEngineType,
        val isFallback: Boolean = false
    ) : VoiceStatus()
    data class Success(
        val text: String,
        val latencyMs: Long,
        val engine: VoiceEngineType,
        val confidence: Float = 0.92f,
        val detectedLanguage: String? = null,
        val isFallback: Boolean = false
    ) : VoiceStatus()
    data class Error(
        val message: String,
        val isPermissionError: Boolean = false,
        val canFallbackToLocal: Boolean = false
    ) : VoiceStatus()
}

class VoiceManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val preferences = VoiceBoardPreferences.getInstance(context)
    private val audioRecorder = AudioRecorderHelper(context)
    private val cloudClient = CloudWhisperClient()
    private val systemSpeech = SystemSpeechHelper(context)
    private val repository = TranscriptionRepository(
        AppDatabase.getInstance(context).transcriptionDao()
    )

    private val _statusFlow = MutableStateFlow<VoiceStatus>(VoiceStatus.Idle)
    val statusFlow: StateFlow<VoiceStatus> = _statusFlow.asStateFlow()

    private val _liveTextFlow = MutableStateFlow("")
    val liveTextFlow: StateFlow<String> = _liveTextFlow.asStateFlow()

    private val _amplitudeFlow = MutableStateFlow(0f)
    val amplitudeFlow: StateFlow<Float> = _amplitudeFlow.asStateFlow()

    val isMutedFlow: StateFlow<Boolean> = audioRecorder.isMutedFlow
    val dbLevelFlow: StateFlow<Float> = audioRecorder.dbLevelFlow

    private var amplitudeCollectorJob: Job? = null
    private var simulationJob: Job? = null

    val isRecording: Boolean
        get() = _statusFlow.value is VoiceStatus.Listening

    fun hasRecordAudioPermission(): Boolean = audioRecorder.hasRecordPermission()

    fun toggleMute(): Boolean = audioRecorder.toggleMute()

    fun setMuted(muted: Boolean) = audioRecorder.setMuted(muted)

    fun isNetworkAvailable(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (e: Exception) {
            true
        }
    }

    fun startListening(onComplete: (String) -> Unit) {
        if (!hasRecordAudioPermission()) {
            _statusFlow.value = VoiceStatus.Error(
                message = "Microphone permission required. Tap to grant access.",
                isPermissionError = true
            )
            return
        }

        val engine = preferences.getActiveEngine()
        val isCloudEngine = engine == VoiceEngineType.GROQ_WHISPER ||
            engine == VoiceEngineType.OPENAI_WHISPER ||
            engine == VoiceEngineType.CUSTOM_WHISPER ||
            engine == VoiceEngineType.DEEPGRAM

        // Check network connection: if offline and fallback is enabled, use local SpeechRecognizer
        if (isCloudEngine && preferences.isLocalFallbackEnabled() && !isNetworkAvailable()) {
            startLocalSpeechFallback(
                reason = "No network detected — using built-in SpeechRecognizer",
                onComplete = onComplete
            )
            return
        }

        _statusFlow.value = VoiceStatus.Listening(engine)
        _liveTextFlow.value = ""
        _amplitudeFlow.value = 0f

        when (engine) {
            VoiceEngineType.SYSTEM_SPEECH -> {
                startSystemSpeech(engine, isFallback = false, onComplete = onComplete)
            }
            VoiceEngineType.OFFLINE_SIMULATION -> {
                startSimulationSpeech(engine)
            }
            VoiceEngineType.GROQ_WHISPER,
            VoiceEngineType.OPENAI_WHISPER,
            VoiceEngineType.CUSTOM_WHISPER,
            VoiceEngineType.DEEPGRAM -> {
                startAudioRecording(engine)
            }
        }
    }

    fun startLocalSpeechFallback(
        reason: String = "No network connection. Local SpeechRecognizer active.",
        onComplete: (String) -> Unit
    ) {
        if (!hasRecordAudioPermission()) {
            _statusFlow.value = VoiceStatus.Error(
                message = "Microphone permission required. Tap to grant access.",
                isPermissionError = true
            )
            return
        }
        _statusFlow.value = VoiceStatus.Listening(
            engine = VoiceEngineType.SYSTEM_SPEECH,
            isFallback = true,
            fallbackReason = reason
        )
        _liveTextFlow.value = ""
        _amplitudeFlow.value = 0f
        startSystemSpeech(
            engine = VoiceEngineType.SYSTEM_SPEECH,
            isFallback = true,
            onComplete = onComplete
        )
    }

    private fun startAudioRecording(engine: VoiceEngineType) {
        val lowPower = preferences.isLowPowerMode()
        val started = audioRecorder.startRecording(scope, lowPowerMode = lowPower)
        if (!started) {
            _statusFlow.value = VoiceStatus.Error("Failed to initialize microphone audio recorder")
            return
        }

        amplitudeCollectorJob?.cancel()
        amplitudeCollectorJob = scope.launch {
            audioRecorder.amplitudeFlow.collect { amp ->
                _amplitudeFlow.value = amp
            }
        }
    }

    private fun startSystemSpeech(
        engine: VoiceEngineType,
        isFallback: Boolean = false,
        onComplete: (String) -> Unit
    ) {
        amplitudeCollectorJob?.cancel()
        amplitudeCollectorJob = scope.launch {
            systemSpeech.rmsAmplitudeFlow.collect { amp ->
                _amplitudeFlow.value = amp
            }
        }

        val lang = preferences.getLanguage()
        systemSpeech.startListening(
            language = lang,
            preferOffline = isFallback,
            onPartialResult = { partial ->
                _liveTextFlow.value = partial
            },
            onFinalResult = { rawText ->
                scope.launch {
                    val macroProcessed = VoiceMacroProcessor.process(
                        rawText = rawText,
                        enableAutoPunctuation = preferences.isAutoPunctuationEnabled(),
                        snippets = preferences.getVoiceSnippets()
                    )
                    val processed = PostTranscriptionProcessor.process(macroProcessed)
                    handleSuccessfulTranscription(
                        processed = processed,
                        latencyMs = 120L,
                        engine = engine,
                        language = lang,
                        confidence = if (isFallback) 0.89f else 0.94f,
                        isFallback = isFallback,
                        onComplete = onComplete
                    )
                }
            },
            onErrorCallback = { err ->
                _statusFlow.value = VoiceStatus.Error(
                    message = if (isFallback) "Local SpeechRecognizer error: $err" else err,
                    isPermissionError = false,
                    canFallbackToLocal = false
                )
            }
        )
    }

    private fun startSimulationSpeech(engine: VoiceEngineType) {
        val lowPower = preferences.isLowPowerMode()
        audioRecorder.startRecording(scope, lowPowerMode = lowPower)
        amplitudeCollectorJob?.cancel()
        amplitudeCollectorJob = scope.launch {
            audioRecorder.amplitudeFlow.collect { amp ->
                _amplitudeFlow.value = amp
            }
        }

        val demoPhrases = listOf(
            "Hello comma this is VoiceBoard dictation testing period",
            "Third party voice input is running smoothly new line How does this sound question mark",
            "Send meeting notes to my email comma thanks exclamation mark"
        )
        val selectedPhrase = demoPhrases.random()

        simulationJob?.cancel()
        simulationJob = scope.launch {
            val words = selectedPhrase.split(" ")
            val sb = StringBuilder()
            for (word in words) {
                delay(180)
                if (sb.isNotEmpty()) sb.append(" ")
                sb.append(word)
                _liveTextFlow.value = sb.toString()
            }
        }
    }

    fun stopAndTranscribe(onComplete: (String) -> Unit) {
        val currentStatus = _statusFlow.value
        if (currentStatus !is VoiceStatus.Listening) return

        val engine = currentStatus.engine
        amplitudeCollectorJob?.cancel()
        amplitudeCollectorJob = null

        val applyNoiseSuppression = preferences.isAiNoiseSuppressionEnabled()

        when (engine) {
            VoiceEngineType.SYSTEM_SPEECH -> {
                systemSpeech.stopListening()
            }
            VoiceEngineType.OFFLINE_SIMULATION -> {
                simulationJob?.cancel()
                audioRecorder.stopRecording(applyNoiseSuppression = applyNoiseSuppression)
                _statusFlow.value = VoiceStatus.Transcribing(engine)
                scope.launch {
                    delay(260)
                    val rawText = _liveTextFlow.value.ifBlank {
                        "VoiceBoard third party voice typing is active and ready period"
                    }
                    val macroProcessed = VoiceMacroProcessor.process(
                        rawText = rawText,
                        enableAutoPunctuation = preferences.isAutoPunctuationEnabled(),
                        snippets = preferences.getVoiceSnippets()
                    )
                    val processed = PostTranscriptionProcessor.process(macroProcessed)
                    handleSuccessfulTranscription(
                        processed = processed,
                        latencyMs = 240L,
                        engine = engine,
                        language = preferences.getLanguage(),
                        confidence = 0.96f,
                        onComplete = onComplete
                    )
                }
            }
            VoiceEngineType.GROQ_WHISPER,
            VoiceEngineType.OPENAI_WHISPER,
            VoiceEngineType.CUSTOM_WHISPER,
            VoiceEngineType.DEEPGRAM -> {
                val wavBytes = audioRecorder.stopRecording(applyNoiseSuppression = applyNoiseSuppression)
                scope.launch {
                    val configuredLang = preferences.getLanguage()
                    val autoDetect = preferences.isAutoDetectLanguage()
                    val autoPunctuate = preferences.isAutoPunctuationEnabled()
                    val userPrompt = preferences.getSystemPrompt().trim()
                    val effectivePrompt = if (autoPunctuate) {
                        if (userPrompt.isBlank()) "Use proper capitalization and punctuation."
                        else "$userPrompt Use proper capitalization and punctuation."
                    } else {
                        userPrompt
                    }

                    var targetLanguage = configuredLang

                    // Step 1 (Optional): Auto-detect language using the first ~3s of audio
                    if (autoDetect && engine != VoiceEngineType.DEEPGRAM && wavBytes.size > 44) {
                        _statusFlow.value = VoiceStatus.DetectingLanguage(engine)
                        val prefixWav = audioRecorder.extractPrefixWav(wavBytes, seconds = 3.0f)
                        val (endpoint, key, model) = when (engine) {
                            VoiceEngineType.GROQ_WHISPER -> Triple(
                                preferences.getGroqEndpoint(),
                                preferences.getGroqApiKey(),
                                preferences.getGroqModel()
                            )
                            VoiceEngineType.OPENAI_WHISPER -> Triple(
                                preferences.getOpenAiEndpoint(),
                                preferences.getOpenAiApiKey(),
                                preferences.getOpenAiModel()
                            )
                            VoiceEngineType.CUSTOM_WHISPER -> Triple(
                                preferences.getCustomEndpoint(),
                                preferences.getCustomApiKey(),
                                preferences.getCustomModel()
                            )
                            else -> Triple("", "", "")
                        }
                        if (endpoint.isNotBlank()) {
                            val detected = cloudClient.detectLanguage(
                                endpointUrl = endpoint,
                                apiKey = key,
                                model = model,
                                sampleWavBytes = prefixWav
                            )
                            if (!detected.isNullOrBlank()) {
                                targetLanguage = detected
                            }
                        }
                    }

                    _statusFlow.value = VoiceStatus.Transcribing(engine)

                    val result = when (engine) {
                        VoiceEngineType.GROQ_WHISPER -> {
                            cloudClient.transcribeOpenAiCompatible(
                                endpointUrl = preferences.getGroqEndpoint(),
                                apiKey = preferences.getGroqApiKey(),
                                model = preferences.getGroqModel(),
                                language = targetLanguage,
                                prompt = effectivePrompt,
                                wavBytes = wavBytes
                            )
                        }
                        VoiceEngineType.OPENAI_WHISPER -> {
                            cloudClient.transcribeOpenAiCompatible(
                                endpointUrl = preferences.getOpenAiEndpoint(),
                                apiKey = preferences.getOpenAiApiKey(),
                                model = preferences.getOpenAiModel(),
                                language = targetLanguage,
                                prompt = effectivePrompt,
                                wavBytes = wavBytes
                            )
                        }
                        VoiceEngineType.CUSTOM_WHISPER -> {
                            cloudClient.transcribeOpenAiCompatible(
                                endpointUrl = preferences.getCustomEndpoint(),
                                apiKey = preferences.getCustomApiKey(),
                                model = preferences.getCustomModel(),
                                language = targetLanguage,
                                prompt = effectivePrompt,
                                wavBytes = wavBytes
                            )
                        }
                        VoiceEngineType.DEEPGRAM -> {
                            cloudClient.transcribeDeepgram(
                                endpointUrl = preferences.getDeepgramEndpoint(),
                                apiKey = preferences.getDeepgramApiKey(),
                                model = preferences.getDeepgramModel(),
                                language = if (autoDetect) "auto" else targetLanguage,
                                wavBytes = wavBytes
                            )
                        }
                        else -> TranscriptionResult(false, "", 0, "Unknown engine")
                    }

                    if (result.success) {
                        val macroProcessed = VoiceMacroProcessor.process(
                            rawText = result.text,
                            enableAutoPunctuation = autoPunctuate,
                            snippets = preferences.getVoiceSnippets()
                        )
                        val processed = PostTranscriptionProcessor.process(macroProcessed)
                        val resolvedLang = result.detectedLanguage?.takeIf { it.isNotBlank() } ?: targetLanguage
                        handleSuccessfulTranscription(
                            processed = processed,
                            latencyMs = result.latencyMs,
                            engine = engine,
                            language = resolvedLang,
                            confidence = result.confidence,
                            onComplete = onComplete
                        )
                    } else {
                        val canFallback = preferences.isLocalFallbackEnabled()
                        val baseMsg = result.errorMessage ?: "Voice transcription failed"
                        val msg = if (canFallback) {
                            "$baseMsg. Tap Fallback to transcribe with Android SpeechRecognizer."
                        } else {
                            baseMsg
                        }
                        _statusFlow.value = VoiceStatus.Error(
                            message = msg,
                            isPermissionError = false,
                            canFallbackToLocal = canFallback
                        )
                    }
                }
            }
        }
    }

    private suspend fun handleSuccessfulTranscription(
        processed: String,
        latencyMs: Long,
        engine: VoiceEngineType,
        language: String,
        confidence: Float,
        isFallback: Boolean = false,
        onComplete: (String) -> Unit
    ) {
        _liveTextFlow.value = processed

        if (processed.isNotBlank()) {
            val badgeName = if (isFallback) "Fallback" else engine.shortBadge
            // Persist to Room database
            try {
                repository.insert(
                    TranscriptionEntity(
                        text = processed,
                        engineName = badgeName,
                        language = language,
                        confidence = confidence.coerceIn(0f, 1f),
                        latencyMs = latencyMs
                    )
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }

            // Auto-copy to system clipboard if enabled
            if (preferences.isAutoCopyToClipboard()) {
                try {
                    val clipMgr = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipMgr?.setPrimaryClip(ClipData.newPlainText("VoiceBoard Transcription", processed))
                    preferences.addClipboardItem(processed)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        _statusFlow.value = VoiceStatus.Success(
            text = processed,
            latencyMs = latencyMs,
            engine = engine,
            confidence = confidence,
            detectedLanguage = language,
            isFallback = isFallback
        )
        onComplete(processed)
    }

    fun cancelListening() {
        amplitudeCollectorJob?.cancel()
        amplitudeCollectorJob = null
        simulationJob?.cancel()
        simulationJob = null

        audioRecorder.stopRecording(applyNoiseSuppression = false)
        systemSpeech.stopListening()
        _statusFlow.value = VoiceStatus.Idle
        _liveTextFlow.value = ""
        _amplitudeFlow.value = 0f
    }
}
