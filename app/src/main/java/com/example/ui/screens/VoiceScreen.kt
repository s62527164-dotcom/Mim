package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.AssistantPhase
import com.example.data.model.JarvisSettings
import com.example.ui.components.CyberStatusBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.JarvisVoiceVisualizer
import com.example.ui.components.NeonAudioLevelBar
import com.example.ui.theme.JarvisTheme

@Composable
fun VoiceScreen(
    phase: AssistantPhase,
    audioLevel: Float,
    rmsDb: Float,
    partialTranscript: String,
    latestJarvisReply: String,
    streamingReply: String,
    voiceError: String?,
    hasMicPermission: Boolean,
    settings: JarvisSettings,
    ttsReady: Boolean,
    onRequestPermission: () -> Unit,
    onToggleMic: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JarvisTheme.colors
    val isListening = phase == AssistantPhase.LISTENING
    val isSpeaking = phase == AssistantPhase.SPEAKING

    val displayReply = streamingReply.ifBlank { latestJarvisReply }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Header
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "VOICE ASSISTANT",
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textPrimary,
                    )
                    CyberStatusBadge(
                        text = when (phase) {
                            AssistantPhase.LISTENING -> stringResource(R.string.status_listening)
                            AssistantPhase.THINKING -> stringResource(R.string.status_thinking)
                            AssistantPhase.SPEAKING -> stringResource(R.string.status_speaking)
                            AssistantPhase.ERROR -> "VOICE ALERT"
                            AssistantPhase.IDLE -> stringResource(R.string.status_ready)
                        },
                        dotColor = when (phase) {
                            AssistantPhase.ERROR -> colors.statusError
                            AssistantPhase.SPEAKING -> colors.statusOnline
                            AssistantPhase.THINKING -> colors.glowSecondary
                            else -> colors.glowPrimary
                        },
                    )
                }
            }

            // Bangla / English Selector Pills
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = settings.language == lang
                        val accent = if (selected) colors.glowPrimary else colors.textMuted
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) {
                                        colors.glowPrimary.copy(alpha = 0.16f)
                                    } else {
                                        colors.glassSurface
                                    }
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) colors.glowPrimary else colors.glassBorderSubtle,
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .clickable { onSelectLanguage(lang) }
                                .padding(vertical = 12.dp, horizontal = 10.dp)
                                .testTag("voice_lang_${lang.code}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = lang.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) colors.textPrimary else colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = lang.localeTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                )
                            }
                        }
                    }
                }
            }

            // Permission Banner (if not granted)
            if (!hasMicPermission) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        highlightColor = colors.statusWarning,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.permission_mic_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.statusWarning,
                            )
                            Text(
                                text = stringResource(R.string.permission_mic_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                            Button(
                                onClick = onRequestPermission,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.glowPrimary,
                                    contentColor = Color(0xFF030811),
                                ),
                                modifier = Modifier.testTag("grant_mic_permission_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.permission_grant),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }

            // Extra-large centerpiece Voice Visualizer
            item {
                JarvisVoiceVisualizer(
                    phase = phase,
                    audioLevel = audioLevel,
                    modifier = Modifier.size(286.dp),
                    coreLabel = when (phase) {
                        AssistantPhase.IDLE -> if (settings.language == AppLanguage.BANGLA) "কথা বলুন" else "TAP MIC"
                        AssistantPhase.LISTENING -> "LISTENING"
                        AssistantPhase.THINKING -> "THINKING"
                        AssistantPhase.SPEAKING -> "SPEAKING"
                        AssistantPhase.ERROR -> "RETRY"
                    },
                    onClick = {
                        if (isSpeaking) onStopSpeaking() else onToggleMic()
                    },
                )
            }

            // Live Audio Amplitude Meter Bar (dB readout)
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    NeonAudioLevelBar(
                        audioLevel = audioLevel,
                        rmsDb = rmsDb,
                        phase = phase,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }

            // Voice error card if any
            if (!voiceError.isNullOrBlank()) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        highlightColor = colors.statusError,
                        onClick = onDismissError,
                    ) {
                        Text(
                            text = voiceError,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.statusError,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // Live Transcript & JARVIS Voice Response Card
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = true,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = when {
                                    isListening -> "LIVE TRANSCRIPT"
                                    displayReply.isNotBlank() -> "JARVIS RESPONSE"
                                    else -> "VOICE LINK"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.glowPrimary,
                            )
                            Text(
                                text = if (ttsReady) "TTS READY" else "TTS INIT",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ttsReady) colors.statusOnline else colors.textMuted,
                            )
                        }

                        if (partialTranscript.isNotBlank()) {
                            Text(
                                text = "You: $partialTranscript",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.glowCore,
                            )
                        }

                        Text(
                            text = when {
                                displayReply.isNotBlank() -> displayReply
                                settings.language == AppLanguage.BANGLA ->
                                    "মাইক্রোফোন বাটনে ট্যাপ করে বাংলা বা ইংরেজিতে যেকোনো প্রশ্ন করুন।"
                                else ->
                                    "Tap the microphone activation button below and speak naturally in English or Bangla."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                        )

                        if (displayReply.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                IconButton(
                                    onClick = {
                                        if (isSpeaking) onStopSpeaking() else onSpeakText(displayReply)
                                    },
                                    modifier = Modifier.testTag("voice_replay_tts_button"),
                                ) {
                                    Icon(
                                        imageVector = if (isSpeaking) {
                                            Icons.Outlined.VolumeOff
                                        } else {
                                            Icons.AutoMirrored.Outlined.VolumeUp
                                        },
                                        contentDescription = if (isSpeaking) {
                                            stringResource(R.string.action_stop_speaking)
                                        } else {
                                            stringResource(R.string.action_speak)
                                        },
                                        tint = if (isSpeaking) colors.statusOnline else colors.glowPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Large Voice Activation Control
            item {
                val activeColor = if (isListening) colors.statusError else colors.glowPrimary
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    if (isSpeaking) {
                        IconButton(
                            onClick = onStopSpeaking,
                            modifier = Modifier.testTag("voice_stop_tts_button"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(colors.statusOnline.copy(alpha = 0.16f))
                                    .border(1.dp, colors.statusOnline.copy(alpha = 0.6f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VolumeOff,
                                    contentDescription = stringResource(R.string.action_stop_speaking),
                                    tint = colors.statusOnline,
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(82.dp)
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            activeColor.copy(alpha = 0.45f + audioLevel * 0.35f),
                                            Color.Transparent,
                                        ),
                                        radius = size.minDimension * 0.85f,
                                    ),
                                    radius = size.minDimension * 0.85f,
                                )
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = if (isListening) {
                                        listOf(colors.statusError, Color(0xFFFF8A65))
                                    } else {
                                        listOf(colors.glowPrimary, colors.glowSecondary)
                                    }
                                )
                            )
                            .border(2.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                            .clickable(
                                onClick = onToggleMic,
                                interactionSource = null,
                                indication = ripple(bounded = true, color = Color.White),
                            )
                            .testTag("voice_activate_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Outlined.Stop else Icons.Outlined.Mic,
                            contentDescription = if (isListening) {
                                stringResource(R.string.action_stop_mic)
                            } else {
                                stringResource(R.string.action_mic)
                            },
                            tint = Color(0xFF030811),
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
            }

            // Quick Bilingual Voice Commands
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "QUICK VOICE COMMANDS",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.glowPrimary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val commands = listOf(
                            "Good morning JARVIS",
                            "Tell me a tech insight",
                            "হ্যালো জার্ভিস, কেমন আছো?",
                            "আজকের কাজের পরিকল্পনা দাও",
                        )
                        commands.forEach { cmd ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.glowPrimary.copy(alpha = 0.10f))
                                    .border(
                                        width = 1.dp,
                                        color = colors.glassBorderSubtle,
                                        shape = RoundedCornerShape(50),
                                    )
                                    .clickable { onQuickPrompt(cmd) }
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                            ) {
                                Text(
                                    text = cmd,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(10.dp)) }
        }
    }
}
