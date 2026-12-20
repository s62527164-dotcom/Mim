package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.data.model.SystemDiagnostics
import com.example.ui.components.CyberStatusBadge
import com.example.ui.components.GlassCard
import com.example.ui.theme.JarvisTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatHistoryScreen(
    messages: List<ChatMessageEntity>,
    onBack: () -> Unit,
    onDeleteMessage: (Long) -> Unit,
    onSpeakMessage: (String) -> Unit,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val colors = JarvisTheme.colors
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    val filtered = remember(messages, query) {
        if (query.isBlank()) {
            messages.reversed()
        } else {
            messages.filter { it.content.contains(query, ignoreCase = true) }.reversed()
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
        ) {
            ModalTopBar(
                title = "CHAT HISTORY",
                onBack = onBack,
            )

            // Search bar
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(18.dp),
            ) {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input"),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search",
                            tint = colors.glowPrimary,
                        )
                    },
                    placeholder = {
                        Text(
                            text = "Search saved conversations…",
                            color = colors.textMuted,
                        )
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                )
            }

            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = colors.glowPrimary.copy(alpha = 0.55f),
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (query.isBlank()) "No Chat Logs Yet" else "No Matching Messages",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (query.isBlank()) {
                            "Every conversation with JARVIS AI is securely archived on this device."
                        } else {
                            "Try searching for another keyword."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(items = filtered, key = { it.id }) { msg ->
                        val dateStr = remember(msg.timestamp) {
                            SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
                                .format(Date(msg.timestamp))
                        }
                        val isUser = msg.role == "user"
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            highlightColor = if (isUser) colors.glowSecondary else colors.glowPrimary,
                            onClick = onOpenChat,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (isUser) "YOU" else "JARVIS AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isUser) colors.glowSecondary else colors.glowPrimary,
                                    )
                                    Text(
                                        text = dateStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted,
                                    )
                                }
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    IconButton(
                                        onClick = {
                                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cb?.setPrimaryClip(ClipData.newPlainText("JARVIS", msg.content))
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.msg_copied),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = stringResource(R.string.action_copy),
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                    if (!isUser && !msg.isError) {
                                        IconButton(onClick = { onSpeakMessage(msg.content) }) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                                                contentDescription = stringResource(R.string.action_speak),
                                                tint = colors.glowPrimary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteMessage(msg.id) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete message",
                                            tint = colors.statusError.copy(alpha = 0.85f),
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
    }
}

