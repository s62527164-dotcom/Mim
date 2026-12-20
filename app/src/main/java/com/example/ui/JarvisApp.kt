package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppLanguage
import com.example.data.model.AssistantPhase
import com.example.data.model.DashboardModal
import com.example.data.model.JarvisTab
import com.example.ui.components.JarvisBackdrop
import com.example.ui.screens.AboutJarvisScreen
import com.example.ui.screens.ChatHistoryScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SystemInfoScreen
import com.example.ui.screens.VoiceScreen
import com.example.ui.theme.JarvisTheme

private data class NavDestinationItem(
    val tab: JarvisTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val NAV_ITEMS = listOf(
    NavDestinationItem(JarvisTab.HOME, Icons.Filled.Home, Icons.Outlined.Home),
    NavDestinationItem(JarvisTab.CHAT, Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat),
    NavDestinationItem(JarvisTab.VOICE, Icons.Filled.Mic, Icons.Outlined.Mic),
    NavDestinationItem(JarvisTab.SETTINGS, Icons.Filled.Settings, Icons.Outlined.Settings),
)

@Composable
fun JarvisApp(viewModel: JarvisViewModel) {
    val context = LocalContext.current
    val colors = JarvisTheme.colors

    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val activeModal by viewModel.activeModal.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val phase by viewModel.assistantPhase.collectAsStateWithLifecycle()
    val audioLevel by viewModel.audioLevel.collectAsStateWithLifecycle()
    val rmsDb by viewModel.rmsDb.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceError.collectAsStateWithLifecycle()
    val ttsReady by viewModel.ttsReady.collectAsStateWithLifecycle()
    val diagnostics by viewModel.diagnostics.collectAsStateWithLifecycle()
    val lastFailedPrompt by viewModel.lastFailedPrompt.collectAsStateWithLifecycle()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var pendingStartListeningAfterPermission by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasMicPermission = granted
        if (granted && pendingStartListeningAfterPermission) {
            pendingStartListeningAfterPermission = false
            viewModel.startVoiceInput(
                autoSend = true,
                navigateToChatOnResult = activeTab == JarvisTab.CHAT,
            )
        } else {
            pendingStartListeningAfterPermission = false
            if (!granted) {
                Toast.makeText(
                    context,
                    "Microphone permission is needed for voice input.",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    val triggerMicToggle: () -> Unit = {
        if (phase == AssistantPhase.LISTENING) {
            viewModel.stopVoiceInput()
        } else if (hasMicPermission) {
            viewModel.startVoiceInput(
                autoSend = true,
                navigateToChatOnResult = activeTab == JarvisTab.CHAT,
            )
        } else {
            pendingStartListeningAfterPermission = true
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Back from non-HOME tab returns to HOME
    if (activeModal == DashboardModal.NONE && activeTab != JarvisTab.HOME) {
        BackHandler {
            viewModel.selectTab(JarvisTab.HOME)
        }
    }

    val latestJarvisReply = remember(messages) {
        messages.lastOrNull { it.role == "model" && !it.isError }?.content.orEmpty()
    }

    JarvisBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            if (useNavRail) {
                // Expanded Tablet / Foldable Adaptive Layout with Navigation Rail
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    JarvisNavigationRail(
                        activeTab = activeTab,
                        onSelectTab = viewModel::selectTab,
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        JarvisScreenContent(
                            activeTab = activeTab,
                            activeModal = activeModal,
                            phase = phase,
                            audioLevel = audioLevel,
                            rmsDb = rmsDb,
                            partialTranscript = partialTranscript,
                            latestJarvisReply = latestJarvisReply,
                            streamingReply = streamingReply,
                            isThinking = isThinking,
                            isSpeaking = isSpeaking,
                            voiceError = voiceError,
                            hasMicPermission = hasMicPermission,
                            ttsReady = ttsReady,
                            settings = settings,
                            messages = messages,
                            diagnostics = diagnostics,
                            canRetry = !lastFailedPrompt.isNullOrBlank(),
                            onRequestMicPermission = {
                                pendingStartListeningAfterPermission = false
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            onToggleMic = triggerMicToggle,
                            onStopMic = viewModel::stopVoiceInput,
                            onStopSpeaking = viewModel::stopSpeaking,
                            onSendTextHome = { text ->
                                viewModel.sendMessage(text, navigateToChat = true)
                            },
                            onSendTextChat = { text ->
                                viewModel.sendMessage(text, navigateToChat = false)
                            },
                            onSendQuickVoicePrompt = { text ->
                                viewModel.sendMessage(
                                    rawText = text,
                                    navigateToChat = false,
                                    speakReplyOverride = true,
                                )
                            },
                            onSpeakText = { text -> viewModel.speakText(text) },
                            onRetryLast = viewModel::retryLastMessage,
                            onClearConversation = viewModel::clearConversation,
                            onDeleteMessage = viewModel::deleteMessage,
                            onSelectTab = viewModel::selectTab,
                            onOpenModal = viewModel::openModal,
                            onCloseModal = viewModel::closeModal,
                            onRefreshDiagnostics = viewModel::refreshDiagnostics,
                            onDismissVoiceError = viewModel::clearErrorBanner,
                            onSetDarkTheme = viewModel::setDarkTheme,
                            onSetLanguage = viewModel::setLanguage,
                            onSetVoiceProfile = viewModel::setVoiceProfile,
                            onSetResponseStyle = viewModel::setResponseStyle,
                            onSetAutoSpeak = viewModel::setAutoSpeak,
                            onSetTypingAnimation = viewModel::setTypingAnimation,
                            onSetShowTelemetry = viewModel::setShowTelemetry,
                            onSetSpeechRate = viewModel::setSpeechRate,
                            onSetVoicePitch = viewModel::setVoicePitch,
                            onTestVoice = {
                                val sample = if (settings.language == AppLanguage.BANGLA) {
                                    "শুভ সকাল, স্যার। আমি জার্ভিস, আপনার ব্যক্তিগত কৃত্রিম বুদ্ধিমত্তা সহকারী। সিস্টেম সম্পূর্ণ অনলাইন।"
                                } else {
                                    "Good morning, Sir. I am JARVIS, your personal AI assistant. All systems are online and ready."
                                }
                                viewModel.speakText(sample, settings.language)
                            },
                        )
                    }
                }
            } else {
                // Compact Handheld Smartphone Layout with 4-Tab Bottom Navigation
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (activeModal == DashboardModal.NONE) {
                            JarvisBottomBar(
                                activeTab = activeTab,
                                onSelectTab = viewModel::selectTab,
                            )
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        JarvisScreenContent(
                            activeTab = activeTab,
                            activeModal = activeModal,
                            phase = phase,
                            audioLevel = audioLevel,
                            rmsDb = rmsDb,
                            partialTranscript = partialTranscript,
                            latestJarvisReply = latestJarvisReply,
                            streamingReply = streamingReply,
                            isThinking = isThinking,
                            isSpeaking = isSpeaking,
                            voiceError = voiceError,
                            hasMicPermission = hasMicPermission,
                            ttsReady = ttsReady,
                            settings = settings,
                            messages = messages,
                            diagnostics = diagnostics,
                            canRetry = !lastFailedPrompt.isNullOrBlank(),
                            onRequestMicPermission = {
                                pendingStartListeningAfterPermission = false
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            onToggleMic = triggerMicToggle,
                            onStopMic = viewModel::stopVoiceInput,
                            onStopSpeaking = viewModel::stopSpeaking,
                            onSendTextHome = { text ->
                                viewModel.sendMessage(text, navigateToChat = true)
                            },
                            onSendTextChat = { text ->
                                viewModel.sendMessage(text, navigateToChat = false)
                            },
                            onSendQuickVoicePrompt = { text ->
                                viewModel.sendMessage(
                                    rawText = text,
                                    navigateToChat = false,
                                    speakReplyOverride = true,
                                )
                            },
                            onSpeakText = { text -> viewModel.speakText(text) },
                            onRetryLast = viewModel::retryLastMessage,
                            onClearConversation = viewModel::clearConversation,
                            onDeleteMessage = viewModel::deleteMessage,
                            onSelectTab = viewModel::selectTab,
                            onOpenModal = viewModel::openModal,
                            onCloseModal = viewModel::closeModal,
                            onRefreshDiagnostics = viewModel::refreshDiagnostics,
                            onDismissVoiceError = viewModel::clearErrorBanner,
                            onSetDarkTheme = viewModel::setDarkTheme,
                            onSetLanguage = viewModel::setLanguage,
                            onSetVoiceProfile = viewModel::setVoiceProfile,
                            onSetResponseStyle = viewModel::setResponseStyle,
                            onSetAutoSpeak = viewModel::setAutoSpeak,
                            onSetTypingAnimation = viewModel::setTypingAnimation,
                            onSetShowTelemetry = viewModel::setShowTelemetry,
                            onSetSpeechRate = viewModel::setSpeechRate,
                            onSetVoicePitch = viewModel::setVoicePitch,
                            onTestVoice = {
                                val sample = if (settings.language == AppLanguage.BANGLA) {
                                    "শুভ সকাল, স্যার। আমি জার্ভিস, আপনার ব্যক্তিগত কৃত্রিম বুদ্ধিমত্তা সহকারী। সিস্টেম সম্পূর্ণ অনলাইন।"
                                } else {
                                    "Good morning, Sir. I am JARVIS, your personal AI assistant. All systems are online and ready."
                                }
                                viewModel.speakText(sample, settings.language)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JarvisScreenContent(
    activeTab: JarvisTab,
    activeModal: DashboardModal,
    phase: AssistantPhase,
    audioLevel: Float,
    rmsDb: Float,
    partialTranscript: String,
    latestJarvisReply: String,
    streamingReply: String,
    isThinking: Boolean,
    isSpeaking: Boolean,
    voiceError: String?,
    hasMicPermission: Boolean,
    ttsReady: Boolean,
    settings: com.example.data.model.JarvisSettings,
    messages: List<com.example.data.local.ChatMessageEntity>,
    diagnostics: com.example.data.model.SystemDiagnostics,
    canRetry: Boolean,
    onRequestMicPermission: () -> Unit,
    onToggleMic: () -> Unit,
    onStopMic: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSendTextHome: (String) -> Unit,
    onSendTextChat: (String) -> Unit,
    onSendQuickVoicePrompt: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    onRetryLast: () -> Unit,
    onClearConversation: () -> Unit,
    onDeleteMessage: (Long) -> Unit,
    onSelectTab: (JarvisTab) -> Unit,
    onOpenModal: (DashboardModal) -> Unit,
    onCloseModal: () -> Unit,
    onRefreshDiagnostics: () -> Unit,
    onDismissVoiceError: () -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetVoiceProfile: (com.example.data.model.VoiceProfile) -> Unit,
    onSetResponseStyle: (com.example.data.model.ResponseStyle) -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onSetTypingAnimation: (Boolean) -> Unit,
    onSetShowTelemetry: (Boolean) -> Unit,
    onSetSpeechRate: (Float) -> Unit,
    onSetVoicePitch: (Float) -> Unit,
    onTestVoice: () -> Unit,
) {
    val destinationKey = if (activeModal != DashboardModal.NONE) {
        "modal_${activeModal.name}"
    } else {
        "tab_${activeTab.name}"
    }

    Crossfade(
        targetState = destinationKey,
        animationSpec = tween(durationMillis = 220),
        label = "jarvis_screen_crossfade",
    ) { key ->
        when (key) {
            "modal_CHAT_HISTORY" -> ChatHistoryScreen(
                messages = messages,
                onBack = onCloseModal,
                onDeleteMessage = onDeleteMessage,
                onSpeakMessage = onSpeakText,
                onOpenChat = {
                    onCloseModal()
                    onSelectTab(JarvisTab.CHAT)
                },
            )
            "modal_SYSTEM_INFO" -> SystemInfoScreen(
                diagnostics = diagnostics,
                onRefresh = onRefreshDiagnostics,
                onBack = onCloseModal,
            )
            "modal_ABOUT" -> AboutJarvisScreen(onBack = onCloseModal)
            "tab_HOME" -> HomeScreen(
                phase = phase,
                audioLevel = audioLevel,
                rmsDb = rmsDb,
                partialTranscript = partialTranscript,
                settings = settings,
                messageCount = messages.size,
                onActivateMic = onToggleMic,
                onStopMic = onStopMic,
                onStopSpeaking = onStopSpeaking,
                onSendText = onSendTextHome,
                onNavigateTab = onSelectTab,
                onOpenModal = onOpenModal,
                onToggleLanguage = {
                    val next = if (settings.language == AppLanguage.ENGLISH) {
                        AppLanguage.BANGLA
                    } else {
                        AppLanguage.ENGLISH
                    }
                    onSetLanguage(next)
                },
            )
            "tab_CHAT" -> ChatScreen(
                messages = messages,
                streamingReply = streamingReply,
                isThinking = isThinking,
                isSpeaking = isSpeaking,
                phase = phase,
                audioLevel = audioLevel,
                settings = settings,
                canRetry = canRetry,
                onSendMessage = onSendTextChat,
                onToggleMic = onToggleMic,
                onSpeakMessage = onSpeakText,
                onStopSpeaking = onStopSpeaking,
                onClearConversation = onClearConversation,
                onRetryLast = onRetryLast,
            )
            "tab_VOICE" -> VoiceScreen(
                phase = phase,
                audioLevel = audioLevel,
                rmsDb = rmsDb,
                partialTranscript = partialTranscript,
                latestJarvisReply = latestJarvisReply,
                streamingReply = streamingReply,
                voiceError = voiceError,
                hasMicPermission = hasMicPermission,
                settings = settings,
                ttsReady = ttsReady,
                onRequestPermission = onRequestMicPermission,
                onToggleMic = onToggleMic,
                onSelectLanguage = onSetLanguage,
                onSpeakText = onSpeakText,
                onStopSpeaking = onStopSpeaking,
                onQuickPrompt = onSendQuickVoicePrompt,
                onDismissError = onDismissVoiceError,
            )
            "tab_SETTINGS" -> SettingsScreen(
                settings = settings,
                messageCount = messages.size,
                onSetDarkTheme = onSetDarkTheme,
                onSetLanguage = onSetLanguage,
                onSetVoiceProfile = onSetVoiceProfile,
                onSetResponseStyle = onSetResponseStyle,
                onSetAutoSpeak = onSetAutoSpeak,
                onSetTypingAnimation = onSetTypingAnimation,
                onSetShowTelemetry = onSetShowTelemetry,
                onSetSpeechRate = onSetSpeechRate,
                onSetVoicePitch = onSetVoicePitch,
                onTestVoice = onTestVoice,
                onClearHistory = onClearConversation,
                onOpenModal = onOpenModal,
            )
        }
    }
}

@Composable
private fun JarvisBottomBar(
    activeTab: JarvisTab,
    onSelectTab: (JarvisTab) -> Unit,
) {
    val colors = JarvisTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.navBarBg)
            .drawBehind {
                drawLine(
                    color = colors.glowPrimary.copy(alpha = 0.28f),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .navigationBarsPadding(),
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            NAV_ITEMS.forEach { item ->
                val selected = activeTab == item.tab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(item.tab) },
                    modifier = Modifier.testTag("nav_tab_${item.tab.route}"),
                    icon = {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.tab.label,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    label = {
                        Text(
                            text = item.tab.label,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.glowPrimary,
                        selectedTextColor = colors.glowPrimary,
                        indicatorColor = colors.glowPrimary.copy(alpha = 0.16f),
                        unselectedIconColor = colors.textMuted,
                        unselectedTextColor = colors.textMuted,
                    ),
                )
            }
        }
    }
}

@Composable
private fun JarvisNavigationRail(
    activeTab: JarvisTab,
    onSelectTab: (JarvisTab) -> Unit,
) {
    val colors = JarvisTheme.colors
    NavigationRail(
        containerColor = colors.navBarBg,
        modifier = Modifier
            .fillMaxHeight()
            .border(
                width = 1.dp,
                color = colors.glassBorderSubtle,
                shape = RoundedCornerShape(topEnd = 0.dp, bottomEnd = 0.dp),
            ),
    ) {
        NAV_ITEMS.forEach { item ->
            val selected = activeTab == item.tab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(item.tab) },
                modifier = Modifier.testTag("rail_tab_${item.tab.route}"),
                icon = {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.tab.label,
                    )
                },
                label = {
                    Text(
                        text = item.tab.label,
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = colors.glowPrimary,
                    selectedTextColor = colors.glowPrimary,
                    indicatorColor = colors.glowPrimary.copy(alpha = 0.16f),
                    unselectedIconColor = colors.textMuted,
                    unselectedTextColor = colors.textMuted,
                ),
            )
        }
    }
}
