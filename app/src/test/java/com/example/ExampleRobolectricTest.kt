package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.QuickPhrase
import com.example.data.ToolbarAction
import com.example.data.VoiceBoardPreferences
import com.example.data.VoiceEngineType
import com.example.data.db.AppDatabase
import com.example.data.db.TranscriptionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun testAppNameString() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("VoiceBoard", appName)
    }

    @Test
    fun testVoiceBoardPreferences() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = VoiceBoardPreferences.getInstance(context)

        assertNotNull(prefs.getActiveEngine())
        prefs.setActiveEngine(VoiceEngineType.GROQ_WHISPER)
        assertEquals(VoiceEngineType.GROQ_WHISPER, prefs.getActiveEngine())

        prefs.setGroqApiKey("gsk_test123")
        assertEquals("gsk_test123", prefs.getGroqApiKey())

        prefs.setKeyboardStyle("samsung")
        assertEquals("samsung", prefs.getKeyboardStyle())

        prefs.setKeyboardStyle("gboard")
        assertEquals("gboard", prefs.getKeyboardStyle())

        prefs.setAppThemeMode("dark")
        assertEquals("dark", prefs.getAppThemeMode())

        prefs.setSystemPrompt("Kotlin Compose voice terms")
        assertEquals("Kotlin Compose voice terms", prefs.getSystemPrompt())

        prefs.setAutoCopyToClipboard(true)
        assertTrue(prefs.isAutoCopyToClipboard())

        prefs.setLowPowerMode(true)
        assertTrue(prefs.isLowPowerMode())

        prefs.setAutoDetectLanguage(true)
        assertTrue(prefs.isAutoDetectLanguage())

        prefs.setAiNoiseSuppressionEnabled(false)
        assertFalse(prefs.isAiNoiseSuppressionEnabled())

        prefs.setShortcutHintsEnabled(false)
        assertFalse(prefs.isShortcutHintsEnabled())

        // Local SpeechRecognizer Fallback toggle
        prefs.setLocalFallbackEnabled(false)
        assertFalse(prefs.isLocalFallbackEnabled())
        prefs.setLocalFallbackEnabled(true)
        assertTrue(prefs.isLocalFallbackEnabled())

        // Voice event haptic vibration preferences
        assertTrue(prefs.isHapticRecordingStartEnabled())
        assertTrue(prefs.isHapticRecordingStopEnabled())
        assertTrue(prefs.isHapticTranscriptionSuccessEnabled())

        prefs.setHapticRecordingStartEnabled(false)
        prefs.setHapticRecordingStopEnabled(false)
        prefs.setHapticTranscriptionSuccessEnabled(false)
        assertFalse(prefs.isHapticRecordingStartEnabled())
        assertFalse(prefs.isHapticRecordingStopEnabled())
        assertFalse(prefs.isHapticTranscriptionSuccessEnabled())

        prefs.setHapticRecordingStartEnabled(true)
        prefs.setHapticRecordingStopEnabled(true)
        prefs.setHapticTranscriptionSuccessEnabled(true)
        assertTrue(prefs.hapticRecordingStartFlow.value)
        assertTrue(prefs.hapticRecordingStopFlow.value)
        assertTrue(prefs.hapticTranscriptionSuccessFlow.value)

        val customPhrase = QuickPhrase("qp_custom", "Meeting", "Let's sync at 2 PM.")
        prefs.saveQuickPhrases(listOf(customPhrase))
        assertEquals(1, prefs.getQuickPhrases().size)
        assertEquals("Meeting", prefs.getQuickPhrases().first().label)

        val customOrder = listOf(ToolbarAction.UNDO.id, ToolbarAction.MUTE.id, ToolbarAction.HISTORY.id, "phrase:qp_custom")
        prefs.saveToolbarOrder(customOrder)
        assertEquals(customOrder, prefs.getToolbarOrder())

        // Record language usage to rank top 3 languages
        prefs.setLanguage("ja-JP")
        prefs.setLanguage("ja-JP")
        prefs.setLanguage("de-DE")
        prefs.setLanguage("de-DE")
        prefs.setLanguage("en-US")
        val top3 = prefs.getTopThreeLanguages()
        assertEquals(3, top3.size)
        assertTrue(top3.contains("ja-JP"))
        assertTrue(top3.contains("de-DE"))

        // Cycling moves through top3 without altering rankings
        val cycled1 = prefs.cycleTopLanguage()
        val cycled2 = prefs.cycleTopLanguage()
        assertTrue(top3.contains(cycled1))
        assertTrue(top3.contains(cycled2))
        assertTrue(cycled1 != cycled2)
    }

    @Test
    fun testRoomDatabaseTranscriptionHistory() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.transcriptionDao()

        val id1 = dao.insert(
            TranscriptionEntity(
                text = "Room persistence test",
                engineName = "Groq",
                language = "en-US",
                confidence = 0.89f,
                latencyMs = 185L
            )
        )
        assertTrue(id1 > 0)

        // Insert local fallback transcription
        val id2 = dao.insert(
            TranscriptionEntity(
                text = "Fallback offline transcription",
                engineName = "Fallback",
                language = "en-US",
                confidence = 0.91f,
                latencyMs = 110L
            )
        )
        assertTrue(id2 > 0)

        val all = dao.getAllTranscriptions().first()
        assertEquals(2, all.size)
        assertEquals("Fallback offline transcription", all.first().text)
        assertEquals("Fallback", all.first().engineName)
        assertEquals(0.91f, all.first().confidence, 0.001f)

        dao.deleteById(id1)
        dao.deleteById(id2)
        val afterDelete = dao.getAllTranscriptions().first()
        assertTrue(afterDelete.isEmpty())

        db.close()
    }

    @Test
    fun testMicrophonePermissionSafeHandling() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val recorder = com.example.voice.AudioRecorderHelper(context)

        // Verify recorder checks permission safely without crashing
        val hasPermission = recorder.hasRecordPermission()
        if (!hasPermission) {
            val started = recorder.startRecording(this)
            // When permission is not granted, startRecording must return false safely
            assertFalse(started)
        }
    }

    @Test
    fun testVoiceProviderSelector() {
        val engines = VoiceEngineType.entries
        assertEquals(6, engines.size)
        assertTrue(engines.contains(VoiceEngineType.GROQ_WHISPER))
        assertTrue(engines.contains(VoiceEngineType.OPENAI_WHISPER))
        assertTrue(engines.contains(VoiceEngineType.SYSTEM_SPEECH))
        assertTrue(engines.contains(VoiceEngineType.CUSTOM_WHISPER))
        assertTrue(engines.contains(VoiceEngineType.DEEPGRAM))
        assertTrue(engines.contains(VoiceEngineType.OFFLINE_SIMULATION))

        engines.forEach { engine ->
            val icon = com.example.ui.components.getEngineIcon(engine)
            assertNotNull(icon)
            assertTrue(engine.displayName.isNotBlank())
            assertTrue(engine.shortBadge.isNotBlank())
        }
    }

    @Test
    fun testVoiceRecordButtonPermissionGuard() {
        assertFalse(com.example.ui.components.canStartVoiceRecording(hasMicPermission = false, isBusy = false))
        assertFalse(com.example.ui.components.canStartVoiceRecording(hasMicPermission = true, isBusy = true))
        assertTrue(com.example.ui.components.canStartVoiceRecording(hasMicPermission = true, isBusy = false))
    }

    @Test
    fun testCustomEndpointPersistenceAndValidation() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = VoiceBoardPreferences.getInstance(context)

        // Default endpoints
        assertEquals(VoiceEngineType.GROQ_WHISPER.defaultEndpoint, prefs.getGroqEndpoint())
        assertEquals(VoiceEngineType.OPENAI_WHISPER.defaultEndpoint, prefs.getOpenAiEndpoint())
        assertEquals(VoiceEngineType.DEEPGRAM.defaultEndpoint, prefs.getDeepgramEndpoint())
        assertEquals(VoiceEngineType.CUSTOM_WHISPER.defaultEndpoint, prefs.getCustomEndpoint())

        // Custom overrides (with whitespace trimming)
        prefs.setGroqEndpoint("  https://proxy.example.com/groq/v1/audio/transcriptions  ")
        prefs.setOpenAiEndpoint("https://proxy.example.com/openai/v1/audio/transcriptions")
        prefs.setDeepgramEndpoint("https://proxy.example.com/deepgram/v1/listen")
        prefs.setCustomEndpoint("http://192.168.1.50:8000/v1/audio/transcriptions")

        assertEquals("https://proxy.example.com/groq/v1/audio/transcriptions", prefs.getGroqEndpoint())
        assertEquals("https://proxy.example.com/openai/v1/audio/transcriptions", prefs.getOpenAiEndpoint())
        assertEquals("https://proxy.example.com/deepgram/v1/listen", prefs.getDeepgramEndpoint())
        assertEquals("http://192.168.1.50:8000/v1/audio/transcriptions", prefs.getCustomEndpoint())

        // Blank resets back to default
        prefs.setGroqEndpoint("   ")
        assertEquals(VoiceEngineType.GROQ_WHISPER.defaultEndpoint, prefs.getGroqEndpoint())

        // Validation checks
        assertTrue(com.example.ui.components.isValidEndpointUrl("https://api.groq.com/openai/v1/audio/transcriptions"))
        assertTrue(com.example.ui.components.isValidEndpointUrl("http://localhost:8080/transcribe"))
        assertFalse(com.example.ui.components.isValidEndpointUrl(""))
        assertFalse(com.example.ui.components.isValidEndpointUrl("ftp://example.com/audio"))
        assertFalse(com.example.ui.components.isValidEndpointUrl("https://a"))

        // Selector modes include TABS, DROPDOWN, and RADIO_LIST
        val styles = com.example.ui.components.VoiceProviderSelectorStyle.entries
        assertEquals(3, styles.size)
        assertTrue(styles.contains(com.example.ui.components.VoiceProviderSelectorStyle.TABS))
        assertTrue(styles.contains(com.example.ui.components.VoiceProviderSelectorStyle.DROPDOWN))
        assertTrue(styles.contains(com.example.ui.components.VoiceProviderSelectorStyle.RADIO_LIST))
    }

    @Test
    fun testRoomSearchAndUpdate() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = com.example.data.db.TranscriptionRepository(db.transcriptionDao())

        val id1 = repo.insert(
            TranscriptionEntity(
                text = "Schedule design review on Monday",
                engineName = "Groq",
                language = "en-US",
                confidence = 0.94f,
                latencyMs = 170L,
                timestamp = 1000L
            )
        )
        val id2 = repo.insert(
            TranscriptionEntity(
                text = "Buy espresso beans and oat milk",
                engineName = "Whisper",
                language = "en-US",
                confidence = 0.72f,
                latencyMs = 420L,
                timestamp = 2000L
            )
        )

        // Search by text
        val designMatches = repo.searchTranscriptions("design").first()
        assertEquals(1, designMatches.size)
        assertEquals(id1, designMatches.first().id)

        // Search by engine
        val whisperMatches = repo.searchTranscriptions("Whisper").first()
        assertEquals(1, whisperMatches.size)
        assertEquals(id2, whisperMatches.first().id)

        // Blank search returns all ordered DESC
        val allMatches = repo.searchTranscriptions("   ").first()
        assertEquals(2, allMatches.size)
        assertEquals(id2, allMatches.first().id)

        // Update edited transcription text
        val updated = whisperMatches.first().copy(text = "Buy dark roast espresso beans")
        repo.update(updated)
        val afterUpdate = repo.searchTranscriptions("dark roast").first()
        assertEquals(1, afterUpdate.size)
        assertEquals("Buy dark roast espresso beans", afterUpdate.first().text)

        db.close()
    }
}
