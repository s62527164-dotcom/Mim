package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import com.example.data.model.AssistantPhase
import com.example.ui.theme.JarvisTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated circular Iron Man / JARVIS-inspired holographic AI voice visualizer.
 * Reacts in real time to normalized microphone / TTS [audioLevel] (0f..1f) with
 * layered neon cyan glowing halos, counter-rotating segmented HUD arcs,
 * 64 symmetrical radial audio spectrum bars, expanding pulse shockwaves,
 * and a luminous plasma core.
 */
@Composable
fun JarvisVoiceVisualizer(
    phase: AssistantPhase,
    audioLevel: Float,
    modifier: Modifier = Modifier,
    showCoreLabel: Boolean = true,
    coreLabel: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = JarvisTheme.colors
    val haptics = LocalHapticFeedback.current

    // Smooth real-time audio amplitude with spring physics so RMS updates feel organic
    val smoothedAudio by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "smoothed_audio_level",
    )

    val phaseEnergy by animateFloatAsState(
        targetValue = when (phase) {
            AssistantPhase.IDLE -> 0.14f
            AssistantPhase.LISTENING -> 0.55f + smoothedAudio * 0.45f
            AssistantPhase.THINKING -> 0.62f
            AssistantPhase.SPEAKING -> 0.52f + smoothedAudio * 0.48f
            AssistantPhase.ERROR -> 0.35f
        },
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "phase_energy",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_orb_anim")

    val primaryRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    AssistantPhase.THINKING -> 4200
                    AssistantPhase.LISTENING -> 9000
                    AssistantPhase.SPEAKING -> 7500
                    else -> 22000
                },
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "primary_rotation",
    )

    val reverseRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    AssistantPhase.THINKING -> 3200
                    AssistantPhase.LISTENING -> 11000
                    AssistantPhase.SPEAKING -> 9500
                    else -> 28000
                },
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "reverse_rotation",
    )

    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )

    val shockwaveProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (phase == AssistantPhase.IDLE) 3400 else 1500,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shockwave_progress",
    )

    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "core_breathe",
    )

    // Choose neon accent colors dynamically per assistant phase
    val primaryGlow = when (phase) {
        AssistantPhase.ERROR -> colors.statusError
        AssistantPhase.SPEAKING -> colors.statusOnline
        else -> colors.glowPrimary
    }
    val secondaryGlow = when (phase) {
        AssistantPhase.ERROR -> Color(0xFFFF8A65)
        AssistantPhase.SPEAKING -> colors.glowPrimary
        else -> colors.glowSecondary
    }
    val brightCore = when (phase) {
        AssistantPhase.ERROR -> Color(0xFFFFD0D6)
        else -> colors.glowCore
    }

    val statusText = coreLabel ?: when (phase) {
        AssistantPhase.IDLE -> "READY"
        AssistantPhase.LISTENING -> "LISTENING"
        AssistantPhase.THINKING -> "THINKING"
        AssistantPhase.SPEAKING -> "SPEAKING"
        AssistantPhase.ERROR -> "ALERT"
    }

    val accessibilityText = when (phase) {
        AssistantPhase.IDLE -> "JARVIS voice visualizer ready. Tap to activate microphone."
        AssistantPhase.LISTENING -> "JARVIS is listening. Tap to stop."
        AssistantPhase.THINKING -> "JARVIS is processing your request."
        AssistantPhase.SPEAKING -> "JARVIS is speaking. Tap to stop."
        AssistantPhase.ERROR -> "Voice alert. Tap to retry microphone."
    }

    val clickModifier = if (onClick != null) {
        Modifier
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = primaryGlow),
                role = Role.Button,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
            )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .testTag("jarvis_voice_visualizer")
            .semantics { contentDescription = accessibilityText }
            .then(clickModifier),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = minDim / 2f
            val effectiveLevel = maxOf(
                smoothedAudio,
                when (phase) {
                    AssistantPhase.THINKING -> 0.34f + 0.16f * sin(wavePhase * 2f)
                    AssistantPhase.LISTENING -> 0.18f + 0.08f * sin(wavePhase * 3f)
                    AssistantPhase.SPEAKING -> 0.25f + 0.12f * sin(wavePhase * 2.5f)
                    AssistantPhase.IDLE -> 0.06f * breathe
                    AssistantPhase.ERROR -> 0.20f
                }
            ).coerceIn(0f, 1f)

            // 1. Multi-layer ambient neon radial halo that blooms with audio input
            val outerBloomRadius = maxRadius * (0.86f + effectiveLevel * 0.14f)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to primaryGlow.copy(alpha = (0.30f + phaseEnergy * 0.25f).coerceAtMost(0.58f)),
                        0.42f to primaryGlow.copy(alpha = (0.14f + effectiveLevel * 0.22f).coerceAtMost(0.36f)),
                        0.72f to secondaryGlow.copy(alpha = (0.06f + effectiveLevel * 0.10f).coerceAtMost(0.18f)),
                        1.0f to Color.Transparent,
                    ),
                    center = center,
                    radius = outerBloomRadius,
                ),
                radius = outerBloomRadius,
                center = center,
            )

            // 2. Expanding concentric shockwave pulse rings (2 staggered waves)
            for (waveIdx in 0..1) {
                val p = (shockwaveProgress + waveIdx * 0.5f) % 1f
                val pulseRadius = maxRadius * (0.38f + p * (0.50f + effectiveLevel * 0.12f))
                val pulseAlpha = (1f - p) * when (phase) {
                    AssistantPhase.IDLE -> 0.16f
                    AssistantPhase.LISTENING, AssistantPhase.SPEAKING -> 0.42f + effectiveLevel * 0.28f
                    AssistantPhase.THINKING -> 0.35f
                    AssistantPhase.ERROR -> 0.32f
                }
                drawCircle(
                    color = primaryGlow.copy(alpha = pulseAlpha.coerceIn(0f, 0.7f)),
                    radius = pulseRadius,
                    center = center,
                    style = Stroke(width = (1.2f + (1f - p) * 2.2f).dp.toPx()),
                )
            }

            // 3. Outer compass degree tick-marks bezel
            val tickOuterR = maxRadius * 0.90f
            val tickInnerBaseR = maxRadius * 0.855f
            rotate(degrees = primaryRotation * 0.35f, pivot = center) {
                val totalTicks = 60
                for (i in 0 until totalTicks) {
                    val angleRad = (i * 360f / totalTicks) * (PI / 180.0)
                    val isMajor = i % 5 == 0
                    val innerR = if (isMajor) tickInnerBaseR - maxRadius * 0.025f else tickInnerBaseR
                    val start = Offset(
                        center.x + (cos(angleRad) * innerR).toFloat(),
                        center.y + (sin(angleRad) * innerR).toFloat(),
                    )
                    val end = Offset(
                        center.x + (cos(angleRad) * tickOuterR).toFloat(),
                        center.y + (sin(angleRad) * tickOuterR).toFloat(),
                    )
                    drawLine(
                        color = if (isMajor) {
                            primaryGlow.copy(alpha = 0.65f + effectiveLevel * 0.30f)
                        } else {
                            secondaryGlow.copy(alpha = 0.28f + effectiveLevel * 0.25f)
                        },
                        start = start,
                        end = end,
                        strokeWidth = (if (isMajor) 2.dp else 1.dp).toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            // 4. Outer segmented counter-rotating HUD arc ring
            val outerArcR = maxRadius * 0.79f
            val outerArcStroke = Stroke(width = (3.0f + effectiveLevel * 1.4f).dp.toPx(), cap = StrokeCap.Round)
            rotate(degrees = primaryRotation, pivot = center) {
                val arcRect = Size(outerArcR * 2f, outerArcR * 2f)
                val arcTopLeft = Offset(center.x - outerArcR, center.y - outerArcR)
                val segments = listOf(0f to 62f, 92f to 42f, 165f to 78f, 275f to 52f)
                segments.forEachIndexed { idx, (startAngle, sweep) ->
                    drawArc(
                        color = if (idx % 2 == 0) {
                            primaryGlow.copy(alpha = 0.78f)
                        } else {
                            secondaryGlow.copy(alpha = 0.62f)
                        },
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcRect,
                        style = outerArcStroke,
                    )
                }
            }

            // 5. Real-time 64-bar radial audio spectrum waveform!
            val barCount = 64
            val barBaseRadius = maxRadius * 0.50f
            val maxBarLength = maxRadius * 0.24f
            for (i in 0 until barCount) {
                val frac = i.toFloat() / barCount.toFloat()
                val theta = frac * (2.0 * PI) - PI / 2.0
                val symFreq = abs(sin(theta * 3.0 + wavePhase)) * 0.52 +
                    abs(cos(theta * 5.0 - wavePhase * 1.4f)) * 0.30 +
                    abs(sin(theta * 8.0 + wavePhase * 2.1f)) * 0.18

                val amplitudeFactor = when (phase) {
                    AssistantPhase.IDLE -> 0.12f + 0.08f * symFreq.toFloat()
                    AssistantPhase.LISTENING -> (0.20f + effectiveLevel * 0.95f) *
                        (0.35f + 0.75f * symFreq.toFloat())
                    AssistantPhase.SPEAKING -> (0.24f + effectiveLevel * 0.90f) *
                        (0.32f + 0.78f * symFreq.toFloat())
                    AssistantPhase.THINKING -> (0.28f + 0.38f * abs(sin(theta * 2.0 - wavePhase * 2.0)).toFloat()) *
                        (0.45f + 0.55f * symFreq.toFloat())
                    AssistantPhase.ERROR -> 0.20f + 0.25f * symFreq.toFloat()
                }.coerceIn(0.08f, 1.0f)

                val barLen = maxBarLength * amplitudeFactor
                val startR = barBaseRadius
                val endR = barBaseRadius + barLen
                val start = Offset(
                    center.x + (cos(theta) * startR).toFloat(),
                    center.y + (sin(theta) * startR).toFloat(),
                )
                val end = Offset(
                    center.x + (cos(theta) * endR).toFloat(),
                    center.y + (sin(theta) * endR).toFloat(),
                )

                val barColor = if (amplitudeFactor > 0.62f) brightCore else primaryGlow
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            secondaryGlow.copy(alpha = 0.45f),
                            barColor.copy(alpha = (0.55f + amplitudeFactor * 0.45f).coerceAtMost(1f)),
                        ),
                        start = start,
                        end = end,
                    ),
                    start = start,
                    end = end,
                    strokeWidth = (2.1f + effectiveLevel * 1.1f).dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // 6. Mid counter-rotating tech ring with thin orbital glow
            val midRingR = maxRadius * 0.46f
            rotate(degrees = reverseRotation, pivot = center) {
                val midRect = Size(midRingR * 2f, midRingR * 2f)
                val midTopLeft = Offset(center.x - midRingR, center.y - midRingR)
                val midStroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                listOf(10f to 88f, 128f to 96f, 250f to 80f).forEach { (startAngle, sweep) ->
                    drawArc(
                        color = brightCore.copy(alpha = 0.72f),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = midTopLeft,
                        size = midRect,
                        style = midStroke,
                    )
                }
            }

            // 7. Inner luminous core sphere
            val coreScale = 0.94f + (breathe - 0.88f) * 0.45f + effectiveLevel * 0.14f
            val coreRadius = maxRadius * 0.35f * coreScale
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to (if (colors.isDark) Color(0xFF0A2438) else Color(0xFFEAF7FF)),
                        0.68f to (if (colors.isDark) Color(0xFF061524) else Color(0xFFD2EEFC)),
                        0.90f to primaryGlow.copy(alpha = 0.38f + effectiveLevel * 0.35f),
                        1.0f to primaryGlow.copy(alpha = 0.85f),
                    ),
                    center = center,
                    radius = coreRadius,
                ),
                radius = coreRadius,
                center = center,
            )

            // Crisp neon inner rim stroke
            drawCircle(
                color = brightCore.copy(alpha = 0.72f + effectiveLevel * 0.28f),
                radius = coreRadius,
                center = center,
                style = Stroke(width = (1.6f + effectiveLevel * 1.4f).dp.toPx()),
            )
        }

        if (showCoreLabel) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleSmall,
                    color = primaryGlow,
                )
                if (phase == AssistantPhase.LISTENING || phase == AssistantPhase.SPEAKING) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${(smoothedAudio * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = brightCore.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

/**
 * Compact live horizontal audio amplitude bar meter driven by real-time RMS level.
 */
@Composable
fun NeonAudioLevelBar(
    audioLevel: Float,
    rmsDb: Float,
    phase: AssistantPhase,
    modifier: Modifier = Modifier,
) {
    val colors = JarvisTheme.colors
    val smoothed by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "meter_level",
    )
    val accent = when (phase) {
        AssistantPhase.SPEAKING -> colors.statusOnline
        AssistantPhase.ERROR -> colors.statusError
        else -> colors.glowPrimary
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "AUDIO",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(10.dp),
        ) {
            val segCount = 24
            val gap = 3.dp.toPx()
            val segWidth = ((size.width - gap * (segCount - 1)) / segCount).coerceAtLeast(2f)
            val activeCount = (smoothed * segCount).toInt().coerceIn(0, segCount)
            for (i in 0 until segCount) {
                val x = i * (segWidth + gap)
                val isLit = i < activeCount
                drawLine(
                    color = if (isLit) {
                        if (i > segCount * 0.78f) colors.glowCore else accent
                    } else {
                        accent.copy(alpha = 0.14f)
                    },
                    start = Offset(x + segWidth / 2f, size.height * 0.18f),
                    end = Offset(x + segWidth / 2f, size.height * 0.82f),
                    strokeWidth = segWidth,
                    cap = StrokeCap.Round,
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = String.format("%.1f dB", rmsDb.coerceAtLeast(0f)),
            style = MaterialTheme.typography.labelSmall,
            color = if (smoothed > 0.05f) accent else colors.textMuted,
        )
    }
}
