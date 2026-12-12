package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.sin

/**
 * Pure helper to determine whether hardware recording can proceed.
 */
fun canStartVoiceRecording(hasMicPermission: Boolean, isBusy: Boolean): Boolean {
    return hasMicPermission && !isBusy
}

/**
 * Dedicated Material 3 voice recording button component featuring:
 * - Self-contained runtime [Manifest.permission.RECORD_AUDIO] check, request launcher,
 *   lifecycle ON_RESUME refresh, and rationale / App Settings dialog.
 * - Pulsing recording halo and live audio waveform canvas driven by real-time microphone amplitude.
 * - Real-time dB meter, mute toggle, and low-power mode fallback.
 */
@Composable
fun VoiceRecordButton(
    isRecording: Boolean,
    isProcessing: Boolean,
    amplitude: Float,
    dbLevel: Float,
    isMuted: Boolean,
    lowPowerMode: Boolean = false,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onToggleMute: (() -> Unit)? = null,
    externalMicPermission: Boolean? = null,
    onPermissionResult: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var localHasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val hasMicPermission = (externalMicPermission ?: false) || localHasPermission

    var showRationaleDialog by remember { mutableStateOf(false) }
    var isPermanentlyDenied by remember { mutableStateOf(false) }
    var startAfterGrant by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        localHasPermission = granted
        onPermissionResult(granted)
        if (granted) {
            isPermanentlyDenied = false
            showRationaleDialog = false
            if (startAfterGrant) {
                startAfterGrant = false
                onStartRecording()
            }
        } else {
            startAfterGrant = false
            val activity = context as? Activity
            if (activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.RECORD_AUDIO
                )
            ) {
                isPermanentlyDenied = true
            }
        }
    }

    // Keep permission state synced when returning from Android App Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                localHasPermission = granted
                onPermissionResult(granted)
                if (granted) {
                    isPermanentlyDenied = false
                    showRationaleDialog = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun requestMicAccess(autoStartOnGrant: Boolean) {
        startAfterGrant = autoStartOnGrant
        val activity = context as? Activity
        if (activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.RECORD_AUDIO
            )
        ) {
            showRationaleDialog = true
        } else if (isPermanentlyDenied) {
            openDeviceAppSettings(context)
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "voice_record_pulse")
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )

    val buttonContainerColor by animateColorAsState(
        targetValue = when {
            !hasMicPermission -> MaterialTheme.colorScheme.errorContainer
            isRecording && isMuted -> Color(0xFFF59E0B)
            isRecording -> MaterialTheme.colorScheme.error
            isProcessing -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.primary
        },
        label = "record_btn_color"
    )

    val buttonContentColor by animateColorAsState(
        targetValue = when {
            !hasMicPermission -> MaterialTheme.colorScheme.onErrorContainer
            isRecording && isMuted -> Color.Black
            isRecording -> MaterialTheme.colorScheme.onError
            isProcessing -> MaterialTheme.colorScheme.onSecondaryContainer
            else -> MaterialTheme.colorScheme.onPrimary
        },
        label = "record_btn_content"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = if (isRecording) 1.5.dp else 1.dp,
                    color = when {
                        !hasMicPermission -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                        isRecording && isMuted -> Color(0xFFF59E0B)
                        isRecording -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.outlineVariant
                    },
                    shape = RoundedCornerShape(16.dp)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Circular M3 Record / Stop / Permission Action Button (56dp touch target)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(60.dp)
                ) {
                    if (isRecording && !lowPowerMode && !isMuted) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .scale(haloScale)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.22f))
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(buttonContainerColor)
                            .clickable(
                                enabled = !isProcessing,
                                role = Role.Button
                            ) {
                                when {
                                    !hasMicPermission -> requestMicAccess(autoStartOnGrant = true)
                                    isRecording -> onStopRecording()
                                    else -> onStartRecording()
                                }
                            }
                            .testTag("voice_record_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            isProcessing -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp,
                                    color = buttonContentColor
                                )
                            }
                            !hasMicPermission -> {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Grant Microphone Permission",
                                    tint = buttonContentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            isRecording -> {
                                Icon(
                                    imageVector = Icons.Default.Stop,
                                    contentDescription = "Stop Voice Recording",
                                    tint = buttonContentColor,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "Start Voice Recording",
                                    tint = buttonContentColor,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }

                // Live Audio Waveform & Status Column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                !hasMicPermission -> "Microphone Permission Needed"
                                isProcessing -> "Transcribing Audio..."
                                isRecording && isMuted -> "Microphone Muted"
                                isRecording -> "Listening • Live Audio"
                                else -> "Tap Mic to Record"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                !hasMicPermission -> MaterialTheme.colorScheme.error
                                isRecording && !isMuted -> MaterialTheme.colorScheme.error
                                isRecording && isMuted -> Color(0xFFD97706)
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )

                        if (isRecording) {
                            Text(
                                text = if (isMuted) "MUTED" else "${dbLevel.toInt()} dB",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("voice_record_db_label")
                            )
                        }
                    }

                    // Embedded Live Audio Waveform Visualization
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("voice_record_waveform"),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            !hasMicPermission -> {
                                Text(
                                    text = "Tap the lock button to allow microphone access",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("voice_record_permission_badge")
                                )
                            }
                            lowPowerMode && isRecording -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BatterySaver,
                                        contentDescription = null,
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Low Power Recording (8 kHz)",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            else -> {
                                LiveRecordWaveformCanvas(
                                    amplitude = if (isMuted) 0.04f else amplitude,
                                    barColor = when {
                                        isRecording && isMuted -> Color(0xFFF59E0B)
                                        isRecording -> MaterialTheme.colorScheme.error
                                        isProcessing -> MaterialTheme.colorScheme.secondary
                                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    },
                                    isActive = isRecording && !isMuted,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                // Mute button when actively recording
                AnimatedVisibility(visible = isRecording && onToggleMute != null) {
                    IconButton(
                        onClick = { onToggleMute?.invoke() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (isMuted) Color(0xFFF59E0B).copy(alpha = 0.18f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .testTag("voice_record_mute_button")
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Default.MicOff else Icons.Default.GraphicEq,
                            contentDescription = if (isMuted) "Unmute Microphone" else "Mute Microphone",
                            tint = if (isMuted) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Real-time amplitude progress bar while recording
        AnimatedVisibility(
            visible = isRecording,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            LinearProgressIndicator(
                progress = { if (isMuted) 0f else amplitude.coerceIn(0f, 1f) },
                color = if (isMuted) Color(0xFFF59E0B) else MaterialTheme.colorScheme.error,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .testTag("voice_record_level_bar")
            )
        }
    }

    if (showRationaleDialog) {
        AlertDialog(
            onDismissRequest = {
                showRationaleDialog = false
                startAfterGrant = false
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "Microphone Permission Required",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = "VoiceBoard needs microphone access to capture your speech and visualize real-time audio levels when recording.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRationaleDialog = false
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    modifier = Modifier.testTag("voice_record_dialog_allow")
                ) {
                    Text("Allow Mic")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showRationaleDialog = false
                        startAfterGrant = false
                    },
                    modifier = Modifier.testTag("voice_record_dialog_cancel")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun LiveRecordWaveformCanvas(
    amplitude: Float,
    barColor: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val phaseAnim = remember { Animatable(0f) }

    LaunchedEffect(isActive) {
        if (isActive) {
            phaseAnim.animateTo(
                targetValue = (2 * Math.PI).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(1000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                )
            )
        } else {
            phaseAnim.snapTo(0f)
        }
    }

    Canvas(modifier = modifier) {
        val barCount = 26
        val spacing = 2.5.dp.toPx()
        val totalSpacing = spacing * (barCount - 1)
        val barWidth = ((size.width - totalSpacing) / barCount).coerceAtLeast(1.5f)
        val maxHeight = size.height * 0.92f
        val minHeight = 3.dp.toPx().coerceAtMost(maxHeight)
        val level = if (isActive) amplitude.coerceIn(0.08f, 1f) else 0.14f

        for (i in 0 until barCount) {
            val progress = i.toFloat() / barCount
            val wave = if (isActive) {
                (sin(progress * 4.0 * Math.PI + phaseAnim.value).toFloat() + 1f) / 2f
            } else {
                0.2f + 0.15f * sin(progress * 2.0 * Math.PI).toFloat()
            }
            val barHeight = (minHeight + (maxHeight - minHeight) * level * (0.35f + 0.65f * wave))
                .coerceIn(minHeight, maxHeight)
            val x = i * (barWidth + spacing)
            val y = (size.height - barHeight) / 2f

            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

private fun openDeviceAppSettings(context: Context) {
    try {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
