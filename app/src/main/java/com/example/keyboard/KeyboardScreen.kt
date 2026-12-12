package com.example.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.QuickPhrase
import com.example.data.VoiceEngineType
import com.example.data.db.TranscriptionEntity
import com.example.voice.VoiceStatus

@Composable
fun KeyboardScreen(
    uiState: KeyboardUIState,
    activeEngine: VoiceEngineType,
    activeLanguage: String,
    topLanguages: List<String>,
    voiceStatus: VoiceStatus,
    voiceAmplitude: Float,
    voiceDbLevel: Float,
    isMuted: Boolean,
    voiceLiveText: String,
    clipboardItems: List<String>,
    transcriptions: List<TranscriptionEntity>,
    quickPhrases: List<QuickPhrase>,
    toolbarOrder: List<String>,
    appThemeMode: String,
    autoPunctuation: Boolean,
    lowPowerMode: Boolean,
    aiNoiseSuppression: Boolean,
    autoDetectLanguage: Boolean,
    shortcutHintsEnabled: Boolean,
    vibrateEnabled: Boolean,
    vibrationStrength: Int,
    hapticRecordingStart: Boolean = true,
    hapticRecordingStop: Boolean = true,
    hapticTranscriptionSuccess: Boolean = true,
    onKeyChar: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onSpace: () -> Unit,
    onShiftToggle: () -> Unit,
    onSwitchLayout: (KeyboardLayoutMode) -> Unit,
    onCycleEngine: () -> Unit,
    onCycleLanguage: () -> Unit,
    onMicClick: () -> Unit,
    onStartRecording: () -> Unit,
    onStopAndTranscribe: () -> Unit,
    onToggleMute: () -> Unit,
    onUndo: () -> Unit,
    onFallbackToLocal: () -> Unit = {},
    onInsertQuickPhrase: (QuickPhrase) -> Unit,
    onInsertHistoryItem: (String) -> Unit,
    onDeleteHistoryItem: (TranscriptionEntity) -> Unit,
    onClearHistory: () -> Unit,
    onCommitVoiceText: (String) -> Unit,
    onCancelVoice: () -> Unit,
    onSwitchIme: () -> Unit,
    onOpenSettings: () -> Unit,
    onPasteClipboard: (String) -> Unit,
    onClearClipboard: () -> Unit,
    onSelectEngine: (VoiceEngineType) -> Unit,
    onSelectStyle: (String) -> Unit,
    onSelectTheme: (String) -> Unit,
    onToggleNumberRow: (Boolean) -> Unit,
    onToggleKeyBorders: (Boolean) -> Unit,
    onToggleAutoPunctuation: (Boolean) -> Unit,
    onToggleLowPowerMode: (Boolean) -> Unit,
    onToggleAiNoiseSuppression: (Boolean) -> Unit,
    onToggleAutoDetectLanguage: (Boolean) -> Unit,
    onToggleShortcutHints: (Boolean) -> Unit,
    onToggleVibrate: (Boolean) -> Unit,
    onChangeVibrationStrength: (Int) -> Unit,
    onToggleHapticRecordingStart: (Boolean) -> Unit = {},
    onToggleHapticRecordingStop: (Boolean) -> Unit = {},
    onToggleHapticTranscriptionSuccess: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (appThemeMode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }
    val colorScheme = MaterialTheme.colorScheme
    val palette = remember(uiState.theme, isDark, colorScheme) {
        GboardThemes.getPalette(uiState.theme, isDark, colorScheme)
    }

    val isListening = voiceStatus is VoiceStatus.Listening ||
        voiceStatus is VoiceStatus.DetectingLanguage ||
        voiceStatus is VoiceStatus.Transcribing
    val cornerRadius = if (uiState.keyboardStyle == "samsung") 8 else 5

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.background)
    ) {
        // Reorderable Top Toolbar (Gboard G-Bar or Samsung One UI Toolbar)
        GboardTopBar(
            palette = palette,
            activeEngine = activeEngine,
            activeLanguage = activeLanguage,
            topLanguages = topLanguages,
            isListening = isListening,
            isMuted = isMuted,
            canUndo = uiState.canUndo,
            isHistoryActive = uiState.layoutMode == KeyboardLayoutMode.HISTORY,
            lowPowerMode = lowPowerMode,
            shortcutHintsEnabled = shortcutHintsEnabled,
            toolbarOrder = toolbarOrder,
            quickPhrases = quickPhrases,
            voiceAmplitude = voiceAmplitude,
            voiceDbLevel = voiceDbLevel,
            onCycleEngine = onCycleEngine,
            onCycleLanguage = onCycleLanguage,
            onMicClick = onMicClick,
            onStartPushToTalk = onStartRecording,
            onStopPushToTalk = onStopAndTranscribe,
            onToggleMute = onToggleMute,
            onUndo = onUndo,
            onHistoryClick = {
                if (uiState.layoutMode == KeyboardLayoutMode.HISTORY) {
                    onSwitchLayout(KeyboardLayoutMode.ALPHA)
                } else {
                    onSwitchLayout(KeyboardLayoutMode.HISTORY)
                }
            },
            onPhrasesClick = {
                if (uiState.layoutMode == KeyboardLayoutMode.PHRASES) {
                    onSwitchLayout(KeyboardLayoutMode.ALPHA)
                } else {
                    onSwitchLayout(KeyboardLayoutMode.PHRASES)
                }
            },
            onInsertQuickPhrase = onInsertQuickPhrase,
            onEmojiClick = {
                if (uiState.layoutMode == KeyboardLayoutMode.EMOJI) {
                    onSwitchLayout(KeyboardLayoutMode.ALPHA)
                } else {
                    onSwitchLayout(KeyboardLayoutMode.EMOJI)
                }
            },
            onClipboardClick = {
                if (uiState.layoutMode == KeyboardLayoutMode.CLIPBOARD) {
                    onSwitchLayout(KeyboardLayoutMode.ALPHA)
                } else {
                    onSwitchLayout(KeyboardLayoutMode.CLIPBOARD)
                }
            },
            onSwitchIme = onSwitchIme,
            onOpenSettings = {
                if (uiState.layoutMode == KeyboardLayoutMode.SETTINGS_PANEL) {
                    onSwitchLayout(KeyboardLayoutMode.ALPHA)
                } else {
                    onSwitchLayout(KeyboardLayoutMode.SETTINGS_PANEL)
                }
            }
        )

        // Main Keyboard Content Area (~240dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
        ) {
            when {
                // Voice Dictation HUD
                uiState.isVoiceOverlayVisible -> {
                    VoiceInputOverlay(
                        palette = palette,
                        status = voiceStatus,
                        activeEngine = activeEngine,
                        activeLanguage = activeLanguage,
                        liveText = voiceLiveText,
                        amplitude = voiceAmplitude,
                        dbLevel = voiceDbLevel,
                        isMuted = isMuted,
                        lowPowerMode = lowPowerMode,
                        aiNoiseSuppression = aiNoiseSuppression,
                        canUndo = uiState.canUndo,
                        onStartRecording = onStartRecording,
                        onStopAndTranscribe = onStopAndTranscribe,
                        onToggleMute = onToggleMute,
                        onUndo = onUndo,
                        onFallbackToLocal = onFallbackToLocal,
                        onCommitText = onCommitVoiceText,
                        onCancel = onCancelVoice
                    )
                }
                // In-Keyboard Settings Panel
                uiState.layoutMode == KeyboardLayoutMode.SETTINGS_PANEL -> {
                    KeyboardSettingsPanel(
                        palette = palette,
                        activeEngine = activeEngine,
                        keyboardStyle = uiState.keyboardStyle,
                        currentTheme = uiState.theme,
                        showNumberRow = uiState.showNumberRow,
                        showKeyBorders = uiState.showKeyBorders,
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
                        onSelectEngine = onSelectEngine,
                        onSelectStyle = onSelectStyle,
                        onSelectTheme = onSelectTheme,
                        onToggleNumberRow = onToggleNumberRow,
                        onToggleKeyBorders = onToggleKeyBorders,
                        onToggleAutoPunctuation = onToggleAutoPunctuation,
                        onToggleLowPowerMode = onToggleLowPowerMode,
                        onToggleAiNoiseSuppression = onToggleAiNoiseSuppression,
                        onToggleAutoDetectLanguage = onToggleAutoDetectLanguage,
                        onToggleShortcutHints = onToggleShortcutHints,
                        onToggleVibrate = onToggleVibrate,
                        onChangeVibrationStrength = onChangeVibrationStrength,
                        onToggleHapticRecordingStart = onToggleHapticRecordingStart,
                        onToggleHapticRecordingStop = onToggleHapticRecordingStop,
                        onToggleHapticTranscriptionSuccess = onToggleHapticTranscriptionSuccess,
                        onOpenFullSettings = onOpenSettings,
                        onClose = { onSwitchLayout(KeyboardLayoutMode.ALPHA) }
                    )
                }
                // Room Voice History Drawer (with confidence indicators + swipe-to-delete)
                uiState.layoutMode == KeyboardLayoutMode.HISTORY -> {
                    HistoryDrawer(
                        palette = palette,
                        transcriptions = transcriptions,
                        onInsertText = onInsertHistoryItem,
                        onDeleteItem = onDeleteHistoryItem,
                        onClearAll = onClearHistory,
                        onClose = { onSwitchLayout(KeyboardLayoutMode.ALPHA) }
                    )
                }
                // Quick Phrases Drawer
                uiState.layoutMode == KeyboardLayoutMode.PHRASES -> {
                    QuickPhrasesDrawer(
                        palette = palette,
                        quickPhrases = quickPhrases,
                        onInsertPhrase = onInsertQuickPhrase,
                        onClose = { onSwitchLayout(KeyboardLayoutMode.ALPHA) }
                    )
                }
                // Emoji Drawer
                uiState.layoutMode == KeyboardLayoutMode.EMOJI -> {
                    EmojiDrawer(
                        palette = palette,
                        onEmojiSelected = onKeyChar,
                        onBackspace = onBackspace,
                        onClose = { onSwitchLayout(KeyboardLayoutMode.ALPHA) }
                    )
                }
                // Clipboard Drawer
                uiState.layoutMode == KeyboardLayoutMode.CLIPBOARD -> {
                    ClipboardDrawer(
                        palette = palette,
                        clipboardItems = clipboardItems,
                        onPasteText = onPasteClipboard,
                        onClearClipboard = onClearClipboard,
                        onClose = { onSwitchLayout(KeyboardLayoutMode.ALPHA) }
                    )
                }
                // Standard QWERTY / Symbols Layout (with Gboard or Samsung style)
                else -> {
                    KeysView(
                        layoutMode = uiState.layoutMode,
                        shiftState = uiState.shiftState,
                        showNumberRow = uiState.showNumberRow,
                        showKeyBorders = uiState.showKeyBorders,
                        keyboardStyle = uiState.keyboardStyle,
                        cornerRadiusDp = cornerRadius,
                        palette = palette,
                        activeEngine = activeEngine,
                        onKeyChar = onKeyChar,
                        onBackspace = onBackspace,
                        onEnter = onEnter,
                        onSpace = onSpace,
                        onShiftToggle = onShiftToggle,
                        onSwitchLayout = onSwitchLayout,
                        onMicClick = onMicClick
                    )
                }
            }
        }
    }
}

