package com.example.network

import com.example.voice.TranscriptionResult
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Service class that manages Retrofit configuration and handles network execution
 * for third-party speech-to-text providers (Groq, OpenAI Whisper, Deepgram, and Custom endpoints).
 */
class WhisperRetrofitService {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        })
        .build()

    private val apiService: WhisperApiService = Retrofit.Builder()
        // Base URL is required by Retrofit; individual calls use dynamic @Url
        .baseUrl("https://api.groq.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(WhisperApiService::class.java)

    /**
     * Converts locale tags like "en-US" or "es-ES" into ISO-639-1 codes ("en", "es")
     * expected by OpenAI Whisper and Groq Whisper APIs.
     */
    private fun normalizeWhisperLanguageCode(language: String): String? {
        val trimmed = language.trim()
        if (trimmed.isBlank() || trimmed.equals("auto", ignoreCase = true)) return null
        return trimmed.substringBefore("-").substringBefore("_").lowercase()
    }

    /**
     * Interacts with OpenAI-compatible Whisper endpoints (such as Groq Whisper, OpenAI Whisper,
     * or self-hosted Whisper.cpp servers). Requests `verbose_json` to receive segment confidence
     * metadata and detected language.
     */
    suspend fun transcribeOpenAiCompatible(
        endpointUrl: String,
        apiKey: String,
        model: String,
        language: String,
        prompt: String = "",
        wavBytes: ByteArray
    ): TranscriptionResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()

        if (apiKey.isBlank() && !endpointUrl.contains("10.0.2.2") && !endpointUrl.contains("localhost") && !endpointUrl.contains("192.168")) {
            return@withContext TranscriptionResult(
                success = false,
                text = "",
                latencyMs = 0,
                errorMessage = "API key is required for this voice engine. Configure it in VoiceBoard settings."
            )
        }

        if (wavBytes.isEmpty()) {
            return@withContext TranscriptionResult(
                success = false,
                text = "",
                latencyMs = 0,
                errorMessage = "No audio recorded"
            )
        }

        try {
            val audioRequestBody = wavBytes.toRequestBody("audio/wav".toMediaType())
            val audioPart = MultipartBody.Part.createFormData("file", "audio.wav", audioRequestBody)
            val modelPart = model.ifBlank { "whisper-1" }.toRequestBody("text/plain".toMediaType())
            val responseFormatPart = "verbose_json".toRequestBody("text/plain".toMediaType())

            val normalizedLang = normalizeWhisperLanguageCode(language)
            val languagePart = normalizedLang?.toRequestBody("text/plain".toMediaType())
            val promptPart = if (prompt.isNotBlank()) {
                prompt.trim().toRequestBody("text/plain".toMediaType())
            } else null

            val authHeader = if (apiKey.isNotBlank()) "Bearer $apiKey" else null

            val response = apiService.transcribeAudio(
                endpointUrl = endpointUrl,
                authorization = authHeader,
                file = audioPart,
                model = modelPart,
                language = languagePart,
                prompt = promptPart,
                responseFormat = responseFormatPart
            )

            val latency = System.currentTimeMillis() - startTime

            if (response.isSuccessful) {
                val body = response.body()
                val text = body?.text ?: ""
                val confidence = body?.computeConfidence() ?: 0.90f
                val detectedLang = body?.language
                TranscriptionResult(
                    success = true,
                    text = text,
                    latencyMs = latency,
                    confidence = confidence,
                    detectedLanguage = detectedLang
                )
            } else {
                val errorBodyStr = response.errorBody()?.string() ?: ""
                val errorMessage = try {
                    val json = JSONObject(errorBodyStr)
                    if (json.has("error")) {
                        val errObj = json.optJSONObject("error")
                        errObj?.optString("message") ?: json.optString("error")
                    } else {
                        "HTTP ${response.code()}: $errorBodyStr"
                    }
                } catch (e: Exception) {
                    "HTTP ${response.code()}: ${response.message()}"
                }
                TranscriptionResult(
                    success = false,
                    text = "",
                    latencyMs = latency,
                    errorMessage = errorMessage
                )
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - startTime
            TranscriptionResult(
                success = false,
                text = "",
                latencyMs = latency,
                errorMessage = e.localizedMessage ?: "Network connection failed"
            )
        }
    }

    /**
     * Uses the first few seconds of audio to detect the spoken language via the Whisper API
     * before proceeding with full transcription.
     */
    suspend fun detectLanguage(
        endpointUrl: String,
        apiKey: String,
        model: String,
        sampleWavBytes: ByteArray
    ): String? = withContext(Dispatchers.IO) {
        val result = transcribeOpenAiCompatible(
            endpointUrl = endpointUrl,
            apiKey = apiKey,
            model = model,
            language = "auto",
            prompt = "",
            wavBytes = sampleWavBytes
        )
        if (result.success && !result.detectedLanguage.isNullOrBlank()) {
            result.detectedLanguage
        } else {
            null
        }
    }

    /**
     * Interacts with Deepgram Nova speech transcription API.
     */
    suspend fun transcribeDeepgram(
        endpointUrl: String = "https://api.deepgram.com/v1/listen",
        apiKey: String,
        model: String,
        language: String,
        wavBytes: ByteArray
    ): TranscriptionResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()

        if (apiKey.isBlank()) {
            return@withContext TranscriptionResult(
                success = false,
                text = "",
                latencyMs = 0,
                errorMessage = "Deepgram API key is required. Configure it in VoiceBoard settings."
            )
        }

        try {
            val baseUrl = endpointUrl.trim().ifBlank { "https://api.deepgram.com/v1/listen" }
            val targetModel = model.ifBlank { "nova-2" }
            val normalizedLang = normalizeWhisperLanguageCode(language)
            val langParam = if (normalizedLang != null) "&language=$normalizedLang" else "&detect_language=true"
            val separator = if (baseUrl.contains("?")) "&" else "?"
            val url = "$baseUrl${separator}model=$targetModel&smart_format=true$langParam"

            val audioBody = wavBytes.toRequestBody("audio/wav".toMediaType())
            val authHeader = "Token $apiKey"

            val response = apiService.transcribeDeepgram(
                endpointUrl = url,
                authorization = authHeader,
                audioBody = audioBody
            )

            val latency = System.currentTimeMillis() - startTime

            if (response.isSuccessful) {
                val responseBody = response.body()?.string() ?: ""
                val json = JSONObject(responseBody)
                val channel = json.optJSONObject("results")?.optJSONArray("channels")?.optJSONObject(0)
                val alt = channel?.optJSONArray("alternatives")?.optJSONObject(0)
                val transcript = alt?.optString("transcript", "") ?: ""
                val confidence = alt?.optDouble("confidence", 0.90)?.toFloat()?.coerceIn(0f, 1f) ?: 0.90f
                val detectedLang = channel?.optString("detected_language")?.takeIf { it.isNotBlank() }

                TranscriptionResult(
                    success = true,
                    text = transcript,
                    latencyMs = latency,
                    confidence = confidence,
                    detectedLanguage = detectedLang
                )
            } else {
                val errorBodyStr = response.errorBody()?.string() ?: ""
                TranscriptionResult(
                    success = false,
                    text = "",
                    latencyMs = latency,
                    errorMessage = "Deepgram HTTP ${response.code()}: $errorBodyStr"
                )
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - startTime
            TranscriptionResult(
                success = false,
                text = "",
                latencyMs = latency,
                errorMessage = e.localizedMessage ?: "Failed to connect to Deepgram"
            )
        }
    }
}
