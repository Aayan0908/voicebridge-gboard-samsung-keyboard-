package com.example.ui.screens

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.BorderAll
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.VoiceBoardPreferences
import com.example.ui.VoiceBoardViewModel

@Composable
fun AppearanceScreen(
    preferences: VoiceBoardPreferences,
    viewModel: VoiceBoardViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val appThemeMode by preferences.appThemeModeFlow.collectAsStateWithLifecycle()
    val currentTheme by preferences.themeFlow.collectAsStateWithLifecycle()
    val keyboardStyle by preferences.keyboardStyleFlow.collectAsStateWithLifecycle()
    val showKeyBorders by preferences.keyBordersFlow.collectAsStateWithLifecycle()
    val showNumberRow by preferences.numberRowFlow.collectAsStateWithLifecycle()
    val lowPowerMode by preferences.lowPowerModeFlow.collectAsStateWithLifecycle()
    val shortcutHintsEnabled by preferences.shortcutHintsEnabledFlow.collectAsStateWithLifecycle()
    val transcriptions by viewModel.transcriptions.collectAsStateWithLifecycle()

    val vibrateEnabled by preferences.vibrateEnabledFlow.collectAsStateWithLifecycle()
    val vibrationStrength by preferences.vibrationStrengthFlow.collectAsStateWithLifecycle()
    val hapticRecordingStart by preferences.hapticRecordingStartFlow.collectAsStateWithLifecycle()
    val hapticRecordingStop by preferences.hapticRecordingStopFlow.collectAsStateWithLifecycle()
    val hapticTranscriptionSuccess by preferences.hapticTranscriptionSuccessFlow.collectAsStateWithLifecycle()
    var exportStatus by remember { mutableStateOf<String?>(null) }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.exportCsvContent().toByteArray(Charsets.UTF_8))
                }
                exportStatus = "Exported ${transcriptions.size} entries to CSV."
            } catch (e: Exception) {
                exportStatus = "CSV export failed: ${e.localizedMessage}"
            }
        }
    }

    val txtExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.exportTextContent().toByteArray(Charsets.UTF_8))
                }
                exportStatus = "Exported ${transcriptions.size} entries to TXT."
            } catch (e: Exception) {
                exportStatus = "Text export failed: ${e.localizedMessage}"
            }
        }
    }

    fun testVibration(strength: Int) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(strength.toLong(), VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(strength.toLong(), VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(strength.toLong())
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Column {
            Text(
                text = "Appearance, Power & Backup",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Customize Dark/Light theme mode, keyboard style, Low Power Mode, shortcut hints, and history export.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // App & Keyboard Theme Mode (System / Light / Dark)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "App & Keyboard Theme Mode",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val modes = listOf(
                        "system" to "System",
                        "light" to "Light",
                        "dark" to "Dark"
                    )
                    modes.forEach { (modeKey, label) ->
                        val isSelected = appThemeMode == modeKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surface
                                )
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { preferences.setAppThemeMode(modeKey) }
                                .testTag("theme_mode_$modeKey"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Keyboard Style Selection: Gboard vs Samsung Keyboard
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Keyboard Layout & Aesthetic Style",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Switch between Google Gboard's clean pill keys and Samsung One UI's signature squircle keys with bottom voice key.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val styles = listOf(
                        "gboard" to "Gboard Mod Style",
                        "samsung" to "Samsung One UI Style"
                    )
                    styles.forEach { (styleKey, label) ->
                        val isSelected = keyboardStyle == styleKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surface
                                )
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { preferences.setKeyboardStyle(styleKey) }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Theme Tiles
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Keyboard Theme Palette",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                val themes = listOf(
                    Triple("dynamic", "Material You", Color(0xFF3872E0)),
                    Triple("charcoal", "Gboard Dark", Color(0xFF1E1F22)),
                    Triple("samsung_dark", "Samsung Dark", Color(0xFF1C1C1E)),
                    Triple("samsung_light", "Samsung Light", Color(0xFFF2F2F7)),
                    Triple("amoled", "Pure AMOLED", Color(0xFF000000)),
                    Triple("light", "Clean Light", Color(0xFFECEFF4)),
                    Triple("slate", "Indigo Slate", Color(0xFF171923)),
                    Triple("emerald", "Mint Emerald", Color(0xFF102019))
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    themes.chunked(2).forEach { rowThemes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowThemes.forEach { (key, name, previewColor) ->
                                val isSelected = currentTheme == key
                                val lightTile = key == "light" || key == "samsung_light"
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(previewColor)
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.3f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { preferences.setKeyboardTheme(key) }
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = name,
                                            color = if (lightTile) Color.Black else Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )

                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Layout, Power & Hints Toggles Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Low Power Mode Switch
                SettingSwitchRow(
                    icon = Icons.Default.BatterySaver,
                    title = "Low Power Mode",
                    subtitle = "Reduces audio sampling to 8 kHz & stops waveform animation",
                    checked = lowPowerMode,
                    tag = "toggle_low_power_mode",
                    onCheckedChange = { preferences.setLowPowerMode(it) }
                )

                // Keyboard Shortcut Hints Switch
                SettingSwitchRow(
                    icon = Icons.Default.TipsAndUpdates,
                    title = "Keyboard Shortcut Hints",
                    subtitle = "Displays contextual action tips above the keyboard toolbar",
                    checked = shortcutHintsEnabled,
                    tag = "toggle_shortcut_hints",
                    onCheckedChange = { preferences.setShortcutHintsEnabled(it) }
                )

                // Key Borders Switch
                SettingSwitchRow(
                    icon = Icons.Default.BorderAll,
                    title = "Key Borders",
                    subtitle = "Display distinct rounded borders around each key",
                    checked = showKeyBorders,
                    tag = "toggle_key_borders",
                    onCheckedChange = { preferences.setShowKeyBorders(it) }
                )

                // Number Row Switch
                SettingSwitchRow(
                    icon = Icons.Default.FormatListNumbered,
                    title = "Dedicated Number Row",
                    subtitle = "Always show 1-0 numbers above the QWERTY row",
                    checked = showNumberRow,
                    tag = "toggle_number_row",
                    onCheckedChange = { preferences.setShowNumberRow(it) }
                )
            }
        }

        // Haptics & Vibration Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingSwitchRow(
                    icon = Icons.Default.Vibration,
                    title = "Haptic Vibration on Keypress & Voice",
                    subtitle = "Master switch for tactile feedback on keys and voice events",
                    checked = vibrateEnabled,
                    tag = "toggle_haptics",
                    onCheckedChange = {
                        preferences.setVibrateEnabled(it)
                        if (it) testVibration(vibrationStrength)
                    }
                )

                if (vibrateEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Vibration Duration",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$vibrationStrength ms",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Slider(
                                value = vibrationStrength.toFloat(),
                                onValueChange = {
                                    preferences.setVibrationStrength(it.toInt())
                                },
                                onValueChangeFinished = {
                                    testVibration(preferences.getVibrationStrength())
                                },
                                valueRange = 10f..80f,
                                steps = 6
                            )
                        }

                        SettingSwitchRow(
                            icon = Icons.Default.Vibration,
                            title = "Recording Start Haptic",
                            subtitle = "Subtle pulse when microphone starts capturing audio",
                            checked = hapticRecordingStart,
                            tag = "toggle_haptic_recording_start",
                            onCheckedChange = {
                                preferences.setHapticRecordingStartEnabled(it)
                                if (it) testVibration((vibrationStrength + 10).coerceIn(15, 85))
                            }
                        )

                        SettingSwitchRow(
                            icon = Icons.Default.Vibration,
                            title = "Recording Stop Haptic",
                            subtitle = "Quick tap confirmation when recording stops",
                            checked = hapticRecordingStop,
                            tag = "toggle_haptic_recording_stop",
                            onCheckedChange = {
                                preferences.setHapticRecordingStopEnabled(it)
                                if (it) testVibration(vibrationStrength)
                            }
                        )

                        SettingSwitchRow(
                            icon = Icons.Default.Vibration,
                            title = "Transcription Success Haptic",
                            subtitle = "Double pulse when speech-to-text completes cleanly",
                            checked = hapticTranscriptionSuccess,
                            tag = "toggle_haptic_transcription_success",
                            onCheckedChange = {
                                preferences.setHapticTranscriptionSuccessEnabled(it)
                                if (it) testVibration(vibrationStrength)
                            }
                        )
                    }
                }
            }
        }

        // Transcription History Backup & Export Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_export_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Transcription History Export",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${transcriptions.size} transcriptions stored in Room database",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (transcriptions.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                viewModel.clearTranscriptions()
                                exportStatus = "Cleared saved transcription history."
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Clear History",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { csvExportLauncher.launch("voiceboard_history.csv") },
                        enabled = transcriptions.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export CSV", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = { txtExportLauncher.launch("voiceboard_history.txt") },
                        enabled = transcriptions.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_txt_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export TXT", fontSize = 12.sp)
                    }
                }

                AnimatedVisibility(visible = exportStatus != null) {
                    Text(
                        text = exportStatus ?: "",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Info & Compatibility Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )

                Column {
                    Text(
                        text = "Android 11+ Ready & Privacy First",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Zero tracking or telemetry. Audio is transcribed directly through your chosen voice provider.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 14.sp
                )
            }
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
