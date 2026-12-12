package com.example.keyboard

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.data.VoiceBoardPreferences
import com.example.data.VoiceEngineType
import com.example.data.db.AppDatabase
import com.example.data.db.TranscriptionRepository
import com.example.ui.theme.VoiceBoardTheme
import com.example.voice.VoiceManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class GboardModInputMethodService : InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)

    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry

    private val appViewModelStore = ViewModelStore()
    override val viewModelStore: ViewModelStore get() = appViewModelStore

    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    private lateinit var preferences: VoiceBoardPreferences
    private lateinit var voiceManager: VoiceManager
    private lateinit var repository: TranscriptionRepository

    private var uiState by mutableStateOf(KeyboardUIState())
    private var lastInsertedText: String = ""

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        preferences = VoiceBoardPreferences.getInstance(this)
        voiceManager = VoiceManager(this, serviceScope)
        repository = TranscriptionRepository(AppDatabase.getInstance(this).transcriptionDao())

        updateUiStateFromPrefs()
    }

    private fun updateUiStateFromPrefs() {
        uiState = uiState.copy(
            showNumberRow = preferences.isShowNumberRow(),
            showKeyBorders = preferences.isShowKeyBorders(),
            theme = preferences.getKeyboardTheme(),
            keyboardStyle = preferences.getKeyboardStyle(),
            lowPowerMode = preferences.isLowPowerMode(),
            shortcutHintsEnabled = preferences.isShortcutHintsEnabled(),
            canUndo = lastInsertedText.isNotEmpty()
        )
    }

    private fun commitTrackedInsertion(text: String) {
        if (text.isBlank()) return
        currentInputConnection?.commitText(text, 1)
        lastInsertedText = text
        uiState = uiState.copy(canUndo = true)
    }

    private fun undoLastInsertion() {
        val textToRevert = lastInsertedText
        if (textToRevert.isEmpty()) return
        val conn = currentInputConnection ?: return

        val beforeCursor = conn.getTextBeforeCursor(textToRevert.length, 0)?.toString()
        if (beforeCursor == textToRevert) {
            conn.deleteSurroundingText(textToRevert.length, 0)
        } else {
            conn.deleteSurroundingText(textToRevert.length, 0)
        }
        lastInsertedText = ""
        uiState = uiState.copy(canUndo = false)
        performHaptic()
    }

    private fun startVoiceDictation() {
        uiState = uiState.copy(isVoiceOverlayVisible = true)
        performRecordingStartHaptic()
        voiceManager.startListening { text ->
            if (text.isNotBlank()) {
                commitTrackedInsertion(text)
                performSuccessHaptic()
                uiState = uiState.copy(isVoiceOverlayVisible = false)
            }
        }
    }

    private fun stopVoiceDictation() {
        performRecordingStopHaptic()
        voiceManager.stopAndTranscribe { text ->
            if (text.isNotBlank()) {
                commitTrackedInsertion(text)
                performSuccessHaptic()
                uiState = uiState.copy(isVoiceOverlayVisible = false)
            }
        }
    }

    override fun onCreateInputView(): View {
        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@GboardModInputMethodService)
            setViewTreeViewModelStoreOwner(this@GboardModInputMethodService)
            setViewTreeSavedStateRegistryOwner(this@GboardModInputMethodService)

            setContent {
                val appThemeMode by preferences.appThemeModeFlow.collectAsState()

                VoiceBoardTheme(themeMode = appThemeMode) {
                    val activeEngine by preferences.activeEngineFlow.collectAsState()
                    val activeLanguage by preferences.languageFlow.collectAsState()
                    val topLanguages by preferences.topLanguagesFlow.collectAsState()
                    val voiceStatus by voiceManager.statusFlow.collectAsState()
                    val voiceAmplitude by voiceManager.amplitudeFlow.collectAsState()
                    val voiceDbLevel by voiceManager.dbLevelFlow.collectAsState()
                    val isMuted by voiceManager.isMutedFlow.collectAsState()
                    val voiceLiveText by voiceManager.liveTextFlow.collectAsState()
                    val clipboardItems by preferences.clipboardFlow.collectAsState()
                    val transcriptions by repository.allTranscriptions.collectAsState(initial = emptyList())
                    val quickPhrases by preferences.quickPhrasesFlow.collectAsState()
                    val toolbarOrder by preferences.toolbarOrderFlow.collectAsState()
                    val currentStyle by preferences.keyboardStyleFlow.collectAsState()
                    val currentTheme by preferences.themeFlow.collectAsState()
                    val numberRow by preferences.numberRowFlow.collectAsState()
                    val keyBorders by preferences.keyBordersFlow.collectAsState()
                    val autoPunctuation by preferences.autoPunctuationFlow.collectAsState()
                    val lowPowerMode by preferences.lowPowerModeFlow.collectAsState()
                    val aiNoiseSuppression by preferences.aiNoiseSuppressionFlow.collectAsState()
                    val autoDetectLanguage by preferences.autoDetectLanguageFlow.collectAsState()
                    val shortcutHintsEnabled by preferences.shortcutHintsEnabledFlow.collectAsState()
                    val vibrateEnabled by preferences.vibrateEnabledFlow.collectAsState()
                    val vibrationStrength by preferences.vibrationStrengthFlow.collectAsState()
                    val hapticRecordingStart by preferences.hapticRecordingStartFlow.collectAsState()
                    val hapticRecordingStop by preferences.hapticRecordingStopFlow.collectAsState()
                    val hapticTranscriptionSuccess by preferences.hapticTranscriptionSuccessFlow.collectAsState()

                    val currentUiState = uiState.copy(
                        keyboardStyle = currentStyle,
                        theme = currentTheme,
                        showNumberRow = numberRow,
                        showKeyBorders = keyBorders,
                        lowPowerMode = lowPowerMode,
                        shortcutHintsEnabled = shortcutHintsEnabled
                    )

                    KeyboardScreen(
                        uiState = currentUiState,
                        activeEngine = activeEngine,
                        activeLanguage = activeLanguage,
                        topLanguages = topLanguages,
                        voiceStatus = voiceStatus,
                        voiceAmplitude = voiceAmplitude,
                        voiceDbLevel = voiceDbLevel,
                        isMuted = isMuted,
                        voiceLiveText = voiceLiveText,
                        clipboardItems = clipboardItems,
                        transcriptions = transcriptions,
                        quickPhrases = quickPhrases,
                        toolbarOrder = toolbarOrder,
                        appThemeMode = appThemeMode,
                        autoPunctuation = autoPunctuation,
                        lowPowerMode = lowPowerMode,
                        aiNoiseSuppression = aiNoiseSuppression,
                        autoDetectLanguage = autoDetectLanguage,
                        shortcutHintsEnabled = shortcutHintsEnabled,
                        vibrateEnabled = vibrateEnabled,
                        vibrationStrength = vibrationStrength,
                        hapticRecordingStart = hapticRecordingStart,
                        hapticRecordingStop = hapticRecordingStop,
                        hapticTranscriptionSuccess = hapticTranscriptionSuccess,
                        onKeyChar = { char ->
                            currentInputConnection?.commitText(char, 1)
                            performHaptic()
                            if (uiState.shiftState == ShiftState.ONCE) {
                                uiState = uiState.copy(shiftState = ShiftState.OFF)
                            }
                        },
                        onBackspace = {
                            val conn = currentInputConnection
                            if (conn != null) {
                                val selected = conn.getSelectedText(0)
                                if (!selected.isNullOrEmpty()) {
                                    conn.commitText("", 1)
                                } else {
                                    conn.deleteSurroundingText(1, 0)
                                }
                            }
                            performHaptic()
                        },
                        onEnter = {
                            val conn = currentInputConnection
                            val editorInfo = currentInputEditorInfo
                            val action = editorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
                            if (action != null && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
                                conn?.performEditorAction(action)
                            } else {
                                conn?.commitText("\n", 1)
                            }
                            performHaptic()
                        },
                        onSpace = {
                            currentInputConnection?.commitText(" ", 1)
                            performHaptic()
                        },
                        onShiftToggle = {
                            val nextShift = when (uiState.shiftState) {
                                ShiftState.OFF -> ShiftState.ONCE
                                ShiftState.ONCE -> ShiftState.CAPS_LOCK
                                ShiftState.CAPS_LOCK -> ShiftState.OFF
                            }
                            uiState = uiState.copy(shiftState = nextShift)
                            performHaptic()
                        },
                        onSwitchLayout = { mode ->
                            uiState = uiState.copy(layoutMode = mode)
                        },
                        onCycleEngine = {
                            cycleVoiceEngine()
                            performHaptic()
                        },
                        onCycleLanguage = {
                            preferences.cycleTopLanguage()
                            performHaptic()
                        },
                        onMicClick = {
                            if (voiceManager.isRecording) {
                                stopVoiceDictation()
                            } else {
                                startVoiceDictation()
                            }
                        },
                        onStartRecording = {
                            if (!voiceManager.isRecording) {
                                startVoiceDictation()
                            }
                        },
                        onStopAndTranscribe = {
                            stopVoiceDictation()
                        },
                        onToggleMute = {
                            voiceManager.toggleMute()
                            performHaptic()
                        },
                        onUndo = {
                            undoLastInsertion()
                        },
                        onFallbackToLocal = {
                            voiceManager.startLocalSpeechFallback { text ->
                                if (text.isNotBlank()) {
                                    commitTrackedInsertion(text)
                                    performSuccessHaptic()
                                    uiState = uiState.copy(isVoiceOverlayVisible = false)
                                }
                            }
                            performHaptic()
                        },
                        onInsertQuickPhrase = { phrase ->
                            commitTrackedInsertion(phrase.text)
                            uiState = uiState.copy(layoutMode = KeyboardLayoutMode.ALPHA)
                            performHaptic()
                        },
                        onInsertHistoryItem = { text ->
                            commitTrackedInsertion(text)
                            uiState = uiState.copy(layoutMode = KeyboardLayoutMode.ALPHA)
                            performHaptic()
                        },
                        onDeleteHistoryItem = { item ->
                            serviceScope.launch {
                                repository.delete(item)
                            }
                            performHaptic()
                        },
                        onClearHistory = {
                            serviceScope.launch {
                                repository.clearAll()
                            }
                            performHaptic()
                        },
                        onCommitVoiceText = { text ->
                            if (text.isNotBlank()) {
                                commitTrackedInsertion(text)
                                performSuccessHaptic()
                            }
                            voiceManager.cancelListening()
                            uiState = uiState.copy(isVoiceOverlayVisible = false)
                        },
                        onCancelVoice = {
                            voiceManager.cancelListening()
                            uiState = uiState.copy(isVoiceOverlayVisible = false)
                        },
                        onSwitchIme = {
                            switchInputMethod()
                        },
                        onOpenSettings = {
                            val intent = Intent(this@GboardModInputMethodService, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            startActivity(intent)
                        },
                        onPasteClipboard = { text ->
                            commitTrackedInsertion(text)
                            uiState = uiState.copy(layoutMode = KeyboardLayoutMode.ALPHA)
                            performHaptic()
                        },
                        onClearClipboard = {
                            preferences.clearClipboard()
                        },
                        onSelectEngine = { engine ->
                            preferences.setActiveEngine(engine)
                        },
                        onSelectStyle = { style ->
                            preferences.setKeyboardStyle(style)
                            updateUiStateFromPrefs()
                        },
                        onSelectTheme = { theme ->
                            preferences.setKeyboardTheme(theme)
                            updateUiStateFromPrefs()
                        },
                        onToggleNumberRow = { show ->
                            preferences.setShowNumberRow(show)
                            updateUiStateFromPrefs()
                        },
                        onToggleKeyBorders = { show ->
                            preferences.setShowKeyBorders(show)
                            updateUiStateFromPrefs()
                        },
                        onToggleAutoPunctuation = { enable ->
                            preferences.setAutoPunctuationEnabled(enable)
                        },
                        onToggleLowPowerMode = { enable ->
                            preferences.setLowPowerMode(enable)
                            updateUiStateFromPrefs()
                        },
                        onToggleAiNoiseSuppression = { enable ->
                            preferences.setAiNoiseSuppressionEnabled(enable)
                        },
                        onToggleAutoDetectLanguage = { enable ->
                            preferences.setAutoDetectLanguage(enable)
                        },
                        onToggleShortcutHints = { enable ->
                            preferences.setShortcutHintsEnabled(enable)
                            updateUiStateFromPrefs()
                        },
                        onToggleVibrate = { enable ->
                            preferences.setVibrateEnabled(enable)
                            if (enable) performHaptic()
                        },
                        onChangeVibrationStrength = { strength ->
                            preferences.setVibrationStrength(strength)
                        },
                        onToggleHapticRecordingStart = { enable ->
                            preferences.setHapticRecordingStartEnabled(enable)
                            if (enable) performRecordingStartHaptic()
                        },
                        onToggleHapticRecordingStop = { enable ->
                            preferences.setHapticRecordingStopEnabled(enable)
                            if (enable) performRecordingStopHaptic()
                        },
                        onToggleHapticTranscriptionSuccess = { enable ->
                            preferences.setHapticTranscriptionSuccessEnabled(enable)
                            if (enable) performSuccessHaptic()
                        }
                    )
                }
            }
        }
        return composeView
    }

    private fun cycleVoiceEngine() {
        val engines = VoiceEngineType.entries
        val current = preferences.getActiveEngine()
        val nextIndex = (engines.indexOf(current) + 1) % engines.size
        preferences.setActiveEngine(engines[nextIndex])
    }

    private fun switchInputMethod() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val switched = switchToNextInputMethod(false)
            if (!switched) {
                showImePickerFallback()
            }
        } else {
            showImePickerFallback()
        }
    }

    private fun showImePickerFallback() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }

    private fun performHaptic() {
        if (!preferences.isVibrateEnabled()) return
        val strength = preferences.getVibrationStrength().toLong().coerceIn(10L, 80L)
        triggerOneShotVibration(strength)
    }

    private fun performRecordingStartHaptic() {
        if (!preferences.isVibrateEnabled() || !preferences.isHapticRecordingStartEnabled()) return
        val strength = (preferences.getVibrationStrength().toLong() + 10L).coerceIn(15L, 85L)
        triggerOneShotVibration(strength)
    }

    private fun performRecordingStopHaptic() {
        if (!preferences.isVibrateEnabled() || !preferences.isHapticRecordingStopEnabled()) return
        val strength = preferences.getVibrationStrength().toLong().coerceIn(10L, 70L)
        triggerOneShotVibration(strength)
    }

    private fun performSuccessHaptic() {
        if (!preferences.isVibrateEnabled() || !preferences.isHapticTranscriptionSuccessEnabled()) return
        val base = preferences.getVibrationStrength().toLong().coerceIn(15L, 80L)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0L, base, 40L, base), -1)
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                v?.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, base, 40L, base), -1))
            } else {
                triggerOneShotVibration(base)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun triggerOneShotVibration(durationMs: Long) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(durationMs)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        updateUiStateFromPrefs()

        try {
            val clipMgr = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipMgr?.primaryClip?.let { clip ->
                if (clip.itemCount > 0) {
                    val text = clip.getItemAt(0)?.coerceToText(this)?.toString()
                    if (!text.isNullOrBlank()) {
                        preferences.addClipboardItem(text)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        voiceManager.cancelListening()
        uiState = uiState.copy(isVoiceOverlayVisible = false)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        appViewModelStore.clear()
        serviceScope.cancel()
        super.onDestroy()
    }
}
