package com.example.keyboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.NoiseAware
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VoiceEngineType
import com.example.voice.VoiceStatus
import kotlin.math.sin

@Composable
fun VoiceInputOverlay(
    palette: KeyboardPalette,
    status: VoiceStatus,
    activeEngine: VoiceEngineType,
    activeLanguage: String = "en-US",
    liveText: String,
    amplitude: Float,
    dbLevel: Float,
    isMuted: Boolean,
    lowPowerMode: Boolean,
    aiNoiseSuppression: Boolean,
    canUndo: Boolean,
    onStartRecording: () -> Unit,
    onStopAndTranscribe: () -> Unit,
    onToggleMute: () -> Unit,
    onUndo: () -> Unit,
    onFallbackToLocal: () -> Unit = {},
    onCommitText: (String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDetecting = status is VoiceStatus.DetectingLanguage
    val isTranscribing = status is VoiceStatus.Transcribing
    val isListening = status is VoiceStatus.Listening
    val isSuccess = status is VoiceStatus.Success
    val isError = status is VoiceStatus.Error

    val successStatus = status as? VoiceStatus.Success
    val confidence = successStatus?.confidence ?: 0.92f
    val isFallbackListening = (status as? VoiceStatus.Listening)?.isFallback == true
    val isFallback = isFallbackListening || successStatus?.isFallback == true
    val confidencePct = (confidence * 100).toInt().coerceIn(0, 100)
    val confidenceColor = when {
        confidence >= 0.80f -> Color(0xFF10B981) // High confidence (Green)
        confidence >= 0.50f -> Color(0xFFF59E0B) // Moderate confidence (Amber)
        else -> Color(0xFFEF4444)                // Low confidence (Red)
    }

    val scrollState = rememberScrollState()

    val latestIsListening by rememberUpdatedState(isListening)
    val latestOnStart by rememberUpdatedState(onStartRecording)
    val latestOnStop by rememberUpdatedState(onStopAndTranscribe)

    LaunchedEffect(liveText) {
        if (liveText.isNotEmpty()) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("voice_input_overlay")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header: Status title, Engine Tag, Mode Badges, Close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.voicePillBackground)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (isFallback) "SpeechRecognizer" else activeEngine.shortBadge,
                            color = palette.voicePillTextColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (isFallback) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF3B82F6).copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "FALLBACK",
                                color = Color(0xFF2563EB),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.normalKeyBackground)
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = activeLanguage.uppercase(),
                            color = palette.keyTextColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = when {
                            isDetecting -> "Detecting language…"
                            isTranscribing -> "Transcribing…"
                            isListening && isMuted -> "Mic Muted"
                            isListening && isFallback -> "Local SpeechRecognizer…"
                            isListening -> "Listening…"
                            isSuccess -> "Done"
                            isError -> "Error"
                            else -> "Tap or Hold Mic"
                        },
                        color = if (isMuted && isListening) Color(0xFFF59E0B) else palette.keyTextColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (lowPowerMode) {
                        Icon(
                            imageVector = Icons.Default.BatterySaver,
                            contentDescription = "Low Power Mode Active",
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (aiNoiseSuppression) {
                        Icon(
                            imageVector = Icons.Default.NoiseAware,
                            contentDescription = "AI Noise Suppression Active",
                            tint = palette.waveformColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // Close / Cancel button
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(palette.specialKeyBackground)
                        .clickable { onCancel() }
                        .testTag("voice_close_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cancel Voice Input",
                        tint = palette.keyTextColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Real-Time Audio Waveform Visualizer + Volume Meter Overlay
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.topBarBackground)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isDetecting || isTranscribing -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = palette.waveformColor,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = if (isDetecting) {
                                        "Detecting language (first 3s)…"
                                    } else {
                                        "Sending audio to ${activeEngine.shortBadge}…"
                                    },
                                    color = palette.secondaryTextColor,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        lowPowerMode -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BatterySaver,
                                    contentDescription = null,
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isListening) {
                                        "Low Power Recording (8 kHz • Animation paused)"
                                    } else {
                                        "Low Power Mode Ready (8 kHz)"
                                    },
                                    color = palette.secondaryTextColor,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        else -> {
                            AudioWaveformCanvas(
                                amplitude = if (isListening && !isMuted) amplitude else 0.04f,
                                barColor = if (isMuted && isListening) Color(0xFFF59E0B) else palette.waveformColor,
                                isListening = isListening && !isMuted
                            )
                        }
                    }
                }

                // Real-time Voice Input Volume Meter Overlay when recording is active
                if (isListening) {
                    val meterFraction = if (isMuted) 0f else amplitude.coerceIn(0f, 1f)
                    val meterColor = when {
                        isMuted -> palette.secondaryTextColor.copy(alpha = 0.5f)
                        meterFraction > 0.80f -> Color(0xFFEF4444)
                        meterFraction > 0.50f -> Color(0xFFF59E0B)
                        else -> Color(0xFF10B981)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_volume_meter"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "Voice Input Volume",
                            tint = meterColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(palette.normalKeyBackground)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(meterFraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(meterColor)
                            )
                        }
                        Text(
                            text = if (isMuted) "MUTED" else "${dbLevel.toInt()} dB",
                            color = meterColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Transcribed Text Container with Visual Confidence Indicator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 5.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.normalKeyBackground)
                    .border(
                        width = if (isSuccess) 1.5.dp else 1.dp,
                        color = if (isSuccess) confidenceColor.copy(alpha = 0.75f) else palette.keyBorderColor,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                when {
                    liveText.isNotBlank() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isSuccess) {
                                // Visual Confidence Indicator (Signals accuracy returned by engine)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("voice_confidence_row"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(confidenceColor.copy(alpha = 0.16f))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                            .testTag("voice_confidence_indicator"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                confidence >= 0.80f -> Icons.Default.CheckCircle
                                                confidence >= 0.50f -> Icons.Default.Warning
                                                else -> Icons.Default.ErrorOutline
                                            },
                                            contentDescription = "Accuracy: $confidencePct%",
                                            tint = confidenceColor,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = when {
                                                isFallback -> "Local SpeechRecognizer • $confidencePct% accuracy"
                                                confidence >= 0.80f -> "High Accuracy • $confidencePct%"
                                                confidence >= 0.50f -> "Medium Accuracy • $confidencePct% (Verify)"
                                                else -> "Low Accuracy • $confidencePct% (Needs review)"
                                            },
                                            color = confidenceColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    if (successStatus?.latencyMs != null && successStatus.latencyMs > 0) {
                                        Text(
                                            text = "${successStatus.latencyMs}ms",
                                            color = palette.secondaryTextColor,
                                            fontSize = 10.sp
                                        )
                                    }
                                }

                                // Color-coded underline text signaling transcription accuracy
                                val annotatedWithUnderline = buildAnnotatedString {
                                    withStyle(
                                        style = SpanStyle(
                                            textDecoration = TextDecoration.Underline,
                                            color = palette.keyTextColor
                                        )
                                    ) {
                                        append(liveText)
                                    }
                                }

                                Text(
                                    text = annotatedWithUnderline,
                                    color = palette.keyTextColor,
                                    fontSize = 14.sp,
                                    lineHeight = 19.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("transcribed_text_display")
                                )
                            } else {
                                Text(
                                    text = liveText,
                                    color = palette.keyTextColor,
                                    fontSize = 14.sp,
                                    lineHeight = 19.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("transcribed_text_display")
                                )
                            }
                        }
                    }
                    isError -> {
                        val errorStatus = status as? VoiceStatus.Error
                        val errMsg = errorStatus?.message ?: "Transcription failed"
                        val canFallback = errorStatus?.canFallbackToLocal == true

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = errMsg,
                                color = Color(0xFFEF4444),
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )

                            if (canFallback) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(palette.actionKeyBackground)
                                        .clickable { onFallbackToLocal() }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                        .testTag("fallback_speech_recognizer_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhoneAndroid,
                                        contentDescription = "Use Android SpeechRecognizer",
                                        tint = palette.actionKeyTextColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Use Local Fallback (SpeechRecognizer)",
                                        color = palette.actionKeyTextColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        Text(
                            text = when {
                                isListening && isMuted -> "Microphone stream paused. Tap Unmute to resume speaking."
                                isListening -> "Speak naturally… Release Hold or tap Stop when finished."
                                else -> "Tap Mic to toggle recording, or Hold & Release for push-to-talk."
                            },
                            color = palette.secondaryTextColor,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 12.dp)
                        )
                    }
                }
            }

            // Bottom Actions: Mute, Undo, Tap/Hold Record, Insert
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Quick-Toggle Mute Button during active recording
                    if (isListening) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (isMuted) Color(0xFFF59E0B) else palette.specialKeyBackground
                                )
                                .clickable { onToggleMute() }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("overlay_mute_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = if (isMuted) "Unmute Mic" else "Mute Mic",
                                tint = if (isMuted) Color.White else palette.keyTextColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isMuted) "Unmute" else "Mute",
                                color = if (isMuted) Color.White else palette.keyTextColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Undo Last Insertion Button
                    if (canUndo) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(palette.specialKeyBackground)
                                .clickable { onUndo() }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("overlay_undo_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo Last Insertion",
                                tint = palette.actionKeyBackground,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Undo",
                                color = palette.keyTextColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Right Group: Tap/Hold Record Button + Insert Button
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isDetecting && !isTranscribing) {
                        // Tap-to-record OR Long-press-to-record, release-to-stop button
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (isListening) Color(0xFFEF4444) else palette.actionKeyBackground
                                )
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        val fastUp = withTimeoutOrNull(280L) {
                                            waitForUpOrCancellation()
                                        }
                                        if (fastUp != null) {
                                            // Short tap toggles
                                            if (latestIsListening) {
                                                latestOnStop()
                                            } else {
                                                latestOnStart()
                                            }
                                        } else {
                                            // Long press -> start if idle, release -> stop & transcribe
                                            if (!latestIsListening) {
                                                latestOnStart()
                                            }
                                            waitForUpOrCancellation()
                                            latestOnStop()
                                        }
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("record_hold_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = if (isListening) "Stop Recording" else "Tap or Hold to Record",
                                tint = if (isListening) Color.White else palette.actionKeyTextColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isListening) "Done" else "Tap / Hold",
                                color = if (isListening) Color.White else palette.actionKeyTextColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    val canInsert = liveText.isNotBlank()
                    if (canInsert) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFF10B981))
                                .clickable { onCommitText(liveText) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("overlay_insert_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Insert Text",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Insert",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AudioWaveformCanvas(
    amplitude: Float,
    barColor: Color,
    isListening: Boolean,
    modifier: Modifier = Modifier
) {
    val phaseAnim = remember { Animatable(0f) }

    LaunchedEffect(isListening) {
        if (isListening) {
            phaseAnim.animateTo(
                targetValue = (2 * Math.PI).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(1200, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                )
            )
        } else {
            phaseAnim.snapTo(0f)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val barCount = 28
        val spacing = 3.dp.toPx()
        val totalSpacing = spacing * (barCount - 1)
        val barWidth = (size.width - totalSpacing) / barCount
        val maxHeight = size.height * 0.9f
        val minHeight = 4.dp.toPx()

        for (i in 0 until barCount) {
            val progress = i.toFloat() / barCount
            val waveModifier = if (isListening) {
                (sin(progress * 4 * Math.PI + phaseAnim.value).toFloat() + 1f) / 2f
            } else {
                0.2f
            }

            val dynamicHeight = (minHeight + (maxHeight - minHeight) * amplitude * (0.4f + 0.6f * waveModifier))
                .coerceIn(minHeight, maxHeight)

            val x = i * (barWidth + spacing)
            val y = (size.height - dynamicHeight) / 2f

            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, dynamicHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
