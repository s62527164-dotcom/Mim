package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.AssistantPhase
import com.example.data.model.DashboardModal
import com.example.data.model.JarvisSettings
import com.example.data.model.JarvisTab
import com.example.ui.components.CyberStatusBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.JarvisVoiceVisualizer
import com.example.ui.theme.JarvisTheme

@Composable
fun HomeScreen(
    phase: AssistantPhase,
    audioLevel: Float,
    rmsDb: Float,
    partialTranscript: String,
    settings: JarvisSettings,
    messageCount: Int,
    onActivateMic: () -> Unit,
    onStopMic: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSendText: (String) -> Unit,
    onNavigateTab: (JarvisTab) -> Unit,
    onOpenModal: (DashboardModal) -> Unit,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JarvisTheme.colors
    var inputText by rememberSaveable { mutableStateOf("") }

    val statusLabel = when (phase) {
        AssistantPhase.LISTENING -> stringResource(R.string.status_listening)
        AssistantPhase.THINKING -> stringResource(R.string.status_thinking)
        AssistantPhase.SPEAKING -> stringResource(R.string.status_speaking)
        AssistantPhase.ERROR -> "CHECK SIGNAL"
        AssistantPhase.IDLE -> stringResource(R.string.status_online)
    }
    val statusColor = when (phase) {
        AssistantPhase.ERROR -> colors.statusError
        AssistantPhase.SPEAKING -> colors.statusOnline
        AssistantPhase.LISTENING -> colors.glowPrimary
        AssistantPhase.THINKING -> colors.glowSecondary
        AssistantPhase.IDLE -> colors.statusOnline
    }

    val handleOrbTap: () -> Unit = {
        when (phase) {
            AssistantPhase.LISTENING -> onStopMic()
            AssistantPhase.SPEAKING -> onStopSpeaking()
            else -> onActivateMic()
        }
    }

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
            // Top Brand Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 1.dp,
                                    color = colors.glowPrimary.copy(alpha = 0.65f),
                                    shape = CircleShape,
                                ),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_jarvis_icon_1797724134105),
                                contentDescription = "JARVIS AI Logo",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.brand_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = stringResource(R.string.brand_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.glowPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // Compact EN / BN switcher
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(colors.glowPrimary.copy(alpha = 0.14f))
                                .border(
                                    width = 1.dp,
                                    color = colors.glowPrimary.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(50),
                                )
                                .clickable(onClick = onToggleLanguage)
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("home_language_toggle"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = settings.language.shortCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.glowPrimary,
                            )
                        }
                        CyberStatusBadge(
                            text = statusLabel,
                            dotColor = statusColor,
                        )
                    }
                }
            }

            // Hero Greeting Block
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.greeting_morning),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.glowPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.greeting_welcome),
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.status_full_online),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.statusOnline,
                    )
                }
            }

            // Centerpiece Animated Circular AI Voice Visualizer
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    JarvisVoiceVisualizer(
                        phase = phase,
                        audioLevel = audioLevel,
                        modifier = Modifier.size(238.dp),
                        coreLabel = when (phase) {
                            AssistantPhase.IDLE -> "JARVIS"
                            AssistantPhase.LISTENING -> "LISTENING"
                            AssistantPhase.THINKING -> "THINKING"
                            AssistantPhase.SPEAKING -> "SPEAKING"
                            AssistantPhase.ERROR -> "RETRY"
                        },
                        onClick = handleOrbTap,
                    )
                }
            }

            // AI Greeting Card + Quick Prompts
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = true,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.status_ready),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.glowPrimary,
                            )
                            Text(
                                text = if (settings.language == AppLanguage.BANGLA) "বাংলা মোড" else "EN MODE",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                            )
                        }
                        Text(
                            text = when {
                                phase == AssistantPhase.LISTENING && partialTranscript.isNotBlank() ->
                                    "“$partialTranscript”"
                                phase == AssistantPhase.LISTENING ->
                                    "Listening to your command, Sir…"
                                phase == AssistantPhase.THINKING ->
                                    "Analyzing your request with neural core…"
                                settings.language == AppLanguage.BANGLA ->
                                    "শুভ সকাল, স্যার। আজ আমি আপনাকে কীভাবে সাহায্য করতে পারি?"
                                else ->
                                    stringResource(R.string.greeting_prompt)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val prompts = if (settings.language == AppLanguage.BANGLA) {
                                listOf("আজকের পরিকল্পনা সাজাও", "কোয়ান্টাম কম্পিউটিং কী?", "একটি কবিতা লেখো")
                            } else {
                                listOf("Plan my day", "Explain quantum AI", "Write a quick summary")
                            }
                            prompts.forEach { prompt ->
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .background(colors.glowPrimary.copy(alpha = 0.09f))
                                        .border(
                                            width = 1.dp,
                                            color = colors.glassBorderSubtle,
                                            shape = RoundedCornerShape(50),
                                        )
                                        .clickable { onSendText(prompt) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Large Microphone Button + Text Input Composer
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Large tactile Neon Microphone button
                    val micActive = phase == AssistantPhase.LISTENING
                    val micColor = if (micActive) colors.statusError else colors.glowPrimary
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            micColor.copy(alpha = 0.42f + audioLevel * 0.30f),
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
                                    colors = if (micActive) {
                                        listOf(colors.statusError, Color(0xFFFF8A65))
                                    } else {
                                        listOf(colors.glowPrimary, colors.glowSecondary)
                                    }
                                )
                            )
                            .border(
                                width = 2.dp,
                                color = Color.White.copy(alpha = 0.35f),
                                shape = CircleShape,
                            )
                            .clickable(
                                onClick = handleOrbTap,
                                interactionSource = null,
                                indication = ripple(bounded = true, color = Color.White),
                            )
                            .testTag("home_mic_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (micActive) Icons.Outlined.Stop else Icons.Outlined.Mic,
                            contentDescription = if (micActive) {
                                stringResource(R.string.action_stop_mic)
                            } else {
                                stringResource(R.string.action_mic)
                            },
                            tint = Color(0xFF030811),
                            modifier = Modifier.size(30.dp),
                        )
                    }

                    // Ask JARVIS anything... input + send button
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_prompt_input"),
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.input_placeholder),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textMuted,
                                    )
                                },
                                singleLine = true,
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
                                        if (inputText.isNotBlank()) {
                                            val toSend = inputText
                                            inputText = ""
                                            onSendText(toSend)
                                        }
                                    }
                                ),
                            )
                            IconButton(
                                onClick = {
                                    if (inputText.isNotBlank()) {
                                        val toSend = inputText
                                        inputText = ""
                                        onSendText(toSend)
                                    }
                                },
                                enabled = inputText.isNotBlank(),
                                modifier = Modifier.testTag("home_send_button"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (inputText.isNotBlank()) {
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
                                        tint = if (inputText.isNotBlank()) {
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

            // Dashboard Command Modules Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_section_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.glowPrimary,
                    )
                    if (settings.showSystemTelemetry) {
                        Text(
                            text = String.format("MIC %.1f dB", rmsDb),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                }
            }

            // 6 Modern Dashboard Cards (2x3 Grid)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DashboardModuleCard(
                            title = stringResource(R.string.dashboard_ai_assistant),
                            subtitle = stringResource(R.string.dashboard_ai_assistant_desc),
                            icon = Icons.AutoMirrored.Filled.Chat,
                            accent = colors.glowPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_card_ai"),
                            onClick = { onNavigateTab(JarvisTab.CHAT) },
                        )
                        DashboardModuleCard(
                            title = stringResource(R.string.dashboard_voice_assistant),
                            subtitle = stringResource(R.string.dashboard_voice_assistant_desc),
                            icon = Icons.Outlined.Mic,
                            accent = colors.statusOnline,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_card_voice"),
                            onClick = { onNavigateTab(JarvisTab.VOICE) },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DashboardModuleCard(
                            title = stringResource(R.string.dashboard_chat_history),
                            subtitle = if (messageCount > 0) "$messageCount saved messages" else stringResource(R.string.dashboard_chat_history_desc),
                            icon = Icons.Outlined.History,
                            accent = colors.glowSecondary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_card_history"),
                            onClick = { onOpenModal(DashboardModal.CHAT_HISTORY) },
                        )
                        DashboardModuleCard(
                            title = stringResource(R.string.dashboard_system_info),
                            subtitle = stringResource(R.string.dashboard_system_info_desc),
                            icon = Icons.Outlined.Memory,
                            accent = colors.glowPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_card_system"),
                            onClick = { onOpenModal(DashboardModal.SYSTEM_INFO) },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DashboardModuleCard(
                            title = stringResource(R.string.dashboard_settings),
                            subtitle = stringResource(R.string.dashboard_settings_desc),
                            icon = Icons.Outlined.Settings,
                            accent = colors.glowSecondary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_card_settings"),
                            onClick = { onNavigateTab(JarvisTab.SETTINGS) },
                        )
                        DashboardModuleCard(
                            title = stringResource(R.string.dashboard_about),
                            subtitle = stringResource(R.string.dashboard_about_desc),
                            icon = Icons.Outlined.Info,
                            accent = colors.statusOnline,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_card_about"),
                            onClick = { onOpenModal(DashboardModal.ABOUT) },
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(10.dp)) }
        }
    }
}

@Composable
private fun DashboardModuleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JarvisTheme.colors
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        highlightColor = accent,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(
                        width = 1.dp,
                        color = accent.copy(alpha = 0.42f),
                        shape = RoundedCornerShape(12.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
