package com.example.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlin.math.exp

@JsonClass(generateAdapter = true)
data class WhisperTranscriptionResponse(
    @Json(name = "text") val text: String = "",
    @Json(name = "language") val language: String? = null,
    @Json(name = "duration") val duration: Double? = null,
    @Json(name = "segments") val segments: List<WhisperSegment>? = null,
    @Json(name = "error") val error: WhisperApiError? = null
) {
    /**
     * Derives a 0f..1f confidence score from Whisper/Groq segment metadata
     * (`avg_logprob` and `no_speech_prob`). Falls back to 0.92f if no segment metadata is returned.
     */
    fun computeConfidence(): Float {
        val segs = segments
        if (segs.isNullOrEmpty()) {
            return if (text.isNotBlank()) 0.90f else 0.0f
        }
        var totalScore = 0.0
        var count = 0
        for (seg in segs) {
            val logProb = seg.avgLogprob
            val noSpeech = seg.noSpeechProb ?: 0.0
            if (logProb != null) {
                val prob = exp(logProb).coerceIn(0.0, 1.0)
                val speechFactor = (1.0 - noSpeech).coerceIn(0.1, 1.0)
                totalScore += (prob * 0.75 + speechFactor * 0.25)
                count++
            }
        }
        return if (count > 0) {
            (totalScore / count).toFloat().coerceIn(0.05f, 0.99f)
        } else {
            if (text.isNotBlank()) 0.90f else 0.0f
        }
    }
}

@JsonClass(generateAdapter = true)
data class WhisperSegment(
    @Json(name = "id") val id: Int? = null,
    @Json(name = "text") val text: String? = null,
    @Json(name = "avg_logprob") val avgLogprob: Double? = null,
    @Json(name = "no_speech_prob") val noSpeechProb: Double? = null
)

@JsonClass(generateAdapter = true)
data class WhisperApiError(
    @Json(name = "message") val message: String? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "code") val code: String? = null
)
