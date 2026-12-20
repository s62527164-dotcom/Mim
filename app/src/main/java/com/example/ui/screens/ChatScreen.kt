package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.data.model.AssistantPhase
import com.example.data.model.JarvisSettings
import com.example.ui.components.CyberStatusBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.JarvisVoiceVisualizer
import com.example.ui.theme.JarvisTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatScreen(
    messages: List<ChatMessageEntity>,
    streamingReply: String,
    isThinking: Boolean,
    isSpeaking: Boolean,
    phase: AssistantPhase,
    audioLevel: Float,
    settings: JarvisSettings,
    canRetry: Boolean,
    onSendMessage: (String) -> Unit,
    onToggleMic: () -> Unit,
    onSpeakMessage: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onClearConversation: () -> Unit,
    onRetryLast: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JarvisTheme.colors
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var inputText by rememberSaveable { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }

    LaunchedEffect(messages.size, streamingReply.length, isThinking) {
        val total = messages.size + (if (isThinking || streamingReply.isNotEmpty()) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    val copyToClipboard: (String) -> Unit = { text ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("JARVIS Message", text))
        Toast.makeText(context, context.getString(R.string.msg_copied), Toast.LENGTH_SHORT).show()
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = if (colors.isDark) Color(0xFF0E1A2F) else Color.White,
            title = {
                Text(
                    text = stringResource(R.string.clear_dialog_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.clear_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearConversation()
                        Toast.makeText(
                            context,
                            context.getString(R.string.msg_chat_cleared),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.statusError),
                    modifier = Modifier.testTag("confirm_clear_chat_button"),
                ) {
                    Text(text = stringResource(R.string.confirm_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = colors.textSecondary,
                    )
                }
            },
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
        ) {
            // Top Chat Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "NEURAL CHAT",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                    )
                    CyberStatusBadge(
                        text = when (phase) {
                            AssistantPhase.LISTENING -> "LISTENING…"
                            AssistantPhase.THINKING -> "PROCESSING…"
                            AssistantPhase.SPEAKING -> "SPEAKING…"
                            AssistantPhase.ERROR -> "ERROR DETECTED"
                            AssistantPhase.IDLE -> stringResource(R.string.status_ready)
                        },
                        dotColor = when (phase) {
                            AssistantPhase.ERROR -> colors.statusError
                            AssistantPhase.SPEAKING -> colors.statusOnline
                            AssistantPhase.THINKING -> colors.glowSecondary
                            else -> colors.statusOnline
                        },
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isSpeaking) {
                        IconButton(
                            onClick = onStopSpeaking,
                            modifier = Modifier.testTag("chat_stop_speaking_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VolumeOff,
                                contentDescription = stringResource(R.string.action_stop_speaking),
                                tint = colors.statusOnline,
                            )
                        }
                    }
                    if (messages.isNotEmpty()) {
                        IconButton(
                            onClick = { showClearDialog = true },
                            modifier = Modifier.testTag("clear_conversation_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.action_clear_chat),
                                tint = colors.statusError.copy(alpha = 0.9f),
                            )
                        }
                    }
                }
            }

            // Messages List or Empty State
            Box(modifier = Modifier.weight(1f)) {
                if (messages.isEmpty() && !isThinking && streamingReply.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        JarvisVoiceVisualizer(
                            phase = phase,
                            audioLevel = audioLevel,
                            modifier = Modifier.size(164.dp),
                            coreLabel = "READY",
                            onClick = onToggleMic,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = stringResource(R.string.empty_chat_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.empty_chat_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("chat_message_list"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(items = messages, key = { it.id }) { msg ->
                            ChatBubbleItem(
                                message = msg,
                                onCopy = { copyToClipboard(msg.content) },
                                onSpeak = { onSpeakMessage(msg.content) },
                                onRetry = if (msg.isError && canRetry) onRetryLast else null,
                            )
                        }

                        // Live streaming / typing animation bubble
                        if (isThinking || streamingReply.isNotEmpty()) {
                            item(key = "streaming_jarvis") {
                                StreamingJarvisBubble(
                                    streamingText = streamingReply,
                                    showTypingAnimation = settings.typingAnimationEnabled,
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Input Composer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    elevated = true,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val micActive = phase == AssistantPhase.LISTENING
                        IconButton(
                            onClick = onToggleMic,
                            modifier = Modifier.testTag("chat_mic_button"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (micActive) colors.statusError else colors.glowPrimary.copy(alpha = 0.14f)
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (micActive) Icons.Outlined.Stop else Icons.Outlined.Mic,
                                    contentDescription = if (micActive) {
                                        stringResource(R.string.action_stop_mic)
                                    } else {
                                        stringResource(R.string.action_mic)
                                    },
                                    tint = if (micActive) Color.White else colors.glowPrimary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }

                        TextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_prompt_input"),
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.input_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textMuted,
                                )
                            },
                            maxLines = 4,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.textPrimary,
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                cursorColor = colors.glowPrimary,
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (inputText.isNotBlank() && !isThinking) {
                                        val toSend = inputText
                                        inputText = ""
                                        onSendMessage(toSend)
                                    }
                                }
                            ),
                        )

                        IconButton(
                            onClick = {
                                if (inputText.isNotBlank() && !isThinking) {
                                    val toSend = inputText
                                    inputText = ""
                                    onSendMessage(toSend)
                                }
                            },
                            enabled = inputText.isNotBlank() && !isThinking,
                            modifier = Modifier.testTag("chat_send_button"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (inputText.isNotBlank() && !isThinking) {
                                            colors.glowPrimary
                                        } else {
                                            colors.glowPrimary.copy(alpha = 0.16f)
                                        }
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = stringResource(R.string.action_send),
                                    tint = if (inputText.isNotBlank() && !isThinking) {
                                        Color(0xFF030811)
                                    } else {
                                        colors.textMuted
                                    },
                                    modifier = Modifier.size(18.dp),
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
private fun ChatBubbleItem(
    message: ChatMessageEntity,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onRetry: (() -> Unit)?,
) {
    val colors = JarvisTheme.colors
    val isUser = message.role == "user"
    val timeText = remember(message.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp))
    }

    val bubbleShape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isUser) 18.dp else 4.dp,
        bottomEnd = if (isUser) 4.dp else 18.dp,
    )

    val bgColor = when {
        message.isError -> colors.statusError.copy(alpha = 0.14f)
        isUser -> colors.userBubbleBg
        else -> colors.jarvisBubbleBg
    }
    val borderColor = when {
        message.isError -> colors.statusError.copy(alpha = 0.55f)
        isUser -> colors.userBubbleBorder
        else -> colors.jarvisBubbleBorder
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            Text(
                text = if (isUser) "YOU" else "JARVIS AI",
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    message.isError -> colors.statusError
                    isUser -> colors.glowSecondary
                    else -> colors.glowPrimary
                },
            )
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
            )
        }

        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(bubbleShape)
                .background(bgColor)
                .border(width = 1.dp, color = borderColor, shape = bubbleShape)
                .padding(horizontal = 14.dp, vertical = 11.dp),
        ) {
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyMedium,
                color = if (message.isError) colors.statusError else colors.textPrimary,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onCopy,
                modifier = Modifier.testTag("copy_message_button_${message.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = stringResource(R.string.action_copy),
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
            if (!isUser && !message.isError) {
                IconButton(
                    onClick = onSpeak,
                    modifier = Modifier.testTag("speak_message_button_${message.id}"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                        contentDescription = stringResource(R.string.action_speak),
                        tint = colors.glowPrimary.copy(alpha = 0.85f),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
            if (onRetry != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onRetry)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("retry_message_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.action_retry),
                        tint = colors.glowPrimary,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(R.string.action_retry),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.glowPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamingJarvisBubble(
    streamingText: String,
    showTypingAnimation: Boolean,
) {
    val colors = JarvisTheme.colors
    val transition = rememberInfiniteTransition(label = "typing_dots")
    val dot1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse),
        label = "dot1",
    )
    val dot2 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(450, delayMillis = 150), RepeatMode.Reverse),
        label = "dot2",
    )
    val dot3 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(450, delayMillis = 300), RepeatMode.Reverse),
        label = "dot3",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = "JARVIS AI",
            style = MaterialTheme.typography.labelSmall,
            color = colors.glowPrimary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        )
        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp))
                .background(colors.jarvisBubbleBg)
                .border(
                    width = 1.dp,
                    color = colors.glowPrimary.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp),
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            if (streamingText.isNotEmpty()) {
                val cursor = if (showTypingAnimation && dot1 > 0.55f) " ▌" else ""
                Text(
                    text = streamingText + cursor,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(dot1, dot2, dot3).forEach { alpha ->
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(colors.glowPrimary.copy(alpha = alpha)),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Thinking…",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.glowPrimary.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}
