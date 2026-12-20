package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.JarvisTheme

/**
 * Full-bleed atmospheric backdrop featuring the obsidian hex radar texture in Dark Mode
 * or clean luminous cyber-frost radial glow in Light Mode.
 */
@Composable
fun JarvisBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = JarvisTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundDeep)
    ) {
        if (colors.isDark) {
            Image(
                painter = painterResource(id = R.drawable.img_jarvis_backdrop_1797724133746),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.62f,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0x9903050A),
                                0.45f to Color(0x40051120),
                                1.0f to Color(0xE803050A),
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0x2800A8CC),
                                    Color(0x140066CC),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.25f),
                                radius = size.maxDimension * 0.65f,
                            )
                        )
                    }
            )
        }
        content()
    }
}

/**
 * Glassmorphism card container with neon cyan-to-blue gradient border edge.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderWidth: Dp = 1.dp,
    elevated: Boolean = false,
    highlightColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = JarvisTheme.colors
    val primaryEdge = highlightColor ?: colors.glowPrimary
    val secondaryEdge = highlightColor?.copy(alpha = 0.35f) ?: colors.glowSecondary.copy(alpha = 0.35f)

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            primaryEdge.copy(alpha = if (colors.isDark) 0.52f else 0.40f),
            secondaryEdge,
            primaryEdge.copy(alpha = if (colors.isDark) 0.16f else 0.14f),
        )
    )

    val bgBrush = if (colors.isDark) {
        Brush.linearGradient(
            colors = if (elevated) {
                listOf(Color(0xE613223D), Color(0xD90A1324))
            } else {
                listOf(Color(0xCC0E1A30), Color(0xB8070D19))
            }
        )
    } else {
        Brush.linearGradient(
            colors = if (elevated) {
                listOf(Color(0xFAFFFFFF), Color(0xF0E6F2FC))
            } else {
                listOf(Color(0xF2FFFFFF), Color(0xE8F3F8FD))
            }
        )
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = primaryEdge),
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(width = borderWidth, brush = borderBrush, shape = shape)
            .then(clickableModifier),
        content = content,
    )
}

/**
 * Animated neon status pill badge (e.g. SYSTEM ONLINE, LISTENING, PROCESSING, SPEAKING).
 */
@Composable
fun CyberStatusBadge(
    text: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
    pulseActive: Boolean = true,
) {
    val colors = JarvisTheme.colors
    val infiniteTransition = rememberInfiniteTransition(label = "status_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "status_dot_alpha",
    )

    val effectiveAlpha = if (pulseActive) pulseAlpha else 1f

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(dotColor.copy(alpha = if (colors.isDark) 0.12f else 0.10f))
            .border(
                width = 1.dp,
                color = dotColor.copy(alpha = if (colors.isDark) 0.45f else 0.35f),
                shape = RoundedCornerShape(50),
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .drawBehind {
                    drawCircle(
                        color = dotColor.copy(alpha = 0.38f * effectiveAlpha),
                        radius = size.minDimension * 1.1f,
                    )
                }
                .clip(CircleShape)
                .background(dotColor.copy(alpha = effectiveAlpha)),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = dotColor,
        )
    }
}
