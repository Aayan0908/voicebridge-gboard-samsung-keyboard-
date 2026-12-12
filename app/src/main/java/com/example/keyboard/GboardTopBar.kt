package com.example.keyboard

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicNone
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.sin
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.QuickPhrase
import com.example.data.ToolbarAction
import com.example.data.VoiceEngineType

@Composable
fun GboardTopBar(
    palette: KeyboardPalette,
    activeEngine: VoiceEngineType,
    activeLanguage: String,
    topLanguages: List<String>,
    isListening: Boolean,
    isMuted: Boolean,
    canUndo: Boolean,
    isHistoryActive: Boolean = false,
    lowPowerMode: Boolean,
    shortcutHintsEnabled: Boolean,
    toolbarOrder: List<String>,
    quickPhrases: List<QuickPhrase>,
    voiceAmplitude: Float = 0f,
    voiceDbLevel: Float = 0f,
    onCycleEngine: () -> Unit,
    onCycleLanguage: () -> Unit,
    onMicClick: () -> Unit,
    onStartPushToTalk: () -> Unit,
    onStopPushToTalk: () -> Unit,
    onToggleMute: () -> Unit,
    onUndo: () -> Unit,
    onHistoryClick: () -> Unit,
    onPhrasesClick: () -> Unit,
    onInsertQuickPhrase: (QuickPhrase) -> Unit,
    onEmojiClick: () -> Unit,
    onClipboardClick: () -> Unit,
    onSwitchIme: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val animatedPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val pulseScale = if (isListening && !lowPowerMode && !isMuted) animatedPulse else 1f

    val micButtonColor by animateColorAsState(
        targetValue = when {
            isListening && isMuted -> Color(0xFFF59E0B)
            isListening -> Color(0xFFEF4444)
            else -> palette.actionKeyBackground
        },
        label = "mic_color"
    )

    val latestIsListening by rememberUpdatedState(isListening)
    val latestOnMicClick by rememberUpdatedState(onMicClick)
    val latestOnStartPush by rememberUpdatedState(onStartPushToTalk)
    val latestOnStopPush by rememberUpdatedState(onStopPushToTalk)

    val phraseMap = quickPhrases.associateBy { it.id }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.topBarBackground)
    ) {
        // Optional Keyboard Shortcut Hints Banner
        AnimatedVisibility(visible = shortcutHintsEnabled) {
            val hintMessage = when {
                isListening && isMuted -> "Mic muted • Tap Mute again to resume audio stream"
                isListening -> "Recording • Release Hold or tap Stop to transcribe • Tap Mute to pause mic"
                canUndo -> "Tip: Tap Undo to revert last insertion • Tap $activeLanguage to switch top-3 languages"
                else -> "Tip: Tap $activeLanguage to cycle (${topLanguages.joinToString("/")}) • Hold Voice for push-to-talk"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.voicePillBackground.copy(alpha = 0.55f))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
                    .testTag("toolbar_shortcut_hints"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = palette.voicePillTextColor,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = hintMessage,
                    color = palette.voicePillTextColor,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Animated Real-Time Audio Waveform Visualizer inside Microphone Recording Toolbar
        AnimatedVisibility(
            visible = isListening,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isMuted) Color(0xFFF59E0B).copy(alpha = 0.14f)
                        else Color(0xFFEF4444).copy(alpha = 0.12f)
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("toolbar_voice_waveform"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isMuted) Color(0xFFF59E0B) else Color(0xFFEF4444))
                )
                Text(
                    text = if (isMuted) "MUTED" else "REC",
                    color = if (isMuted) Color(0xFFF59E0B) else Color(0xFFEF4444),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (lowPowerMode) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (isMuted) Color(0xFFF59E0B).copy(alpha = 0.5f)
                                    else palette.actionKeyBackground.copy(alpha = 0.7f)
                                )
                        )
                    } else {
                        ToolbarAudioWaveform(
                            amplitude = if (isMuted) 0.04f else voiceAmplitude,
                            barColor = if (isMuted) Color(0xFFF59E0B) else Color(0xFFEF4444),
                            isAnimating = isListening && !isMuted,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Text(
                    text = if (isMuted) "-- dB" else "${voiceDbLevel.toInt()} dB",
                    color = palette.secondaryTextColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Scrollable & Reorderable Toolbar Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp)
                .testTag("reorderable_toolbar"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val itemsToRender = toolbarOrder.ifEmpty { ToolbarAction.defaultOrder }

            itemsToRender.forEach { itemId ->
                when {
                    itemId == ToolbarAction.ENGINE.id -> {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.voicePillBackground)
                                .clickable { onCycleEngine() }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("toolbar_engine"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = "Cycle Voice Engine",
                                tint = palette.voicePillTextColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = activeEngine.shortBadge,
                                color = palette.voicePillTextColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    itemId == ToolbarAction.LANGUAGE.id -> {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.normalKeyBackground)
                                .clickable { onCycleLanguage() }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                .testTag("toolbar_language"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = "Quick-Switch Language ($activeLanguage)",
                                tint = palette.voicePillTextColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = activeLanguage.uppercase(),
                                color = palette.keyTextColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    itemId == ToolbarAction.VOICE.id -> {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(micButtonColor)
                                .scale(pulseScale)
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        val upFast = withTimeoutOrNull(280L) {
                                            waitForUpOrCancellation()
                                        }
                                        if (upFast != null) {
                                            latestOnMicClick()
                                        } else {
                                            if (!latestIsListening) {
                                                latestOnStartPush()
                                            }
                                            waitForUpOrCancellation()
                                            latestOnStopPush()
                                        }
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                                .testTag("toolbar_voice"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = if (isListening) "Stop Dictation" else "Voice Input (Tap or Hold)",
                                    tint = palette.actionKeyTextColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                if (isListening && !lowPowerMode && !isMuted) {
                                    ToolbarAudioWaveform(
                                        amplitude = voiceAmplitude,
                                        barColor = palette.actionKeyTextColor,
                                        isAnimating = true,
                                        barCount = 5,
                                        modifier = Modifier
                                            .width(22.dp)
                                            .height(14.dp)
                                            .testTag("toolbar_voice_mini_waveform")
                                    )
                                }
                                Text(
                                    text = if (isListening) "Stop" else "Voice",
                                    color = palette.actionKeyTextColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    itemId == ToolbarAction.MUTE.id -> {
                        val muteTint = when {
                            isMuted -> Color(0xFFEF4444)
                            isListening -> palette.actionKeyBackground
                            else -> palette.secondaryTextColor
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isMuted) Color(0xFFEF4444).copy(alpha = 0.16f)
                                    else Color.Transparent
                                )
                                .clickable(enabled = isListening) { onToggleMute() }
                                .alpha(if (isListening || isMuted) 1f else 0.45f)
                                .testTag("toolbar_mute"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.Default.MicOff else Icons.Default.MicNone,
                                contentDescription = if (isMuted) "Unmute Microphone" else "Mute Microphone",
                                tint = muteTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    itemId == ToolbarAction.UNDO.id -> {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable(enabled = canUndo) { onUndo() }
                                .alpha(if (canUndo) 1f else 0.35f)
                                .testTag("toolbar_undo"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo Last Insertion",
                                tint = if (canUndo) palette.actionKeyBackground else palette.secondaryTextColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    itemId == ToolbarAction.HISTORY.id -> {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isHistoryActive) palette.actionKeyBackground else palette.normalKeyBackground)
                                .clickable { onHistoryClick() }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("toolbar_history"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "Transcription History Tab",
                                tint = if (isHistoryActive) palette.actionKeyTextColor else palette.voicePillTextColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "History",
                                color = if (isHistoryActive) palette.actionKeyTextColor else palette.keyTextColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    itemId == ToolbarAction.PHRASES.id -> {
                        TopBarIconButton(
                            icon = Icons.Default.Bolt,
                            contentDescription = "Quick Phrases",
                            tint = palette.secondaryTextColor,
                            onClick = onPhrasesClick,
                            modifier = Modifier.testTag("toolbar_phrases")
                        )
                    }

                    itemId == ToolbarAction.CLIPBOARD.id -> {
                        TopBarIconButton(
                            icon = Icons.Default.ContentPaste,
                            contentDescription = "Clipboard",
                            tint = palette.secondaryTextColor,
                            onClick = onClipboardClick,
                            modifier = Modifier.testTag("toolbar_clipboard")
                        )
                    }

                    itemId == ToolbarAction.EMOJI.id -> {
                        TopBarIconButton(
                            icon = Icons.Default.Mood,
                            contentDescription = "Emojis",
                            tint = palette.secondaryTextColor,
                            onClick = onEmojiClick,
                            modifier = Modifier.testTag("toolbar_emoji")
                        )
                    }

                    itemId == ToolbarAction.SWITCH_IME.id -> {
                        TopBarIconButton(
                            icon = Icons.Default.Language,
                            contentDescription = "Switch Keyboard",
                            tint = palette.secondaryTextColor,
                            onClick = onSwitchIme,
                            modifier = Modifier.testTag("toolbar_switch_ime")
                        )
                    }

                    itemId == ToolbarAction.SETTINGS.id -> {
                        TopBarIconButton(
                            icon = Icons.Default.Settings,
                            contentDescription = "VoiceBoard Settings",
                            tint = palette.secondaryTextColor,
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("toolbar_settings")
                        )
                    }

                    itemId.startsWith("phrase:") -> {
                        val phraseId = itemId.removePrefix("phrase:")
                        val phrase = phraseMap[phraseId]
                        if (phrase != null) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.normalKeyBackground)
                                    .clickable { onInsertQuickPhrase(phrase) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("toolbar_phrase_$phraseId"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = palette.voicePillTextColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = phrase.label,
                                    color = palette.keyTextColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBarIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun ToolbarAudioWaveform(
    amplitude: Float,
    barColor: Color,
    isAnimating: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 24
) {
    val phaseAnim = remember { Animatable(0f) }

    LaunchedEffect(isAnimating) {
        if (isAnimating) {
            phaseAnim.animateTo(
                targetValue = (2 * Math.PI).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(900, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                )
            )
        } else {
            phaseAnim.snapTo(0f)
        }
    }

    Canvas(modifier = modifier) {
        val safeCount = barCount.coerceAtLeast(3)
        val spacing = 2.dp.toPx()
        val totalSpacing = spacing * (safeCount - 1)
        val barWidth = ((size.width - totalSpacing) / safeCount).coerceAtLeast(1.5f)
        val maxHeight = size.height * 0.92f
        val minHeight = 3.dp.toPx().coerceAtMost(maxHeight)
        val normalizedAmp = amplitude.coerceIn(0.05f, 1f)

        for (i in 0 until safeCount) {
            val progress = i.toFloat() / safeCount
            val wave = if (isAnimating) {
                (sin(progress * 4.0 * Math.PI + phaseAnim.value).toFloat() + 1f) / 2f
            } else {
                0.25f
            }
            val barHeight = (minHeight + (maxHeight - minHeight) * normalizedAmp * (0.35f + 0.65f * wave))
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
