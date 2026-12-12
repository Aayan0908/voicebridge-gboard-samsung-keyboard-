package com.example.network

import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Url

/**
 * Retrofit interface defining speech-to-text API network calls for OpenAI Whisper,
 * Groq LPU Whisper, Deepgram, and custom self-hosted STT endpoints.
 */
interface WhisperApiService {

    @Multipart
    @POST
    suspend fun transcribeAudio(
        @Url endpointUrl: String,
        @Header("Authorization") authorization: String?,
        @Part file: MultipartBody.Part,
        @Part("model") model: RequestBody,
        @Part("language") language: RequestBody? = null,
        @Part("prompt") prompt: RequestBody? = null,
        @Part("response_format") responseFormat: RequestBody? = null,
        @Part("temperature") temperature: RequestBody? = null
    ): Response<WhisperTranscriptionResponse>

    @POST
    suspend fun transcribeDeepgram(
        @Url endpointUrl: String,
        @Header("Authorization") authorization: String,
        @Header("Content-Type") contentType: String = "audio/wav",
        @Body audioBody: RequestBody
    ): Response<ResponseBody>
}
