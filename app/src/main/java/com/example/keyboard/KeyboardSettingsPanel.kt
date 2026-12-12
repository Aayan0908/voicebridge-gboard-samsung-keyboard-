package com.example.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VoiceEngineType

@Composable
fun KeyboardSettingsPanel(
    palette: KeyboardPalette,
    activeEngine: VoiceEngineType,
    keyboardStyle: String,
    currentTheme: String,
    showNumberRow: Boolean,
    showKeyBorders: Boolean,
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
    onOpenFullSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(palette.topBarBackground)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.specialKeyBackground)
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Keyboard",
                        tint = palette.keyTextColor,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Text(
                    text = "Keyboard Settings Panel",
                    color = palette.keyTextColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Launch App Button
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.voicePillBackground)
                    .clickable { onOpenFullSettings() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Launch,
                    contentDescription = null,
                    tint = palette.voicePillTextColor,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "Full App",
                    color = palette.voicePillTextColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Scrollable Settings Content
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Keyboard Style: Gboard vs Samsung Keyboard
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Keyboard Style",
                    color = palette.secondaryTextColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val styles = listOf(
                        "gboard" to "Gboard Mod",
                        "samsung" to "Samsung One UI"
                    )
                    styles.forEach { (styleKey, label) ->
                        val isSelected = keyboardStyle == styleKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) palette.actionKeyBackground else palette.normalKeyBackground
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) palette.actionKeyBackground else palette.keyBorderColor,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onSelectStyle(styleKey) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) palette.actionKeyTextColor else palette.keyTextColor,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // 2. Active Voice Engine Quick Picker
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Active Voice Engine",
                    color = palette.secondaryTextColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    VoiceEngineType.entries.chunked(3).forEach { rowEngines ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowEngines.forEach { engine ->
                                val isSelected = activeEngine == engine
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isSelected) palette.voicePillBackground else palette.normalKeyBackground
                                        )
                                        .border(
                                            width = if (isSelected) 1.5.dp else 0.5.dp,
                                            color = if (isSelected) palette.voicePillTextColor else palette.keyBorderColor,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { onSelectEngine(engine) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = engine.shortBadge,
                                        color = if (isSelected) palette.voicePillTextColor else palette.keyTextColor,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Quick Theme Selector (Gboard, Samsung, AMOLED, Dynamic)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Theme Palette",
                    color = palette.secondaryTextColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                val themes = listOf(
                    "dynamic" to "Material You",
                    "charcoal" to "Dark",
                    "samsung_dark" to "One UI Dark",
                    "samsung_light" to "One UI Light",
                    "amoled" to "AMOLED",
                    "light" to "Light"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    themes.take(4).forEach { (tKey, label) ->
                        val isSelected = currentTheme == tKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.normalKeyBackground)
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.5.dp,
                                    color = if (isSelected) palette.actionKeyBackground else palette.keyBorderColor,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable { onSelectTheme(tKey) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) palette.actionKeyBackground else palette.keyTextColor,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            // 4. Quick Toggles: Number Row, Key Borders, Auto-Punctuation
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.normalKeyBackground)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Auto Punctuation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Smart Auto-Punctuation",
                        color = palette.keyTextColor,
                        fontSize = 12.sp
                    )
                    Switch(
                        checked = autoPunctuation,
                        onCheckedChange = onToggleAutoPunctuation
                    )
                }

                // Dedicated Number Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Number Row",
                        color = palette.keyTextColor,
                        fontSize = 12.sp
                    )
                    Switch(
                        checked = showNumberRow,
                        onCheckedChange = onToggleNumberRow
                    )
                }

                // Key Borders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Key Borders",
                        color = palette.keyTextColor,
                        fontSize = 12.sp
                    )
                    Switch(
                        checked = showKeyBorders,
                        onCheckedChange = onToggleKeyBorders
                    )
                }

                // Keypress & Master Haptics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Haptic Vibration (Master)",
                        color = palette.keyTextColor,
                        fontSize = 12.sp
                    )
                    Switch(
                        checked = vibrateEnabled,
                        onCheckedChange = onToggleVibrate,
                        modifier = Modifier.testTag("panel_toggle_haptic_master")
                    )
                }

                if (vibrateEnabled) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.normalKeyBackground.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Vibration Duration",
                                color = palette.secondaryTextColor,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "$vibrationStrength ms",
                                color = palette.voicePillTextColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = vibrationStrength.toFloat(),
                            onValueChange = { onChangeVibrationStrength(it.toInt()) },
                            valueRange = 10f..80f,
                            steps = 6,
                            modifier = Modifier.testTag("panel_slider_haptic_strength")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Haptic on Recording Start",
                                color = palette.keyTextColor,
                                fontSize = 11.sp
                            )
                            Switch(
                                checked = hapticRecordingStart,
                                onCheckedChange = onToggleHapticRecordingStart,
                                modifier = Modifier.testTag("panel_toggle_haptic_start")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Haptic on Recording Stop",
                                color = palette.keyTextColor,
                                fontSize = 11.sp
                            )
                            Switch(
                                checked = hapticRecordingStop,
                                onCheckedChange = onToggleHapticRecordingStop,
                                modifier = Modifier.testTag("panel_toggle_haptic_stop")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Haptic on Transcription Success",
                                color = palette.keyTextColor,
                                fontSize = 11.sp
                            )
                            Switch(
                                checked = hapticTranscriptionSuccess,
                                onCheckedChange = onToggleHapticTranscriptionSuccess,
                                modifier = Modifier.testTag("panel_toggle_haptic_success")
                            )
                        }
                    }
                }

                // Low Power Mode
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Low Power Mode (8kHz + Static UI)",
                        color = palette.keyTextColor,
                        fontSize = 12.sp
                    )
                    Switch(
                        checked = lowPowerMode,
                        onCheckedChange = onToggleLowPowerMode
                    )
                }

                // AI Noise Suppression
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "AI Noise Suppression",
                        color = palette.keyTextColor,
                        fontSize = 12.sp
                    )
                    Switch(
                        checked = aiNoiseSuppression,
                        onCheckedChange = onToggleAiNoiseSuppression
                    )
                }

                // Auto-Detect Language
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Auto-Detect Language (3s Clip)",
                        color = palette.keyTextColor,
                        fontSize = 12.sp
                    )
                    Switch(
                        checked = autoDetectLanguage,
                        onCheckedChange = onToggleAutoDetectLanguage
                    )
                }

                // Keyboard Shortcut Hints
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Toolbar Shortcut Hints",
                        color = palette.keyTextColor,
                        fontSize = 12.sp
                    )
                    Switch(
                        checked = shortcutHintsEnabled,
                        onCheckedChange = onToggleShortcutHints
                    )
                }
            }
        }
    }
}