@Composable
fun SystemInfoScreen(
    diagnostics: SystemDiagnostics,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val colors = JarvisTheme.colors

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
        ) {
            ModalTopBar(
                title = "SYSTEM INFORMATION",
                onBack = onBack,
                trailing = {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_diagnostics_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Refresh telemetry",
                            tint = colors.glowPrimary,
                        )
                    }
                },
            )

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.status_full_online),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.statusOnline,
                                )
                                Text(
                                    text = diagnostics.deviceModel,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "Android ${diagnostics.androidVersion} (API ${diagnostics.apiLevel})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                )
                            }
                            CyberStatusBadge(
                                text = diagnostics.networkStatus,
                                dotColor = if (diagnostics.isOnline) colors.statusOnline else colors.statusWarning,
                            )
                        }
                    }
                }

                // Memory & Storage Meters
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            TelemetryProgressRow(
                                label = "SYSTEM RAM",
                                valueText = String.format(
                                    "%.1f / %.1f GB",
                                    diagnostics.ramUsedGb,
                                    diagnostics.ramTotalGb,
                                ),
                                progress = if (diagnostics.ramTotalGb > 0f) {
                                    (diagnostics.ramUsedGb / diagnostics.ramTotalGb).coerceIn(0f, 1f)
                                } else 0f,
                                color = colors.glowPrimary,
                            )
                            TelemetryProgressRow(
                                label = "INTERNAL STORAGE",
                                valueText = String.format(
                                    "%.1f / %.1f GB",
                                    diagnostics.storageUsedGb,
                                    diagnostics.storageTotalGb,
                                ),
                                progress = if (diagnostics.storageTotalGb > 0f) {
                                    (diagnostics.storageUsedGb / diagnostics.storageTotalGb).coerceIn(0f, 1f)
                                } else 0f,
                                color = colors.glowSecondary,
                            )
                            TelemetryProgressRow(
                                label = if (diagnostics.isCharging) "BATTERY (CHARGING)" else "BATTERY LEVEL",
                                valueText = "${diagnostics.batteryPercent}%",
                                progress = (diagnostics.batteryPercent / 100f).coerceIn(0f, 1f),
                                color = if (diagnostics.batteryPercent > 20) colors.statusOnline else colors.statusWarning,
                            )
                        }
                    }
                }

                // Subsystem Status Table
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "SUBSYSTEM DIAGNOSTICS",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.glowPrimary,
                            )
                            DiagnosticRow("CPU Cores", "${diagnostics.cpuCores} Logical Cores", true)
                            HorizontalDivider(color = colors.glassBorderSubtle)
                            DiagnosticRow(
                                "Speech Recognition",
                                if (diagnostics.speechRecognizerAvailable) "AVAILABLE" else "UNAVAILABLE",
                                diagnostics.speechRecognizerAvailable,
                            )
                            HorizontalDivider(color = colors.glassBorderSubtle)
                            DiagnosticRow(
                                "Text-to-Speech Core",
                                if (diagnostics.ttsReady) "READY" else "INITIALIZING",
                                diagnostics.ttsReady,
                            )
                            HorizontalDivider(color = colors.glassBorderSubtle)
                            DiagnosticRow("Primary AI Model", diagnostics.aiModelPrimary, true)
                            HorizontalDivider(color = colors.glassBorderSubtle)
                            DiagnosticRow("Fallback AI Model", diagnostics.aiModelFallback, true)
                            HorizontalDivider(color = colors.glassBorderSubtle)
                            DiagnosticRow("Languages", "English (en-US) • বাংলা (bn-BD)", true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AboutJarvisScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val colors = JarvisTheme.colors

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
        ) {
            ModalTopBar(title = "ABOUT JARVIS", onBack = onBack)

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, colors.glowPrimary, CircleShape),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_jarvis_icon_1797724134105),
                                    contentDescription = "JARVIS AI Emblem",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                )
                            }
                            Text(
                                text = "JARVIS AI",
                                style = MaterialTheme.typography.displayMedium,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "YOUR PERSONAL AI ASSISTANT",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.glowPrimary,
                            )
                            CyberStatusBadge(
                                text = "BUILD 1.0 • NEURAL CORE ONLINE",
                                dotColor = colors.statusOnline,
                            )
                            Text(
                                text = "Engineered with a futuristic Cyber HUD aesthetic, JARVIS AI combines real-time conversational intelligence, animated audio-reactive visualization, and bilingual English & Bangla voice interaction.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "CORE CAPABILITIES",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.glowPrimary,
                            )
                            CapabilityLine("Real-time streaming AI conversation with persistent local chat history")
                            CapabilityLine("Animated circular holographic voice visualizer reactive to audio RMS amplitude")
                            CapabilityLine("Bangla (bn-BD) and English (en-US) Speech-to-Text and Text-to-Speech")
                            CapabilityLine("Secure zero-key AI connectivity attested via Firebase App Check")
                            CapabilityLine("Adaptive Dark Obsidian & Frost Light cyber themes")
                            CapabilityLine("Live device hardware diagnostics & system telemetry")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModalTopBar(
    title: String,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null,
) {
    val colors = JarvisTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("modal_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = colors.glowPrimary,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
            )
        }
        trailing?.invoke()
    }
}

@Composable
private fun TelemetryProgressRow(
    label: String,
    valueText: String,
    progress: Float,
    color: Color,
) {
    val colors = JarvisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = color,
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = color,
            trackColor = color.copy(alpha = 0.16f),
        )
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    healthy: Boolean,
) {
    val colors = JarvisTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = if (healthy) colors.statusOnline else colors.statusWarning,
        )
    }
}

@Composable
private fun CapabilityLine(text: String) {
    val colors = JarvisTheme.colors
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(colors.glowPrimary),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
    }
}
