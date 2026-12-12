package com.example.voice

import com.example.network.WhisperRetrofitService

data class TranscriptionResult(
    val success: Boolean,
    val text: String,
    val latencyMs: Long,
    val errorMessage: String? = null,
    val confidence: Float = 0.92f,
    val detectedLanguage: String? = null
)

/**
 * Cloud Whisper client backed by the Retrofit WhisperApiService.
 */
class CloudWhisperClient {

    private val retrofitService = WhisperRetrofitService()

    suspend fun transcribeOpenAiCompatible(
        endpointUrl: String,
        apiKey: String,
        model: String,
        language: String,
        prompt: String = "",
        wavBytes: ByteArray
    ): TranscriptionResult {
        return retrofitService.transcribeOpenAiCompatible(
            endpointUrl = endpointUrl,
            apiKey = apiKey,
            model = model,
            language = language,
            prompt = prompt,
            wavBytes = wavBytes
        )
    }

    suspend fun detectLanguage(
        endpointUrl: String,
        apiKey: String,
        model: String,
        sampleWavBytes: ByteArray
    ): String? {
        return retrofitService.detectLanguage(
            endpointUrl = endpointUrl,
            apiKey = apiKey,
            model = model,
            sampleWavBytes = sampleWavBytes
        )
    }

    suspend fun transcribeDeepgram(
        endpointUrl: String = "https://api.deepgram.com/v1/listen",
        apiKey: String,
        model: String,
        language: String,
        wavBytes: ByteArray
    ): TranscriptionResult {
        return retrofitService.transcribeDeepgram(
            endpointUrl = endpointUrl,
            apiKey = apiKey,
            model = model,
            language = language,
            wavBytes = wavBytes
        )
    }
}
