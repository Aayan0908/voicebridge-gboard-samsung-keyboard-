package com.example.voice

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class SpeechEngineInfo(
    val packageName: String,
    val serviceName: String,
    val label: String
)

class SystemSpeechHelper(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _isListeningFlow = MutableStateFlow(false)
    val isListeningFlow: StateFlow<Boolean> = _isListeningFlow.asStateFlow()

    private val _rmsAmplitudeFlow = MutableStateFlow(0f)
    val rmsAmplitudeFlow: StateFlow<Float> = _rmsAmplitudeFlow.asStateFlow()

    private val _partialTextFlow = MutableStateFlow("")
    val partialTextFlow: StateFlow<String> = _partialTextFlow.asStateFlow()

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun getInstalledSpeechEngines(): List<SpeechEngineInfo> {
        val intent = Intent("android.speech.RecognitionService")
        val services: List<ResolveInfo> = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.queryIntentServices(
                intent,
                PackageManager.ResolveInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.queryIntentServices(intent, 0)
        }

        return services.map { resolveInfo ->
            val pkg = resolveInfo.serviceInfo.packageName
            val cls = resolveInfo.serviceInfo.name
            val label = resolveInfo.loadLabel(context.packageManager).toString()
            SpeechEngineInfo(packageName = pkg, serviceName = cls, label = label)
        }
    }

    fun startListening(
        language: String = "en-US",
        preferOffline: Boolean = false,
        selectedEnginePkg: String? = null,
        onPartialResult: (String) -> Unit = {},
        onFinalResult: (String) -> Unit = {},
        onErrorCallback: (String) -> Unit = {}
    ) {
        mainHandler.post {
            stopListening()

            try {
                speechRecognizer = if (!selectedEnginePkg.isNullOrBlank()) {
                    val comp = ComponentName(selectedEnginePkg, "")
                    SpeechRecognizer.createSpeechRecognizer(context, comp)
                } else {
                    SpeechRecognizer.createSpeechRecognizer(context)
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE,
                        if (language.isNotBlank() && language != "auto") language else Locale.getDefault().toLanguageTag()
                    )
                    if (preferOffline) {
                        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                    }
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                }

                speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListeningFlow.value = true
                        _partialTextFlow.value = ""
                    }

                    override fun onBeginningOfSpeech() {
                        _isListeningFlow.value = true
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        // Normalize -2dB to 10dB to 0..1f
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        _rmsAmplitudeFlow.value = normalized
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _isListeningFlow.value = false
                        _rmsAmplitudeFlow.value = 0f
                    }

                    override fun onError(error: Int) {
                        _isListeningFlow.value = false
                        _rmsAmplitudeFlow.value = 0f
                        val errorMsg = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                            SpeechRecognizer.ERROR_CLIENT -> "Client side error"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Missing RECORD_AUDIO permission"
                            SpeechRecognizer.ERROR_NETWORK -> "Network connection error"
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network operation timed out"
                            SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized"
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognition service is busy"
                            SpeechRecognizer.ERROR_SERVER -> "Server error"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input detected"
                            else -> "Recognition error #$error"
                        }
                        onErrorCallback(errorMsg)
                    }

                    override fun onResults(results: Bundle?) {
                        _isListeningFlow.value = false
                        _rmsAmplitudeFlow.value = 0f
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull() ?: ""
                        _partialTextFlow.value = text
                        onFinalResult(text)
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull() ?: ""
                        _partialTextFlow.value = text
                        onPartialResult(text)
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                speechRecognizer?.startListening(intent)
                _isListeningFlow.value = true
            } catch (e: Exception) {
                _isListeningFlow.value = false
                onErrorCallback(e.localizedMessage ?: "Failed to start speech recognizer")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.destroy()
            } catch (e: Exception) {
                e.printStackTrace()
            }
            speechRecognizer = null
            _isListeningFlow.value = false
            _rmsAmplitudeFlow.value = 0f
        }
    }
}
