package com.example.data

enum class VoiceEngineType(
    val id: String,
    val displayName: String,
    val shortBadge: String,
    val description: String,
    val defaultEndpoint: String,
    val defaultModel: String
) {
    GROQ_WHISPER(
        id = "groq_whisper",
        displayName = "Groq Whisper (Turbo)",
        shortBadge = "Groq",
        description = "Ultra-low latency Whisper running on Groq LPUs (~200ms)",
        defaultEndpoint = "https://api.groq.com/openai/v1/audio/transcriptions",
        defaultModel = "whisper-large-v3-turbo"
    ),
    SYSTEM_SPEECH(
        id = "system_speech",
        displayName = "Android System Speech",
        shortBadge = "System",
        description = "Uses the device default or installed STT engine (FUTO, Sayboard, Google)",
        defaultEndpoint = "",
        defaultModel = "system"
    ),
    OPENAI_WHISPER(
        id = "openai_whisper",
        displayName = "OpenAI Whisper Cloud",
        shortBadge = "OpenAI",
        description = "Official OpenAI cloud audio transcription API",
        defaultEndpoint = "https://api.openai.com/v1/audio/transcriptions",
        defaultModel = "whisper-1"
    ),
    CUSTOM_WHISPER(
        id = "custom_whisper",
        displayName = "Custom / Self-Hosted Server",
        shortBadge = "Custom",
        description = "Connects to local Whisper.cpp, Ollama, LocalAI, or custom REST endpoint",
        defaultEndpoint = "http://10.0.2.2:8000/v1/audio/transcriptions",
        defaultModel = "whisper-1"
    ),
    DEEPGRAM(
        id = "deepgram",
        displayName = "Deepgram Nova-2",
        shortBadge = "Deepgram",
        description = "Enterprise real-time audio intelligence and speech transcription",
        defaultEndpoint = "https://api.deepgram.com/v1/listen",
        defaultModel = "nova-2"
    ),
    OFFLINE_SIMULATION(
        id = "offline_sim",
        displayName = "Offline Simulation / Demo",
        shortBadge = "Offline",
        description = "Instant voice dictation demo with realistic speech stream & no setup needed",
        defaultEndpoint = "",
        defaultModel = "demo"
    )
}

data class VoiceSnippet(
    val triggerPhrase: String,
    val replacementText: String
)

data class QuickPhrase(
    val id: String,
    val label: String,
    val text: String
)

enum class ToolbarAction(
    val id: String,
    val label: String,
    val hintText: String
) {
    ENGINE("engine", "Engine", "Tap to switch voice engine"),
    LANGUAGE("language", "Language", "Cycle top 3 most-used languages"),
    VOICE("voice", "Voice", "Tap or hold mic to dictate"),
    MUTE("mute", "Mute", "Mute mic without stopping"),
    UNDO("undo", "Undo", "Revert last voice or phrase insert"),
    HISTORY("history", "History", "Insert or swipe-delete past transcripts"),
    PHRASES("phrases", "Phrases", "1-tap saved quick phrases"),
    CLIPBOARD("clipboard", "Clipboard", "Paste recent clipboard items"),
    EMOJI("emoji", "Emoji", "Open emoji picker"),
    SWITCH_IME("ime", "Switch", "Switch system keyboard"),
    SETTINGS("settings", "Settings", "Open keyboard settings panel");

    companion object {
        fun fromId(id: String): ToolbarAction? = entries.firstOrNull { it.id == id }
        val defaultOrder: List<String> = listOf(
            ENGINE.id,
            LANGUAGE.id,
            VOICE.id,
            UNDO.id,
            MUTE.id,
            HISTORY.id,
            PHRASES.id,
            CLIPBOARD.id,
            EMOJI.id,
            SWITCH_IME.id,
            SETTINGS.id
        )
    }
}
