package com.example

import com.example.data.VoiceEngineType
import com.example.data.VoiceSnippet
import com.example.data.db.TranscriptionEntity
import com.example.data.db.TranscriptionRepository
import com.example.network.WhisperRetrofitService
import com.example.network.WhisperSegment
import com.example.network.WhisperTranscriptionResponse
import com.example.voice.AudioPreprocessor
import com.example.voice.PostTranscriptionProcessor
import com.example.voice.VoiceMacroProcessor
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ExampleUnitTest {

    @Test
    fun testVoiceMacroPunctuation() {
        val raw = "hello world period this is a test comma right question mark"
        val processed = VoiceMacroProcessor.process(
            rawText = raw,
            enableAutoPunctuation = true,
            snippets = emptyList()
        )
        assertEquals("Hello world. This is a test, right?", processed)
    }

    @Test
    fun testVoiceMacroTrailingPunctuationAndCleanup() {
        val raw = "this is   a plain sentence"
        val processed = VoiceMacroProcessor.process(
            rawText = raw,
            enableAutoPunctuation = true,
            snippets = emptyList()
        )
        assertEquals("This is a plain sentence.", processed)
    }

    @Test
    fun testVoiceMacroNewLinesAndExclamation() {
        val raw = "heading new line first item new line second item exclamation mark"
        val processed = VoiceMacroProcessor.process(
            rawText = raw,
            enableAutoPunctuation = true,
            snippets = emptyList()
        )
        assertEquals("Heading\nFirst item\nSecond item!", processed)
    }

    @Test
    fun testCustomVoiceSnippets() {
        val snippets = listOf(
            VoiceSnippet("my email", "alex@example.com"),
            VoiceSnippet("my address", "123 Main St")
        )
        val raw = "please send confirmation to my email period"
        val processed = VoiceMacroProcessor.process(
            rawText = raw,
            enableAutoPunctuation = true,
            snippets = snippets
        )
        assertEquals("Please send confirmation to alex@example.com.", processed)
    }

    @Test
    fun testVoiceEngineTypeEnum() {
        val engines = VoiceEngineType.entries
        assertTrue(engines.isNotEmpty())
        assertNotNull(VoiceEngineType.GROQ_WHISPER)
        assertNotNull(VoiceEngineType.OPENAI_WHISPER)
        assertNotNull(VoiceEngineType.SYSTEM_SPEECH)
        assertNotNull(VoiceEngineType.CUSTOM_WHISPER)
        assertNotNull(VoiceEngineType.DEEPGRAM)
        assertNotNull(VoiceEngineType.OFFLINE_SIMULATION)

        assertEquals("whisper-large-v3-turbo", VoiceEngineType.GROQ_WHISPER.defaultModel)
    }

    @Test
    fun testRetrofitWhisperModelsAndConfidence() {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(WhisperTranscriptionResponse::class.java)

        val json = """
            {
              "text": "Hello world from Whisper API",
              "language": "en",
              "duration": 2.4,
              "segments": [
                {"id": 0, "text": "Hello world from Whisper API", "avg_logprob": -0.15, "no_speech_prob": 0.02}
              ]
            }
        """.trimIndent()
        val response = adapter.fromJson(json)

        assertNotNull(response)
        assertEquals("Hello world from Whisper API", response?.text)
        assertEquals("en", response?.language)

        val confidence = response!!.computeConfidence()
        assertTrue("Expected high confidence >= 0.80, got $confidence", confidence >= 0.80f)

        val lowResp = WhisperTranscriptionResponse(
            text = "muffled",
            segments = listOf(WhisperSegment(avgLogprob = -1.6, noSpeechProb = 0.6))
        )
        assertTrue("Expected lower confidence < 0.50", lowResp.computeConfidence() < 0.50f)

        val service = WhisperRetrofitService()
        assertNotNull(service)
    }

    @Test
    fun testAudioPreprocessorNoiseSuppression() {
        // Low-level background hum (DC/quiet) followed by 500 Hz AC speech wave
        val samples = ShortArray(600) { idx ->
            if (idx < 250) {
                40
            } else {
                (8000.0 * kotlin.math.sin(2.0 * Math.PI * 500.0 * (idx - 250) / 16000.0)).toInt().toShort()
            }
        }
        val processed = AudioPreprocessor.processSamples(
            input = samples,
            sampleRate = 16000,
            noiseGateThreshold = 380
        )

        // Quiet floor should be strongly attenuated
        val avgQuiet = processed.slice(80 until 240).map { abs(it.toInt()) }.average()
        // 500 Hz AC speech signal should pass cleanly above 100 Hz high-pass cutoff
        val avgSpeech = processed.drop(350).map { abs(it.toInt()) }.average()

        assertTrue("Expected quiet floor attenuated (< 20), was $avgQuiet", avgQuiet < 20.0)
        assertTrue("Expected speech signal preserved (> 3000), was $avgSpeech", avgSpeech > 3000.0)
    }

    @Test
    fun testTranscriptionExportFormatters() {
        val items = listOf(
            TranscriptionEntity(
                id = 1L,
                text = "Hello, \"VoiceBoard\"!",
                engineName = "Groq",
                language = "en-US",
                confidence = 0.94f,
                latencyMs = 210L,
                timestamp = 1700000000000L
            )
        )
        val csv = TranscriptionRepository.formatAsCsv(items)
        assertTrue(csv.contains("id,timestamp,engine,language,confidence,latency_ms,text"))
        assertTrue(csv.contains("\"Hello, \"\"VoiceBoard\"\"!\""))
        assertTrue(csv.contains("\"Groq\""))

        val txt = TranscriptionRepository.formatAsText(items)
        assertTrue(txt.contains("VoiceBoard Transcription History Export"))
        assertTrue(txt.contains("Confidence: 94%"))
        assertTrue(txt.contains("Hello, \"VoiceBoard\"!"))
    }

    @Test
    fun testPostTranscriptionProcessorRules() {
        val messy = "i think  im going to test the api on monday at 9 am .dont forget( kotlin )and visit https://example.com/api or email alex@example.com."
        val cleaned = PostTranscriptionProcessor.process(messy)

        assertTrue("Expected I capitalized: $cleaned", cleaned.startsWith("I think I'm"))
        assertTrue("Expected API & Monday fixed: $cleaned", cleaned.contains("API on Monday at 9 AM."))
        assertTrue("Expected contraction & sentence casing fixed: $cleaned", cleaned.contains("Don't forget (Kotlin) and"))
        assertTrue("Expected URL preserved: $cleaned", cleaned.contains("https://example.com/api"))
        assertTrue("Expected email preserved: $cleaned", cleaned.contains("alex@example.com."))
    }

    @Test
    fun testVisualConfidenceIndicatorRanges() {
        val highConfidence = 0.94f
        val medConfidence = 0.65f
        val lowConfidence = 0.38f

        fun classifyConfidence(score: Float): String = when {
            score >= 0.80f -> "HIGH"
            score >= 0.50f -> "MEDIUM"
            else -> "LOW"
        }

        assertEquals("HIGH", classifyConfidence(highConfidence))
        assertEquals("MEDIUM", classifyConfidence(medConfidence))
        assertEquals("LOW", classifyConfidence(lowConfidence))
    }

    @Test
    fun testToolbarActionHistoryTab() {
        val historyAction = com.example.data.ToolbarAction.HISTORY
        assertEquals("history", historyAction.id)
        assertEquals("History", historyAction.label)
        assertTrue(com.example.data.ToolbarAction.defaultOrder.contains(historyAction.id))
    }
}
