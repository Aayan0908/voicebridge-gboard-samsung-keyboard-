package com.example.keyboard

enum class KeyboardLayoutMode {
    ALPHA,
    SYMBOLS,
    MORE_SYMBOLS,
    EMOJI,
    CLIPBOARD,
    HISTORY,
    PHRASES,
    SETTINGS_PANEL
}

enum class ShiftState {
    OFF,
    ONCE,
    CAPS_LOCK
}

data class KeyboardUIState(
    val layoutMode: KeyboardLayoutMode = KeyboardLayoutMode.ALPHA,
    val shiftState: ShiftState = ShiftState.OFF,
    val isVoiceOverlayVisible: Boolean = false,
    val showNumberRow: Boolean = true,
    val showKeyBorders: Boolean = true,
    val theme: String = "dynamic",
    val keyboardStyle: String = "gboard",
    val canUndo: Boolean = false,
    val lowPowerMode: Boolean = false,
    val shortcutHintsEnabled: Boolean = true
)
