package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class VoiceBoardPreferences private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("voiceboard_prefs", Context.MODE_PRIVATE)

    private val _activeEngineFlow = MutableStateFlow(loadActiveEngine())
    val activeEngineFlow: StateFlow<VoiceEngineType> = _activeEngineFlow.asStateFlow()

    private val _appThemeModeFlow = MutableStateFlow(getAppThemeMode())
    val appThemeModeFlow: StateFlow<String> = _appThemeModeFlow.asStateFlow()

    private val _themeFlow = MutableStateFlow(getKeyboardTheme())
    val themeFlow: StateFlow<String> = _themeFlow.asStateFlow()

    private val _keyboardStyleFlow = MutableStateFlow(getKeyboardStyle())
    val keyboardStyleFlow: StateFlow<String> = _keyboardStyleFlow.asStateFlow()

    private val _keyBordersFlow = MutableStateFlow(isShowKeyBorders())
    val keyBordersFlow: StateFlow<Boolean> = _keyBordersFlow.asStateFlow()

    private val _numberRowFlow = MutableStateFlow(isShowNumberRow())
    val numberRowFlow: StateFlow<Boolean> = _numberRowFlow.asStateFlow()

    private val _languageFlow = MutableStateFlow(getLanguage())
    val languageFlow: StateFlow<String> = _languageFlow.asStateFlow()

    private val _topLanguagesFlow = MutableStateFlow(loadTopThreeLanguages())
    val topLanguagesFlow: StateFlow<List<String>> = _topLanguagesFlow.asStateFlow()

    private val _autoPunctuationFlow = MutableStateFlow(isAutoPunctuationEnabled())
    val autoPunctuationFlow: StateFlow<Boolean> = _autoPunctuationFlow.asStateFlow()

    private val _autoCopyToClipboardFlow = MutableStateFlow(isAutoCopyToClipboard())
    val autoCopyToClipboardFlow: StateFlow<Boolean> = _autoCopyToClipboardFlow.asStateFlow()

    private val _systemPromptFlow = MutableStateFlow(getSystemPrompt())
    val systemPromptFlow: StateFlow<String> = _systemPromptFlow.asStateFlow()

    private val _lowPowerModeFlow = MutableStateFlow(isLowPowerMode())
    val lowPowerModeFlow: StateFlow<Boolean> = _lowPowerModeFlow.asStateFlow()

    private val _autoDetectLanguageFlow = MutableStateFlow(isAutoDetectLanguage())
    val autoDetectLanguageFlow: StateFlow<Boolean> = _autoDetectLanguageFlow.asStateFlow()

    private val _aiNoiseSuppressionFlow = MutableStateFlow(isAiNoiseSuppressionEnabled())
    val aiNoiseSuppressionFlow: StateFlow<Boolean> = _aiNoiseSuppressionFlow.asStateFlow()

    private val _shortcutHintsEnabledFlow = MutableStateFlow(isShortcutHintsEnabled())
    val shortcutHintsEnabledFlow: StateFlow<Boolean> = _shortcutHintsEnabledFlow.asStateFlow()

    private val _localFallbackFlow = MutableStateFlow(isLocalFallbackEnabled())
    val localFallbackFlow: StateFlow<Boolean> = _localFallbackFlow.asStateFlow()

    private val _snippetsFlow = MutableStateFlow(getVoiceSnippets())
    val snippetsFlow: StateFlow<List<VoiceSnippet>> = _snippetsFlow.asStateFlow()

    private val _quickPhrasesFlow = MutableStateFlow(getQuickPhrases())
    val quickPhrasesFlow: StateFlow<List<QuickPhrase>> = _quickPhrasesFlow.asStateFlow()

    private val _toolbarOrderFlow = MutableStateFlow(getToolbarOrder())
    val toolbarOrderFlow: StateFlow<List<String>> = _toolbarOrderFlow.asStateFlow()

    private val _clipboardFlow = MutableStateFlow(getClipboardHistory())
    val clipboardFlow: StateFlow<List<String>> = _clipboardFlow.asStateFlow()

    private val _vibrateEnabledFlow = MutableStateFlow(isVibrateEnabled())
    val vibrateEnabledFlow: StateFlow<Boolean> = _vibrateEnabledFlow.asStateFlow()

    private val _vibrationStrengthFlow = MutableStateFlow(getVibrationStrength())
    val vibrationStrengthFlow: StateFlow<Int> = _vibrationStrengthFlow.asStateFlow()

    private val _hapticRecordingStartFlow = MutableStateFlow(isHapticRecordingStartEnabled())
    val hapticRecordingStartFlow: StateFlow<Boolean> = _hapticRecordingStartFlow.asStateFlow()

    private val _hapticRecordingStopFlow = MutableStateFlow(isHapticRecordingStopEnabled())
    val hapticRecordingStopFlow: StateFlow<Boolean> = _hapticRecordingStopFlow.asStateFlow()

    private val _hapticTranscriptionSuccessFlow = MutableStateFlow(isHapticTranscriptionSuccessEnabled())
    val hapticTranscriptionSuccessFlow: StateFlow<Boolean> = _hapticTranscriptionSuccessFlow.asStateFlow()

    // Active Voice Engine
    private fun loadActiveEngine(): VoiceEngineType {
        val id = prefs.getString(KEY_ACTIVE_ENGINE, VoiceEngineType.OFFLINE_SIMULATION.id)
        return VoiceEngineType.entries.firstOrNull { it.id == id } ?: VoiceEngineType.OFFLINE_SIMULATION
    }

    fun getActiveEngine(): VoiceEngineType = _activeEngineFlow.value

    fun setActiveEngine(engine: VoiceEngineType) {
        prefs.edit().putString(KEY_ACTIVE_ENGINE, engine.id).apply()
        _activeEngineFlow.value = engine
    }

    // Groq Whisper
    fun getGroqApiKey(): String = prefs.getString(KEY_GROQ_API_KEY, "") ?: ""
    fun setGroqApiKey(key: String) = prefs.edit().putString(KEY_GROQ_API_KEY, key.trim()).apply()

    fun getGroqEndpoint(): String =
        prefs.getString(KEY_GROQ_ENDPOINT, VoiceEngineType.GROQ_WHISPER.defaultEndpoint)
            ?.takeIf { it.isNotBlank() } ?: VoiceEngineType.GROQ_WHISPER.defaultEndpoint
    fun setGroqEndpoint(url: String) = prefs.edit().putString(KEY_GROQ_ENDPOINT, url.trim()).apply()

    fun getGroqModel(): String =
        prefs.getString(KEY_GROQ_MODEL, VoiceEngineType.GROQ_WHISPER.defaultModel)
            ?: VoiceEngineType.GROQ_WHISPER.defaultModel
    fun setGroqModel(model: String) = prefs.edit().putString(KEY_GROQ_MODEL, model.trim()).apply()

    // OpenAI Whisper
    fun getOpenAiApiKey(): String = prefs.getString(KEY_OPENAI_API_KEY, "") ?: ""
    fun setOpenAiApiKey(key: String) = prefs.edit().putString(KEY_OPENAI_API_KEY, key.trim()).apply()

    fun getOpenAiEndpoint(): String =
        prefs.getString(KEY_OPENAI_ENDPOINT, VoiceEngineType.OPENAI_WHISPER.defaultEndpoint)
            ?.takeIf { it.isNotBlank() } ?: VoiceEngineType.OPENAI_WHISPER.defaultEndpoint
    fun setOpenAiEndpoint(url: String) = prefs.edit().putString(KEY_OPENAI_ENDPOINT, url.trim()).apply()

    fun getOpenAiModel(): String =
        prefs.getString(KEY_OPENAI_MODEL, VoiceEngineType.OPENAI_WHISPER.defaultModel)
            ?: VoiceEngineType.OPENAI_WHISPER.defaultModel
    fun setOpenAiModel(model: String) = prefs.edit().putString(KEY_OPENAI_MODEL, model.trim()).apply()

    // Custom Server
    fun getCustomEndpoint(): String =
        prefs.getString(KEY_CUSTOM_ENDPOINT, VoiceEngineType.CUSTOM_WHISPER.defaultEndpoint)
            ?: VoiceEngineType.CUSTOM_WHISPER.defaultEndpoint
    fun setCustomEndpoint(url: String) = prefs.edit().putString(KEY_CUSTOM_ENDPOINT, url.trim()).apply()

    fun getCustomApiKey(): String = prefs.getString(KEY_CUSTOM_API_KEY, "") ?: ""
    fun setCustomApiKey(key: String) = prefs.edit().putString(KEY_CUSTOM_API_KEY, key.trim()).apply()

    fun getCustomModel(): String =
        prefs.getString(KEY_CUSTOM_MODEL, VoiceEngineType.CUSTOM_WHISPER.defaultModel)
            ?: VoiceEngineType.CUSTOM_WHISPER.defaultModel
    fun setCustomModel(model: String) = prefs.edit().putString(KEY_CUSTOM_MODEL, model.trim()).apply()

    // Deepgram
    fun getDeepgramApiKey(): String = prefs.getString(KEY_DEEPGRAM_API_KEY, "") ?: ""
    fun setDeepgramApiKey(key: String) = prefs.edit().putString(KEY_DEEPGRAM_API_KEY, key.trim()).apply()

    fun getDeepgramEndpoint(): String =
        prefs.getString(KEY_DEEPGRAM_ENDPOINT, VoiceEngineType.DEEPGRAM.defaultEndpoint)
            ?.takeIf { it.isNotBlank() } ?: VoiceEngineType.DEEPGRAM.defaultEndpoint
    fun setDeepgramEndpoint(url: String) = prefs.edit().putString(KEY_DEEPGRAM_ENDPOINT, url.trim()).apply()

    fun getDeepgramModel(): String =
        prefs.getString(KEY_DEEPGRAM_MODEL, VoiceEngineType.DEEPGRAM.defaultModel)
            ?: VoiceEngineType.DEEPGRAM.defaultModel
    fun setDeepgramModel(model: String) = prefs.edit().putString(KEY_DEEPGRAM_MODEL, model.trim()).apply()

    // Language (e.g., "en-US", "es-ES", "auto") & Top-3 Most-Used Tracking
    fun getLanguage(): String = prefs.getString(KEY_LANGUAGE, "en-US") ?: "en-US"

    fun setLanguage(lang: String, recordUsage: Boolean = true) {
        val trimmed = lang.trim().ifBlank { "en-US" }
        prefs.edit().putString(KEY_LANGUAGE, trimmed).apply()
        _languageFlow.value = trimmed
        if (recordUsage && !trimmed.equals("auto", ignoreCase = true)) {
            incrementLanguageUsage(trimmed)
        }
    }

    private fun incrementLanguageUsage(lang: String) {
        val counts = loadLanguageCounts().toMutableMap()
        counts[lang] = (counts[lang] ?: 0) + 1
        val obj = JSONObject()
        counts.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(KEY_LANGUAGE_COUNTS, obj.toString()).apply()
        _topLanguagesFlow.value = computeTopThree(counts)
    }

    private fun loadLanguageCounts(): Map<String, Int> {
        val json = prefs.getString(KEY_LANGUAGE_COUNTS, null) ?: return emptyMap()
        return try {
            val obj = JSONObject(json)
            val map = mutableMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = obj.optInt(key, 0)
            }
            map
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun loadTopThreeLanguages(): List<String> = computeTopThree(loadLanguageCounts())

    private fun computeTopThree(counts: Map<String, Int>): List<String> {
        val sorted = counts.entries
            .filter { it.key.isNotBlank() && !it.key.equals("auto", ignoreCase = true) }
            .sortedByDescending { it.value }
            .map { it.key }
            .toMutableList()
        val defaults = listOf("en-US", "es-ES", "fr-FR")
        for (def in defaults) {
            if (sorted.size >= 3) break
            if (!sorted.contains(def)) {
                sorted.add(def)
            }
        }
        return sorted.take(3)
    }

    fun getTopThreeLanguages(): List<String> = _topLanguagesFlow.value

    fun cycleTopLanguage(): String {
        val top3 = getTopThreeLanguages()
        val current = getLanguage()
        val idx = top3.indexOf(current)
        val next = if (idx >= 0) top3[(idx + 1) % top3.size] else top3.first()
        setLanguage(next, recordUsage = false)
        return next
    }

    // Auto Punctuation
    fun isAutoPunctuationEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_PUNCTUATION, true)
    fun setAutoPunctuationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_PUNCTUATION, enabled).apply()
        _autoPunctuationFlow.value = enabled
    }

    // Auto Copy to Clipboard
    fun isAutoCopyToClipboard(): Boolean = prefs.getBoolean(KEY_AUTO_COPY_CLIPBOARD, false)
    fun setAutoCopyToClipboard(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_COPY_CLIPBOARD, enabled).apply()
        _autoCopyToClipboardFlow.value = enabled
    }

    // System Prompt for Whisper / Groq
    fun getSystemPrompt(): String = prefs.getString(KEY_SYSTEM_PROMPT, "") ?: ""
    fun setSystemPrompt(prompt: String) {
        prefs.edit().putString(KEY_SYSTEM_PROMPT, prompt).apply()
        _systemPromptFlow.value = prompt
    }

    // Low Power Mode
    fun isLowPowerMode(): Boolean = prefs.getBoolean(KEY_LOW_POWER_MODE, false)
    fun setLowPowerMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOW_POWER_MODE, enabled).apply()
        _lowPowerModeFlow.value = enabled
    }

    // Auto Detect Language
    fun isAutoDetectLanguage(): Boolean = prefs.getBoolean(KEY_AUTO_DETECT_LANGUAGE, false)
    fun setAutoDetectLanguage(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_DETECT_LANGUAGE, enabled).apply()
        _autoDetectLanguageFlow.value = enabled
    }

    // AI Noise Suppression
    fun isAiNoiseSuppressionEnabled(): Boolean = prefs.getBoolean(KEY_AI_NOISE_SUPPRESSION, true)
    fun setAiNoiseSuppressionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AI_NOISE_SUPPRESSION, enabled).apply()
        _aiNoiseSuppressionFlow.value = enabled
    }

    // Keyboard Shortcut Hints
    fun isShortcutHintsEnabled(): Boolean = prefs.getBoolean(KEY_SHORTCUT_HINTS, true)
    fun setShortcutHintsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHORTCUT_HINTS, enabled).apply()
        _shortcutHintsEnabledFlow.value = enabled
    }

    // Local SpeechRecognizer Fallback
    fun isLocalFallbackEnabled(): Boolean = prefs.getBoolean(KEY_LOCAL_FALLBACK, true)
    fun setLocalFallbackEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOCAL_FALLBACK, enabled).apply()
        _localFallbackFlow.value = enabled
    }

    // Continuous Dictation
    fun isContinuousListening(): Boolean = prefs.getBoolean(KEY_CONTINUOUS_DICTATION, false)
    fun setContinuousListening(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_CONTINUOUS_DICTATION, enabled).apply()

    // Haptics & Sound
    fun isVibrateEnabled(): Boolean = prefs.getBoolean(KEY_VIBRATE, true)
    fun setVibrateEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VIBRATE, enabled).apply()
        _vibrateEnabledFlow.value = enabled
    }

    fun getVibrationStrength(): Int = prefs.getInt(KEY_VIBRATION_STRENGTH, 25)
    fun setVibrationStrength(strength: Int) {
        prefs.edit().putInt(KEY_VIBRATION_STRENGTH, strength).apply()
        _vibrationStrengthFlow.value = strength
    }

    fun isHapticRecordingStartEnabled(): Boolean = prefs.getBoolean(KEY_HAPTIC_RECORDING_START, true)
    fun setHapticRecordingStartEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC_RECORDING_START, enabled).apply()
        _hapticRecordingStartFlow.value = enabled
    }

    fun isHapticRecordingStopEnabled(): Boolean = prefs.getBoolean(KEY_HAPTIC_RECORDING_STOP, true)
    fun setHapticRecordingStopEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC_RECORDING_STOP, enabled).apply()
        _hapticRecordingStopFlow.value = enabled
    }

    fun isHapticTranscriptionSuccessEnabled(): Boolean = prefs.getBoolean(KEY_HAPTIC_TRANSCRIPTION_SUCCESS, true)
    fun setHapticTranscriptionSuccessEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC_TRANSCRIPTION_SUCCESS, enabled).apply()
        _hapticTranscriptionSuccessFlow.value = enabled
    }

    fun isSoundEnabled(): Boolean = prefs.getBoolean(KEY_SOUND, false)
    fun setSoundEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SOUND, enabled).apply()

    // App & Keyboard Light/Dark Theme Mode ("system", "light", "dark")
    fun getAppThemeMode(): String = prefs.getString(KEY_APP_THEME_MODE, "system") ?: "system"
    fun setAppThemeMode(mode: String) {
        prefs.edit().putString(KEY_APP_THEME_MODE, mode).apply()
        _appThemeModeFlow.value = mode
        // Also keep keyboard palette aligned if user explicitly chooses light or dark
        when (mode) {
            "light" -> if (getKeyboardTheme() in listOf("charcoal", "amoled", "samsung_dark")) setKeyboardTheme("light")
            "dark" -> if (getKeyboardTheme() in listOf("light", "samsung_light")) setKeyboardTheme("charcoal")
        }
    }

    // Appearance
    fun isShowNumberRow(): Boolean = prefs.getBoolean(KEY_NUMBER_ROW, true)
    fun setShowNumberRow(show: Boolean) {
        prefs.edit().putBoolean(KEY_NUMBER_ROW, show).apply()
        _numberRowFlow.value = show
    }

    fun isShowKeyBorders(): Boolean = prefs.getBoolean(KEY_KEY_BORDERS, true)
    fun setShowKeyBorders(show: Boolean) {
        prefs.edit().putBoolean(KEY_KEY_BORDERS, show).apply()
        _keyBordersFlow.value = show
    }

    fun getKeyboardTheme(): String = prefs.getString(KEY_THEME, "dynamic") ?: "dynamic"
    fun setKeyboardTheme(theme: String) {
        prefs.edit().putString(KEY_THEME, theme).apply()
        _themeFlow.value = theme
    }

    fun getKeyboardStyle(): String = prefs.getString(KEY_KEYBOARD_STYLE, "gboard") ?: "gboard"
    fun setKeyboardStyle(style: String) {
        prefs.edit().putString(KEY_KEYBOARD_STYLE, style).apply()
        _keyboardStyleFlow.value = style
    }

    // Voice Snippets
    fun getVoiceSnippets(): List<VoiceSnippet> {
        val json = prefs.getString(KEY_SNIPPETS, null) ?: return defaultSnippets()
        return try {
            val array = JSONArray(json)
            val list = mutableListOf<VoiceSnippet>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    VoiceSnippet(
                        triggerPhrase = obj.getString("trigger"),
                        replacementText = obj.getString("replacement")
                    )
                )
            }
            list
        } catch (e: Exception) {
            defaultSnippets()
        }
    }

    fun saveVoiceSnippets(snippets: List<VoiceSnippet>) {
        val array = JSONArray()
        for (snippet in snippets) {
            val obj = JSONObject()
            obj.put("trigger", snippet.triggerPhrase)
            obj.put("replacement", snippet.replacementText)
            array.put(obj)
        }
        prefs.edit().putString(KEY_SNIPPETS, array.toString()).apply()
        _snippetsFlow.value = snippets
    }

    private fun defaultSnippets(): List<VoiceSnippet> = listOf(
        VoiceSnippet("my email", "hello@example.com"),
        VoiceSnippet("my address", "123 Innovation Way, Suite 400"),
        VoiceSnippet("signature", "Best regards,\nVoiceBoard User")
    )

    // Quick Phrases (1-tap keyboard templates)
    fun getQuickPhrases(): List<QuickPhrase> {
        val json = prefs.getString(KEY_QUICK_PHRASES, null) ?: return defaultQuickPhrases()
        return try {
            val array = JSONArray(json)
            val list = mutableListOf<QuickPhrase>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    QuickPhrase(
                        id = obj.getString("id"),
                        label = obj.getString("label"),
                        text = obj.getString("text")
                    )
                )
            }
            list
        } catch (e: Exception) {
            defaultQuickPhrases()
        }
    }

    fun saveQuickPhrases(phrases: List<QuickPhrase>) {
        val array = JSONArray()
        for (p in phrases) {
            val obj = JSONObject()
            obj.put("id", p.id)
            obj.put("label", p.label)
            obj.put("text", p.text)
            array.put(obj)
        }
        prefs.edit().putString(KEY_QUICK_PHRASES, array.toString()).apply()
        _quickPhrasesFlow.value = phrases
    }

    private fun defaultQuickPhrases(): List<QuickPhrase> = listOf(
        QuickPhrase("qp_omw", "On my way", "On my way! Be there in a few minutes."),
        QuickPhrase("qp_thanks", "Thanks!", "Thank you so much for your help!"),
        QuickPhrase("qp_call", "Call later", "Can I call you back shortly?")
    )

    // Reorderable Toolbar Actions (e.g., ["engine", "voice", "undo", "mute", "phrase:qp_omw", ...])
    fun getToolbarOrder(): List<String> {
        val json = prefs.getString(KEY_TOOLBAR_ORDER, null) ?: return ToolbarAction.defaultOrder
        return try {
            val array = JSONArray(json)
            val list = mutableListOf<String>()
            for (i in 0 until array.length()) {
                list.add(array.getString(i))
            }
            if (list.isEmpty()) ToolbarAction.defaultOrder else list
        } catch (e: Exception) {
            ToolbarAction.defaultOrder
        }
    }

    fun saveToolbarOrder(order: List<String>) {
        val array = JSONArray()
        order.forEach { array.put(it) }
        prefs.edit().putString(KEY_TOOLBAR_ORDER, array.toString()).apply()
        _toolbarOrderFlow.value = order
    }

    // Clipboard History
    fun getClipboardHistory(): List<String> {
        val json = prefs.getString(KEY_CLIPBOARD, null) ?: return emptyList()
        return try {
            val array = JSONArray(json)
            val list = mutableListOf<String>()
            for (i in 0 until array.length()) {
                list.add(array.getString(i))
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun addClipboardItem(text: String) {
        if (text.isBlank()) return
        val current = getClipboardHistory().toMutableList()
        current.remove(text)
        current.add(0, text)
        if (current.size > 20) {
            current.removeAt(current.size - 1)
        }
        val array = JSONArray()
        current.forEach { array.put(it) }
        prefs.edit().putString(KEY_CLIPBOARD, array.toString()).apply()
        _clipboardFlow.value = current
    }

    fun clearClipboard() {
        prefs.edit().remove(KEY_CLIPBOARD).apply()
        _clipboardFlow.value = emptyList()
    }

    companion object {
        private const val KEY_ACTIVE_ENGINE = "active_engine"
        private const val KEY_GROQ_API_KEY = "groq_api_key"
        private const val KEY_GROQ_ENDPOINT = "groq_endpoint"
        private const val KEY_GROQ_MODEL = "groq_model"
        private const val KEY_OPENAI_API_KEY = "openai_api_key"
        private const val KEY_OPENAI_ENDPOINT = "openai_endpoint"
        private const val KEY_OPENAI_MODEL = "openai_model"
        private const val KEY_CUSTOM_ENDPOINT = "custom_endpoint"
        private const val KEY_CUSTOM_API_KEY = "custom_api_key"
        private const val KEY_CUSTOM_MODEL = "custom_model"
        private const val KEY_DEEPGRAM_API_KEY = "deepgram_api_key"
        private const val KEY_DEEPGRAM_ENDPOINT = "deepgram_endpoint"
        private const val KEY_DEEPGRAM_MODEL = "deepgram_model"
        private const val KEY_LANGUAGE = "speech_language"
        private const val KEY_LANGUAGE_COUNTS = "language_usage_counts"
        private const val KEY_AUTO_PUNCTUATION = "auto_punctuation"
        private const val KEY_AUTO_COPY_CLIPBOARD = "auto_copy_clipboard"
        private const val KEY_SYSTEM_PROMPT = "system_prompt"
        private const val KEY_LOW_POWER_MODE = "low_power_mode"
        private const val KEY_AUTO_DETECT_LANGUAGE = "auto_detect_language"
        private const val KEY_AI_NOISE_SUPPRESSION = "ai_noise_suppression"
        private const val KEY_SHORTCUT_HINTS = "shortcut_hints_enabled"
        private const val KEY_LOCAL_FALLBACK = "local_fallback_enabled"
        private const val KEY_CONTINUOUS_DICTATION = "continuous_dictation"
        private const val KEY_VIBRATE = "vibrate_keys"
        private const val KEY_VIBRATION_STRENGTH = "vibration_strength"
        private const val KEY_HAPTIC_RECORDING_START = "haptic_recording_start"
        private const val KEY_HAPTIC_RECORDING_STOP = "haptic_recording_stop"
        private const val KEY_HAPTIC_TRANSCRIPTION_SUCCESS = "haptic_transcription_success"
        private const val KEY_SOUND = "sound_keys"
        private const val KEY_APP_THEME_MODE = "app_theme_mode"
        private const val KEY_NUMBER_ROW = "show_number_row"
        private const val KEY_KEY_BORDERS = "show_key_borders"
        private const val KEY_THEME = "keyboard_theme"
        private const val KEY_KEYBOARD_STYLE = "keyboard_style"
        private const val KEY_SNIPPETS = "voice_snippets"
        private const val KEY_QUICK_PHRASES = "quick_phrases"
        private const val KEY_TOOLBAR_ORDER = "toolbar_order"
        private const val KEY_CLIPBOARD = "clipboard_history"

        @Volatile
        private var INSTANCE: VoiceBoardPreferences? = null

        fun getInstance(context: Context): VoiceBoardPreferences {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: VoiceBoardPreferences(context).also { INSTANCE = it }
            }
        }
    }
}