@Composable
private fun KeysView(
    layoutMode: KeyboardLayoutMode,
    shiftState: ShiftState,
    showNumberRow: Boolean,
    showKeyBorders: Boolean,
    keyboardStyle: String,
    cornerRadiusDp: Int,
    palette: KeyboardPalette,
    activeEngine: VoiceEngineType,
    onKeyChar: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onSpace: () -> Unit,
    onShiftToggle: () -> Unit,
    onSwitchLayout: (KeyboardLayoutMode) -> Unit,
    onMicClick: () -> Unit
) {
    val borderColor = if (showKeyBorders) palette.keyBorderColor else null
    val keyHeight = if (showNumberRow && layoutMode == KeyboardLayoutMode.ALPHA) 42 else 46
    val isSamsungStyle = keyboardStyle == "samsung"
    val keyShape = RoundedCornerShape(cornerRadiusDp.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        when (layoutMode) {
            KeyboardLayoutMode.ALPHA -> {
                // Optional dedicated Number Row
                if (showNumberRow) {
                    val numbers = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
                    Row(modifier = Modifier.fillMaxWidth()) {
                        numbers.forEach { num ->
                            GboardKey(
                                text = num,
                                modifier = Modifier.weight(1f),
                                backgroundColor = palette.normalKeyBackground,
                                textColor = palette.keyTextColor,
                                borderColor = borderColor,
                                cornerRadiusDp = cornerRadiusDp,
                                heightDp = 36,
                                fontSizeSp = 15,
                                onClick = { onKeyChar(num) }
                            )
                        }
                    }
                }

                // Row 1: Q W E R T Y U I O P
                val row1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
                val row1Hints = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
                Row(modifier = Modifier.fillMaxWidth()) {
                    row1.forEachIndexed { i, char ->
                        val displayChar = if (shiftState != ShiftState.OFF) char.uppercase() else char
                        GboardKey(
                            text = displayChar,
                            hintText = if (!showNumberRow) row1Hints[i] else null,
                            modifier = Modifier.weight(1f),
                            backgroundColor = palette.normalKeyBackground,
                            textColor = palette.keyTextColor,
                            borderColor = borderColor,
                            cornerRadiusDp = cornerRadiusDp,
                            heightDp = keyHeight,
                            onClick = { onKeyChar(displayChar) },
                            onLongClick = { onKeyChar(row1Hints[i]) }
                        )
                    }
                }

                // Row 2: A S D F G H J K L
                val row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
                val row2Hints = listOf("@", "#", "$", "%", "&", "-", "+", "(", ")")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(modifier = Modifier.weight(0.5f))
                    row2.forEachIndexed { i, char ->
                        val displayChar = if (shiftState != ShiftState.OFF) char.uppercase() else char
                        GboardKey(
                            text = displayChar,
                            hintText = row2Hints[i],
                            modifier = Modifier.weight(1f),
                            backgroundColor = palette.normalKeyBackground,
                            textColor = palette.keyTextColor,
                            borderColor = borderColor,
                            cornerRadiusDp = cornerRadiusDp,
                            heightDp = keyHeight,
                            onClick = { onKeyChar(displayChar) },
                            onLongClick = { onKeyChar(row2Hints[i]) }
                        )
                    }
                    Box(modifier = Modifier.weight(0.5f))
                }

                // Row 3: Shift, Z X C V B N M, Backspace
                val row3 = listOf("z", "x", "c", "v", "b", "n", "m")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Shift Key
                    val shiftActive = shiftState != ShiftState.OFF
                    val shiftBg = if (shiftActive) palette.actionKeyBackground else palette.specialKeyBackground
                    val shiftTint = if (shiftActive) palette.actionKeyTextColor else palette.specialKeyTextColor

                    Box(
                        modifier = Modifier
                            .weight(1.5f)
                            .height(keyHeight.dp)
                            .padding(horizontal = 2.5.dp, vertical = 3.dp)
                            .shadow(0.5.dp, keyShape, clip = false)
                            .clip(keyShape)
                            .background(shiftBg)
                            .clickable { onShiftToggle() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = "Shift",
                            tint = shiftTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    row3.forEach { char ->
                        val displayChar = if (shiftState != ShiftState.OFF) char.uppercase() else char
                        GboardKey(
                            text = displayChar,
                            modifier = Modifier.weight(1f),
                            backgroundColor = palette.normalKeyBackground,
                            textColor = palette.keyTextColor,
                            borderColor = borderColor,
                            cornerRadiusDp = cornerRadiusDp,
                            heightDp = keyHeight,
                            onClick = { onKeyChar(displayChar) }
                        )
                    }

                    // Backspace Key
                    Box(
                        modifier = Modifier
                            .weight(1.5f)
                            .height(keyHeight.dp)
                            .padding(horizontal = 2.5.dp, vertical = 3.dp)
                            .shadow(0.5.dp, keyShape, clip = false)
                            .clip(keyShape)
                            .background(palette.specialKeyBackground)
                            .clickable { onBackspace() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            tint = palette.specialKeyTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Row 4: Adaptive for Gboard vs Samsung Keyboard
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // ?123 Key
                    GboardKey(
                        text = if (isSamsungStyle) "!#1" else "?123",
                        modifier = Modifier.weight(if (isSamsungStyle) 1.2f else 1.5f),
                        backgroundColor = palette.specialKeyBackground,
                        textColor = palette.specialKeyTextColor,
                        borderColor = borderColor,
                        cornerRadiusDp = cornerRadiusDp,
                        heightDp = keyHeight,
                        fontSizeSp = 13,
                        onClick = { onSwitchLayout(KeyboardLayoutMode.SYMBOLS) }
                    )

                    // Samsung Style Dedicated Mic Key on Bottom Row
                    if (isSamsungStyle) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(keyHeight.dp)
                                .padding(horizontal = 2.5.dp, vertical = 3.dp)
                                .shadow(0.5.dp, keyShape, clip = false)
                                .clip(keyShape)
                                .background(palette.voicePillBackground)
                                .clickable { onMicClick() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Voice Input",
                                tint = palette.voicePillTextColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Comma Key
                    GboardKey(
                        text = ",",
                        modifier = Modifier.weight(1f),
                        backgroundColor = palette.normalKeyBackground,
                        textColor = palette.keyTextColor,
                        borderColor = borderColor,
                        cornerRadiusDp = cornerRadiusDp,
                        heightDp = keyHeight,
                        onClick = { onKeyChar(",") }
                    )

                    // Spacebar
                    Box(
                        modifier = Modifier
                            .weight(if (isSamsungStyle) 3.8f else 4.5f)
                            .height(keyHeight.dp)
                            .padding(horizontal = 2.5.dp, vertical = 3.dp)
                            .shadow(0.5.dp, keyShape, clip = false)
                            .clip(keyShape)
                            .background(palette.normalKeyBackground)
                            .clickable { onSpace() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isSamsungStyle) "English (US)" else "English • ${activeEngine.shortBadge}",
                            color = palette.secondaryTextColor.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    }

                    // Period Key
                    GboardKey(
                        text = ".",
                        modifier = Modifier.weight(1f),
                        backgroundColor = palette.normalKeyBackground,
                        textColor = palette.keyTextColor,
                        borderColor = borderColor,
                        cornerRadiusDp = cornerRadiusDp,
                        heightDp = keyHeight,
                        onClick = { onKeyChar(".") }
                    )

                    // Enter Key
                    Box(
                        modifier = Modifier
                            .weight(1.5f)
                            .height(keyHeight.dp)
                            .padding(horizontal = 2.5.dp, vertical = 3.dp)
                            .shadow(0.5.dp, keyShape, clip = false)
                            .clip(keyShape)
                            .background(palette.actionKeyBackground)
                            .clickable { onEnter() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                            contentDescription = "Enter",
                            tint = palette.actionKeyTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            KeyboardLayoutMode.SYMBOLS -> {
                val symRow1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
                Row(modifier = Modifier.fillMaxWidth()) {
                    symRow1.forEach { char ->
                        GboardKey(
                            text = char,
                            modifier = Modifier.weight(1f),
                            backgroundColor = palette.normalKeyBackground,
                            textColor = palette.keyTextColor,
                            borderColor = borderColor,
                            cornerRadiusDp = cornerRadiusDp,
                            heightDp = 46,
                            onClick = { onKeyChar(char) }
                        )
                    }
                }

                val symRow2 = listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/")
                Row(modifier = Modifier.fillMaxWidth()) {
                    symRow2.forEach { char ->
                        GboardKey(
                            text = char,
                            modifier = Modifier.weight(1f),
                            backgroundColor = palette.normalKeyBackground,
                            textColor = palette.keyTextColor,
                            borderColor = borderColor,
                            cornerRadiusDp = cornerRadiusDp,
                            heightDp = 46,
                            onClick = { onKeyChar(char) }
                        )
                    }
                }

                val symRow3 = listOf("*", "\"", "'", ":", ";", "!", "?")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GboardKey(
                        text = "=\\<",
                        modifier = Modifier.weight(1.5f),
                        backgroundColor = palette.specialKeyBackground,
                        textColor = palette.specialKeyTextColor,
                        borderColor = borderColor,
                        cornerRadiusDp = cornerRadiusDp,
                        heightDp = 46,
                        fontSizeSp = 13,
                        onClick = { onSwitchLayout(KeyboardLayoutMode.MORE_SYMBOLS) }
                    )

                    symRow3.forEach { char ->
                        GboardKey(
                            text = char,
                            modifier = Modifier.weight(1f),
                            backgroundColor = palette.normalKeyBackground,
                            textColor = palette.keyTextColor,
                            borderColor = borderColor,
                            cornerRadiusDp = cornerRadiusDp,
                            heightDp = 46,
                            onClick = { onKeyChar(char) }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1.5f)
                            .height(46.dp)
                            .padding(horizontal = 2.5.dp, vertical = 3.dp)
                            .shadow(0.5.dp, keyShape, clip = false)
                            .clip(keyShape)
                            .background(palette.specialKeyBackground)
                            .clickable { onBackspace() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            tint = palette.specialKeyTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Row 4
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GboardKey(
                        text = "ABC",
                        modifier = Modifier.weight(1.5f),
                        backgroundColor = palette.specialKeyBackground,
                        textColor = palette.specialKeyTextColor,
                        borderColor = borderColor,
                        cornerRadiusDp = cornerRadiusDp,
                        heightDp = 46,
                        fontSizeSp = 14,
                        onClick = { onSwitchLayout(KeyboardLayoutMode.ALPHA) }
                    )

                    GboardKey(
                        text = ",",
                        modifier = Modifier.weight(1f),
                        backgroundColor = palette.normalKeyBackground,
                        textColor = palette.keyTextColor,
                        borderColor = borderColor,
                        cornerRadiusDp = cornerRadiusDp,
                        heightDp = 46,
                        onClick = { onKeyChar(",") }
                    )

                    Box(
                        modifier = Modifier
                            .weight(4.5f)
                            .height(46.dp)
                            .padding(horizontal = 2.5.dp, vertical = 3.dp)
                            .shadow(0.5.dp, keyShape, clip = false)
                            .clip(keyShape)
                            .background(palette.normalKeyBackground)
                            .clickable { onSpace() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "Space", color = palette.secondaryTextColor, fontSize = 12.sp)
                    }

                    GboardKey(
                        text = ".",
                        modifier = Modifier.weight(1f),
                        backgroundColor = palette.normalKeyBackground,
                        textColor = palette.keyTextColor,
                        borderColor = borderColor,
                        cornerRadiusDp = cornerRadiusDp,
                        heightDp = 46,
                        onClick = { onKeyChar(".") }
                    )

                    Box(
                        modifier = Modifier
                            .weight(1.5f)
                            .height(46.dp)
                            .padding(horizontal = 2.5.dp, vertical = 3.dp)
                            .shadow(0.5.dp, keyShape, clip = false)
                            .clip(keyShape)
                            .background(palette.actionKeyBackground)
                            .clickable { onEnter() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                            contentDescription = "Enter",
                            tint = palette.actionKeyTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            KeyboardLayoutMode.MORE_SYMBOLS -> {
                val moreRow1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "∆")
                Row(modifier = Modifier.fillMaxWidth()) {
                    moreRow1.forEach { char ->
                        GboardKey(
                            text = char,
                            modifier = Modifier.weight(1f),
                            backgroundColor = palette.normalKeyBackground,
                            textColor = palette.keyTextColor,
                            borderColor = borderColor,
                            cornerRadiusDp = cornerRadiusDp,
                            heightDp = 46,
                            onClick = { onKeyChar(char) }
                        )
                    }
                }

                val moreRow2 = listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\")
                Row(modifier = Modifier.fillMaxWidth()) {
                    moreRow2.forEach { char ->
                        GboardKey(
                            text = char,
                            modifier = Modifier.weight(1f),
                            backgroundColor = palette.normalKeyBackground,
                            textColor = palette.keyTextColor,
                            borderColor = borderColor,
                            cornerRadiusDp = cornerRadiusDp,
                            heightDp = 46,
                            onClick = { onKeyChar(char) }
                        )
                    }
                }

                val moreRow3 = listOf("%", "©", "®", "™", "✓", "[", "]")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GboardKey(
                        text = "?123",
                        modifier = Modifier.weight(1.5f),
                        backgroundColor = palette.specialKeyBackground,
                        textColor = palette.specialKeyTextColor,
                        borderColor = borderColor,
                        cornerRadiusDp = cornerRadiusDp,
                        heightDp = 46,
                        fontSizeSp = 13,
                        onClick = { onSwitchLayout(KeyboardLayoutMode.SYMBOLS) }
                    )

                    moreRow3.forEach { char ->
                        GboardKey(
                            text = char,
                            modifier = Modifier.weight(1f),
                            backgroundColor = palette.normalKeyBackground,
                            textColor = palette.keyTextColor,
                            borderColor = borderColor,
                            cornerRadiusDp = cornerRadiusDp,
                            heightDp = 46,
                            onClick = { onKeyChar(char) }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1.5f)
                            .height(46.dp)
                            .padding(horizontal = 2.5.dp, vertical = 3.dp)
                            .shadow(0.5.dp, keyShape, clip = false)
                            .clip(keyShape)
                            .background(palette.specialKeyBackground)
                            .clickable { onBackspace() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            tint = palette.specialKeyTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GboardKey(
                        text = "ABC",
                        modifier = Modifier.weight(1.5f),
                        backgroundColor = palette.specialKeyBackground,
                        textColor = palette.specialKeyTextColor,
                        borderColor = borderColor,
                        cornerRadiusDp = cornerRadiusDp,
                        heightDp = 46,
                        fontSizeSp = 14,
                        onClick = { onSwitchLayout(KeyboardLayoutMode.ALPHA) }
                    )

                    GboardKey(
                        text = "<",
                        modifier = Modifier.weight(1f),
                        backgroundColor = palette.normalKeyBackground,
                        textColor = palette.keyTextColor,
                        borderColor = borderColor,
                        cornerRadiusDp = cornerRadiusDp,
                        heightDp = 46,
                        onClick = { onKeyChar("<") }
                    )

                    Box(
                        modifier = Modifier
                            .weight(4.5f)
                            .height(46.dp)
                            .padding(horizontal = 2.5.dp, vertical = 3.dp)
                            .shadow(0.5.dp, keyShape, clip = false)
                            .clip(keyShape)
                            .background(palette.normalKeyBackground)
                            .clickable { onSpace() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "Space", color = palette.secondaryTextColor, fontSize = 12.sp)
                    }

                    GboardKey(
                        text = ">",
                        modifier = Modifier.weight(1f),
                        backgroundColor = palette.normalKeyBackground,
                        textColor = palette.keyTextColor,
                        borderColor = borderColor,
                        cornerRadiusDp = cornerRadiusDp,
                        heightDp = 46,
                        onClick = { onKeyChar(">") }
                    )

                    Box(
                        modifier = Modifier
                            .weight(1.5f)
                            .height(46.dp)
                            .padding(horizontal = 2.5.dp, vertical = 3.dp)
                            .shadow(0.5.dp, keyShape, clip = false)
                            .clip(keyShape)
                            .background(palette.actionKeyBackground)
                            .clickable { onEnter() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                            contentDescription = "Enter",
                            tint = palette.actionKeyTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            else -> {}
        }
    }
}
