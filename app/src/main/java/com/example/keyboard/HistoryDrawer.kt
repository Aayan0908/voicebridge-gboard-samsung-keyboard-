package com.example.keyboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.TranscriptionEntity
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryDrawer(
    palette: KeyboardPalette,
    transcriptions: List<TranscriptionEntity>,
    onInsertText: (String) -> Unit,
    onDeleteItem: (TranscriptionEntity) -> Unit,
    onClearAll: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var copiedId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(copiedId) {
        if (copiedId != null) {
            delay(1400)
            copiedId = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .testTag("history_drawer")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(palette.topBarBackground)
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                        contentDescription = "Back",
                        tint = palette.keyTextColor,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = palette.voicePillTextColor,
                    modifier = Modifier.size(16.dp)
                )

                Text(
                    text = "Voice History (${transcriptions.size})",
                    color = palette.keyTextColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (transcriptions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onClearAll() }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Clear All History",
                        tint = palette.secondaryTextColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Clear",
                        color = palette.secondaryTextColor,
                        fontSize = 11.sp
                    )
                }
            }
        }

        if (transcriptions.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No saved voice transcriptions yet.\nDictate to see items with confidence scores here.",
                    color = palette.secondaryTextColor,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(
                    items = transcriptions,
                    key = { it.id }
                ) { item ->
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            if (value == SwipeToDismissBoxValue.EndToStart) {
                                onDeleteItem(item)
                                true
                            } else {
                                false
                            }
                        }
                    )

                    SwipeToDismissBox(
                        state = dismissState,
                        enableDismissFromStartToEnd = false,
                        enableDismissFromEndToStart = true,
                        backgroundContent = {
                            val bgColor by animateColorAsState(
                                targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                                    Color(0xFFEF4444)
                                } else {
                                    Color(0xFFEF4444).copy(alpha = 0.65f)
                                },
                                label = "swipe_delete_bg"
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bgColor)
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Transcription",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    ) {
                        HistoryItemCard(
                            palette = palette,
                            item = item,
                            isCopied = copiedId == item.id,
                            onCopy = {
                                val clipMgr = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipMgr?.setPrimaryClip(ClipData.newPlainText("VoiceBoard Transcription", item.text))
                                copiedId = item.id
                            },
                            onClick = { onInsertText(item.text) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryItemCard(
    palette: KeyboardPalette,
    item: TranscriptionEntity,
    isCopied: Boolean,
    onCopy: () -> Unit,
    onClick: () -> Unit
) {
    val confidencePct = (item.confidence * 100).toInt().coerceIn(0, 100)
    val confidenceColor = when {
        item.confidence >= 0.80f -> Color(0xFF10B981) // High confidence (Green)
        item.confidence >= 0.50f -> Color(0xFFF59E0B) // Medium confidence (Amber)
        else -> Color(0xFFEF4444)                     // Low confidence (Red - needs review)
    }
    val confidenceIcon = when {
        item.confidence >= 0.80f -> Icons.Default.CheckCircle
        item.confidence >= 0.50f -> Icons.Default.Warning
        else -> Icons.Default.ErrorOutline
    }
    val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(item.timestamp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(8.dp))
            .background(palette.normalKeyBackground)
            .clickable { onClick() }
            .testTag("history_item_${item.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Color-coded confidence indicator bar on left edge
        Box(
            modifier = Modifier
                .width(5.dp)
                .fillMaxHeight()
                .background(confidenceColor)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val annotatedText = buildAnnotatedString {
                withStyle(
                    style = SpanStyle(
                        textDecoration = TextDecoration.Underline,
                        color = palette.keyTextColor
                    )
                ) {
                    append(item.text)
                }
            }
            Text(
                text = annotatedText,
                color = palette.keyTextColor,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${item.engineName} • ${item.language} • $timeStr",
                        color = palette.secondaryTextColor,
                        fontSize = 10.sp
                    )
                }

                // Confidence pill badge + quick copy button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(confidenceColor.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = confidenceIcon,
                            contentDescription = "Confidence $confidencePct%",
                            tint = confidenceColor,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "$confidencePct%",
                            color = confidenceColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(palette.specialKeyBackground)
                            .clickable { onCopy() }
                            .testTag("history_drawer_copy_${item.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                            contentDescription = if (isCopied) "Copied" else "Copy transcription",
                            tint = if (isCopied) Color(0xFF10B981) else palette.keyTextColor,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}
