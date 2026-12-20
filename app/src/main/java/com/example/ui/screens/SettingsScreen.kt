package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.DashboardModal
import com.example.data.model.JarvisSettings
import com.example.data.model.ResponseStyle
import com.example.data.model.VoiceProfile
import com.example.ui.components.GlassCard
import com.example.ui.theme.JarvisTheme

@Composable
fun SettingsScreen(
    settings: JarvisSettings,
    messageCount: Int,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetVoiceProfile: (VoiceProfile) -> Unit,
    onSetResponseStyle: (ResponseStyle) -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onSetTypingAnimation: (Boolean) -> Unit,
    onSetShowTelemetry: (Boolean) -> Unit,
    onSetSpeechRate: (Float) -> Unit,
    onSetVoicePitch: (Float) -> Unit,
    onTestVoice: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenModal: (DashboardModal) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JarvisTheme.colors
    val context = LocalContext.current
    var showClearDialog by remember { mutableStateOf(false) }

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
                        onClearHistory()
                        Toast.makeText(
                            context,
                            context.getString(R.string.msg_chat_cleared),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.statusError),
                    modifier = Modifier.testTag("settings_confirm_clear_button"),
                ) {
                    Text(stringResource(R.string.confirm_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.cancel), color = colors.textSecondary)
                }
            },
        )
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
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "SETTINGS",
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Customize theme, voice synthesis, language & AI behavior",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            // 1. Theme Section
            item {
                SectionHeader("APPEARANCE", if (settings.isDarkTheme) Icons.Outlined.DarkMode else Icons.Outlined.LightMode)
                Spacer(modifier = Modifier.height(8.dp))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingToggleRow(
                            title = if (settings.isDarkTheme) "Cyber Dark Theme" else "Frost Light Theme",
                            subtitle = "Obsidian neon blue & cyan holographic interface",
                            checked = settings.isDarkTheme,
                            onCheckedChange = onSetDarkTheme,
                            testTag = "settings_theme_switch",
                        )
                        HorizontalDivider(color = colors.glassBorderSubtle)
                        SettingToggleRow(
                            title = "Show Audio Telemetry",
                            subtitle = "Display live dB signal indicators on Home",
                            checked = settings.showSystemTelemetry,
                            onCheckedChange = onSetShowTelemetry,
                            testTag = "settings_telemetry_switch",
                        )
                    }
                }
            }

            // 2. Language Section (Bangla / English)
            item {
                SectionHeader("LANGUAGE", Icons.Outlined.Language)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = settings.language == lang
                        GlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_lang_${lang.code}"),
                            highlightColor = if (selected) colors.glowPrimary else null,
                            borderWidth = if (selected) 1.6.dp else 1.dp,
                            elevated = selected,
                            onClick = { onSetLanguage(lang) },
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = lang.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) colors.glowPrimary else colors.textPrimary,
                                )
                                Text(
                                    text = lang.localeTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                )
                            }
                        }
                    }
                }
            }

            // 3. Voice Selection & Tuning
            item {
                SectionHeader("VOICE SELECTION", Icons.Outlined.RecordVoiceOver)
                Spacer(modifier = Modifier.height(8.dp))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        VoiceProfile.entries.forEach { profile ->
                            val selected = settings.voiceProfile == profile
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) colors.glowPrimary.copy(alpha = 0.14f) else Color.Transparent
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) colors.glowPrimary else colors.glassBorderSubtle,
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .clickable { onSetVoiceProfile(profile) }
                                    .padding(12.dp)
                                    .testTag("voice_profile_${profile.id}"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = profile.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) colors.glowPrimary else colors.textPrimary,
                                    )
                                    Text(
                                        text = profile.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                    )
                                }
                                Text(
                                    text = if (selected) "ACTIVE" else "SELECT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) colors.statusOnline else colors.textMuted,
                                )
                            }
                        }

                        HorizontalDivider(color = colors.glassBorderSubtle)

                        // Speech Rate Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Speech Rate",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = String.format("%.2fx", settings.speechRate),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.glowPrimary,
                                )
                            }
                            Slider(
                                value = settings.speechRate,
                                onValueChange = onSetSpeechRate,
                                valueRange = 0.7f..1.4f,
                                colors = SliderDefaults.colors(
                                    thumbColor = colors.glowPrimary,
                                    activeTrackColor = colors.glowPrimary,
                                    inactiveTrackColor = colors.glowPrimary.copy(alpha = 0.2f),
                                ),
                            )
                        }

                        // Voice Pitch Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Voice Pitch",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = String.format("%.2f", settings.voicePitch),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.glowPrimary,
                                )
                            }
                            Slider(
                                value = settings.voicePitch,
                                onValueChange = onSetVoicePitch,
                                valueRange = 0.7f..1.3f,
                                colors = SliderDefaults.colors(
                                    thumbColor = colors.glowSecondary,
                                    activeTrackColor = colors.glowSecondary,
                                    inactiveTrackColor = colors.glowSecondary.copy(alpha = 0.2f),
                                ),
                            )
                        }

                        Button(
                            onClick = onTestVoice,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("test_voice_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.glowPrimary.copy(alpha = 0.16f),
                                contentColor = colors.glowPrimary,
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("TEST JARVIS VOICE", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // 4. AI Response Settings
            item {
                SectionHeader("AI RESPONSE SETTINGS", Icons.Outlined.Tune)
                Spacer(modifier = Modifier.height(8.dp))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Response Style",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ResponseStyle.entries.forEach { style ->
                                val selected = settings.responseStyle == style
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) colors.glowPrimary else colors.glowPrimary.copy(alpha = 0.08f)
                                        )
                                        .clickable { onSetResponseStyle(style) }
                                        .padding(vertical = 10.dp)
                                        .testTag("response_style_${style.id}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) Color(0xFF030811) else colors.textSecondary,
                                    )
                                }
                            }
                        }
                        Text(
                            text = settings.responseStyle.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                        )
                        HorizontalDivider(color = colors.glassBorderSubtle)
                        SettingToggleRow(
                            title = "Auto-Speak AI Replies",
                            subtitle = "Automatically read responses aloud via Text-to-Speech",
                            checked = settings.autoSpeakReplies,
                            onCheckedChange = onSetAutoSpeak,
                            testTag = "settings_autospeak_switch",
                        )
                        HorizontalDivider(color = colors.glassBorderSubtle)
                        SettingToggleRow(
                            title = "Typing Animation",
                            subtitle = "Animate cursor glow while streaming replies",
                            checked = settings.typingAnimationEnabled,
                            onCheckedChange = onSetTypingAnimation,
                            testTag = "settings_typing_switch",
                        )
                    }
                }
            }

            // 5. System & Data Actions
            item {
                SectionHeader("SYSTEM & DATA", Icons.Outlined.Memory)
                Spacer(modifier = Modifier.height(8.dp))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsActionRow(
                            title = stringResource(R.string.dashboard_system_info),
                            subtitle = "View live device diagnostics & core health",
                            icon = Icons.Outlined.Memory,
                            accent = colors.glowPrimary,
                            testTag = "settings_system_info_row",
                            onClick = { onOpenModal(DashboardModal.SYSTEM_INFO) },
                        )
                        HorizontalDivider(color = colors.glassBorderSubtle)
                        SettingsActionRow(
                            title = stringResource(R.string.dashboard_about),
                            subtitle = "JARVIS AI architecture & version info",
                            icon = Icons.Outlined.Info,
                            accent = colors.statusOnline,
                            testTag = "settings_about_row",
                            onClick = { onOpenModal(DashboardModal.ABOUT) },
                        )
                        HorizontalDivider(color = colors.glassBorderSubtle)
                        SettingsActionRow(
                            title = "Clear Chat History",
                            subtitle = if (messageCount > 0) "$messageCount messages stored locally" else "No saved messages",
                            icon = Icons.Outlined.DeleteOutline,
                            accent = colors.statusError,
                            testTag = "settings_clear_history_row",
                            onClick = { showClearDialog = true },
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(10.dp)) }
        }
    }
}

@Composable
private fun SectionHeader(title: String, icon: ImageVector) {
    val colors = JarvisTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.glowPrimary,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.glowPrimary,
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val colors = JarvisTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF030811),
                checkedTrackColor = colors.glowPrimary,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.glowPrimary.copy(alpha = 0.14f),
            ),
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    val colors = JarvisTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textMuted,
        )
    }
}
