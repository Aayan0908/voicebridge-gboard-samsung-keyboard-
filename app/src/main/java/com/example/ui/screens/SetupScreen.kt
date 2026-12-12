package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.example.ui.components.VoiceEngineConfigBottomSheet
import com.example.ui.components.VoiceProviderSelector
import com.example.ui.components.VoiceProviderSelectorStyle
import com.example.ui.components.VoiceRecordButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.VoiceBoardPreferences
import com.example.ui.VoiceBoardViewModel
import com.example.voice.VoiceManager
import com.example.voice.VoiceStatus

@Composable
fun SetupScreen(
    preferences: VoiceBoardPreferences,
    viewModel: VoiceBoardViewModel,
    hasMicPermission: Boolean = ContextCompat.checkSelfPermission(
        LocalContext.current,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED,
    onRequestMicPermission: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var isKeyboardEnabled by remember { mutableStateOf(false) }
    var isKeyboardSelected by remember { mutableStateOf(false) }
    var localMicGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val effectiveMicPermission = hasMicPermission || localMicGranted

    val fallbackMicLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        localMicGranted = granted
    }

    val requestPermissionAction = {
        if (onRequestMicPermission != {}) {
            onRequestMicPermission()
        } else {
            fallbackMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun refreshImeStatus() {
        val packageName = context.packageName
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager

        val enabledList = imm?.enabledInputMethodList ?: emptyList()
        isKeyboardEnabled = enabledList.any { it.packageName == packageName }

        isKeyboardSelected = try {
            val defaultIme = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD
            ) ?: ""
            defaultIme.contains(packageName)
        } catch (e: SecurityException) {
            isKeyboardEnabled
        } catch (e: Exception) {
            false
        }

        localMicGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(Unit) {
        refreshImeStatus()
    }

    val voiceManager = remember { VoiceManager(context, scope) }
    val voiceStatus by voiceManager.statusFlow.collectAsStateWithLifecycle()
    val voiceAmplitude by voiceManager.amplitudeFlow.collectAsStateWithLifecycle()
    val voiceDbLevel by voiceManager.dbLevelFlow.collectAsStateWithLifecycle()
    val isMuted by voiceManager.isMutedFlow.collectAsStateWithLifecycle()
    val liveVoiceText by voiceManager.liveTextFlow.collectAsStateWithLifecycle()
    val activeEngine by preferences.activeEngineFlow.collectAsStateWithLifecycle()
    val lowPowerMode by preferences.lowPowerModeFlow.collectAsStateWithLifecycle()
    val transcriptions by viewModel.transcriptions.collectAsStateWithLifecycle()

    var sandboxText by remember {
        mutableStateOf("Testing VoiceBoard Gboard mod with custom voice engines!")
    }
    var searchText by remember { mutableStateOf("") }
    var showEngineConfigSheet by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Banner Card
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "VoiceBoard",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "VoiceBoard Gboard Mod",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Gboard look & feel with 3rd-party voice input",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // Setup Steps Section
        Text(
            text = "Setup Checklist",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        // Step 1: Enable Keyboard
        SetupStepCard(
            stepNumber = "1",
            title = "Enable Keyboard",
            description = "Activate VoiceBoard in Android's on-screen keyboard settings",
            isComplete = isKeyboardEnabled,
            buttonText = if (isKeyboardEnabled) "Enabled" else "Open Settings",
            icon = Icons.Default.Keyboard,
            onAction = {
                val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            }
        )

        // Step 2: Set as Default
        SetupStepCard(
            stepNumber = "2",
            title = "Select VoiceBoard",
            description = "Switch your active keyboard to VoiceBoard",
            isComplete = isKeyboardSelected,
            buttonText = if (isKeyboardSelected) "Active" else "Switch Keyboard",
            icon = Icons.Default.Speed,
            onAction = {
                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showInputMethodPicker()
            }
        )

        // Step 3: Microphone Permission
        SetupStepCard(
            stepNumber = "3",
            title = "Microphone Permission",
            description = "Needed for audio recording and speech-to-text dictation",
            isComplete = effectiveMicPermission,
            buttonText = if (effectiveMicPermission) "Granted" else "Grant Permission",
            icon = Icons.Default.Security,
            onAction = {
                requestPermissionAction()
            }
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Samsung Keyboard & Gboard Coexistence Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Keyboard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Samsung Keyboard & Gboard Compatibility",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "VoiceBoard works alongside both Samsung Keyboard and Gboard. You can switch between them at any time using the globe icon on the keyboard toolbar or the button below.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                            imm?.showInputMethodPicker()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Switch Active Keyboard", fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Direct In-App Voice Benchmark Card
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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Direct Voice Engine Test",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Engine: ${activeEngine.displayName}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = { showEngineConfigSheet = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("open_engine_config_sheet_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Configure API Keys and Endpoints",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("API Keys", fontSize = 11.sp)
                    }
                }

                // Quick Engine Selector Dropdown (Tabs / Dropdown / Cards supported)
                VoiceProviderSelector(
                    selectedEngine = activeEngine,
                    onEngineSelected = { preferences.setActiveEngine(it) },
                    style = VoiceProviderSelectorStyle.DROPDOWN,
                    allowStyleToggle = true
                )

                // Dedicated Voice Recording Button with Live Waveform & Mic Permission Handling
                val isListening = voiceManager.isRecording
                val isProcessing = voiceStatus is VoiceStatus.DetectingLanguage || voiceStatus is VoiceStatus.Transcribing
                VoiceRecordButton(
                    isRecording = isListening,
                    isProcessing = isProcessing,
                    amplitude = voiceAmplitude,
                    dbLevel = voiceDbLevel,
                    isMuted = isMuted,
                    lowPowerMode = lowPowerMode,
                    externalMicPermission = effectiveMicPermission,
                    onPermissionResult = { granted ->
                        localMicGranted = granted
                    },
                    onStartRecording = {
                        voiceManager.startListening { text ->
                            if (text.isNotBlank()) {
                                sandboxText = if (sandboxText.isBlank()) text else "$sandboxText $text"
                            }
                        }
                    },
                    onStopRecording = {
                        voiceManager.stopAndTranscribe { text ->
                            if (text.isNotBlank()) {
                                sandboxText = if (sandboxText.isBlank()) text else "$sandboxText $text"
                            }
                        }
                    },
                    onToggleMute = { voiceManager.toggleMute() }
                )

                if (liveVoiceText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = liveVoiceText,
                            modifier = Modifier.padding(10.dp),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (voiceStatus is VoiceStatus.Success) {
                    val success = voiceStatus as VoiceStatus.Success
                    val confPct = (success.confidence * 100).toInt().coerceIn(0, 100)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Success",
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Transcribed in ${success.latencyMs} ms • ${success.engine.shortBadge} • $confPct% confidence" +
                                (success.detectedLanguage?.let { " • $it" } ?: ""),
                            fontSize = 11.sp,
                            color = Color(0xFF10B981),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (voiceStatus is VoiceStatus.Error) {
                    val err = (voiceStatus as VoiceStatus.Error).message
                    Text(
                        text = err,
                        fontSize = 12.sp,
                        color = Color(0xFFEF4444)
                    )
                }

                if (transcriptions.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenHistory() }
                            .testTag("setup_open_history_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = "Saved History",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${transcriptions.size} saved transcriptions in Room History",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Review",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Live Typing Sandbox Section
        Text(
            text = "Interactive Typing Sandbox",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        OutlinedTextField(
            value = sandboxText,
            onValueChange = { sandboxText = it },
            label = { Text("Multi-line Text Field (tap to type)") },
            placeholder = { Text("Tap here to bring up VoiceBoard...") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 6,
            shape = RoundedCornerShape(12.dp),
            trailingIcon = {
                if (sandboxText.isNotEmpty()) {
                    IconButton(onClick = { sandboxText = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            }
        )

        OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            label = { Text("Search Query Field") },
            placeholder = { Text("Dictate or type search terms...") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = "Search")
            },
            shape = RoundedCornerShape(12.dp)
        )
    }

    if (showEngineConfigSheet) {
        VoiceEngineConfigBottomSheet(
            preferences = preferences,
            onDismiss = { showEngineConfigSheet = false }
        )
    }
}

@Composable
private fun SetupStepCard(
    stepNumber: String,
    title: String,
    description: String,
    isComplete: Boolean,
    buttonText: String,
    icon: ImageVector,
    onAction: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isComplete) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (isComplete) Color(0xFF10B981).copy(alpha = 0.15f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isComplete) Icons.Default.CheckCircle else icon,
                        contentDescription = title,
                        tint = if (isComplete) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column {
                    Text(
                        text = "$stepNumber. $title",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = description,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (isComplete) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Complete",
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = buttonText,
                        color = Color(0xFF10B981),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(text = buttonText, fontSize = 12.sp)
                }
            }
        }
    }
}
