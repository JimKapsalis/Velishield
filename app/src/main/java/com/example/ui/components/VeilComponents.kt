package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.TrafficSample
import com.example.data.VpnStatus
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmbientCyanGlow
import com.example.ui.theme.AmbientEmeraldGlow
import com.example.ui.theme.AmbientSapphireGlow
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlassSheenOverlay
import com.example.ui.theme.GlassSpecularBottom
import com.example.ui.theme.GlassSpecularMid
import com.example.ui.theme.GlassSpecularTop
import com.example.ui.theme.MonoLarge
import com.example.ui.theme.MonoSmall
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PureOledBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Lightweight GPU-cached ambient obsidian backdrop with subtle glowing glass orbs.
 * Zero bitmap allocations and zero per-frame recomputation for maximum battery life.
 */
@Composable
fun GlassBackdrop(
    oledPureBlack: Boolean,
    isProtected: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val baseBg = if (oledPureBlack) PureOledBlack else ObsidianVoid
    val primaryGlow = if (isProtected) AmbientEmeraldGlow else AmbientSapphireGlow
    val secondaryGlow = if (oledPureBlack) Color.Transparent else AmbientCyanGlow

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
            .drawWithCache {
                val topOrb = Brush.radialGradient(
                    colors = listOf(primaryGlow.copy(alpha = if (oledPureBlack) 0.10f else 0.24f), Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.08f),
                    radius = size.width * 0.85f,
                )
                val sideOrb = Brush.radialGradient(
                    colors = listOf(secondaryGlow.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.34f),
                    radius = size.width * 0.72f,
                )
                val bottomOrb = Brush.radialGradient(
                    colors = listOf(AmbientEmeraldGlow.copy(alpha = if (oledPureBlack) 0.05f else 0.10f), Color.Transparent),
                    center = Offset(size.width * 0.50f, size.height * 0.96f),
                    radius = size.width * 0.65f,
                )
                onDrawBehind {
                    drawRect(topOrb)
                    if (!oledPureBlack) {
                        drawRect(sideOrb)
                        drawRect(bottomOrb)
                    }
                }
            },
    ) {
        content()
    }
}

/**
 * Modern frosted obsidian glass card with animated border glow, diagonal specular bevel,
 * and delicate top-edge glass refraction highlight.
 */
@Composable
fun VeilCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentPadding: Dp = 16.dp,
    cornerRadius: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val animatedBorderTop by animateColorAsState(
        targetValue = borderColor?.copy(alpha = 0.68f) ?: GlassSpecularTop,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "card_bevel_top",
    )
    val animatedBorderMid by animateColorAsState(
        targetValue = borderColor?.copy(alpha = 0.24f) ?: GlassSpecularMid,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "card_bevel_mid",
    )
    val animatedBorderBottom by animateColorAsState(
        targetValue = borderColor?.copy(alpha = 0.09f) ?: GlassSpecularBottom,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "card_bevel_bottom",
    )

    val bevelBrush = Brush.linearGradient(
        colors = listOf(animatedBorderTop, animatedBorderMid, animatedBorderBottom)
    )
    val sheenBrush = remember {
        Brush.verticalGradient(
            colors = listOf(GlassSheenOverlay, Color.Transparent)
        )
    }
    val topHighlightColor = borderColor?.copy(alpha = 0.36f) ?: Color.White.copy(alpha = 0.24f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor)
            .background(sheenBrush)
            .drawWithCache {
                val highlightBrush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        topHighlightColor,
                        Color.Transparent,
                    ),
                    startX = size.width * 0.08f,
                    endX = size.width * 0.92f,
                )
                onDrawWithContent {
                    drawContent()
                    // Crisp top-edge glass refraction hairline
                    drawLine(
                        brush = highlightBrush,
                        start = Offset(size.width * 0.10f, 0.8.dp.toPx()),
                        end = Offset(size.width * 0.90f, 0.8.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            .border(width = 1.dp, brush = bevelBrush, shape = shape),
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Battery-friendly frosted glass shimmer effect.
 * ONLY runs an infinite transition while [active] is true — zero GPU cost at rest.
 */
fun Modifier.glassShimmer(
    active: Boolean = true,
    accentTint: Color = Color.White,
): Modifier = composed {
    if (!active) return@composed this
    val transition = rememberInfiniteTransition(label = "glass_shimmer")
    val progress by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_progress",
    )
    drawWithContent {
        drawContent()
        val width = size.width
        val startX = width * progress
        val brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                accentTint.copy(alpha = 0.14f),
                accentTint.copy(alpha = 0.22f),
                accentTint.copy(alpha = 0.14f),
                Color.Transparent,
            ),
            start = Offset(startX - width * 0.45f, 0f),
            end = Offset(startX + width * 0.45f, size.height),
        )
        drawRect(brush = brush)
    }
}

@Composable
fun GlassShimmerBlock(
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
    cornerRadius: Dp = 8.dp,
    accentTint: Color = CyanAccent,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.75.dp, Color.White.copy(alpha = 0.08f), shape)
            .glassShimmer(active = true, accentTint = accentTint),
    )
}

@Composable
fun StatusPill(
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    leadingDot: Boolean = true,
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(accentColor.copy(alpha = 0.14f))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(accentColor.copy(alpha = 0.45f), accentColor.copy(alpha = 0.14f))
                ),
                shape = shape,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leadingDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
            }
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun ToggleRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                onClick = { onCheckedChange(!checked) },
                role = Role.Switch,
            )
            .padding(vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(iconTint.copy(alpha = 0.14f))
                .border(1.dp, iconTint.copy(alpha = 0.25f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = Color.White.copy(alpha = 0.08f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.18f),
            ),
        )
    }
}

/**
 * Liquid Obsidian Glass Power Orb with tactile spring physics on toggle.
 * Ultra battery-efficient: ZERO infinite animations run while DISCONNECTED/ERROR or in Eco Mode!
 */
@Composable
fun PowerShieldButton(
    status: VpnStatus,
    ecoMode: Boolean,
    isScreenActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val primaryAccent by animateColorAsState(
        targetValue = when (status) {
            VpnStatus.CONNECTED -> EmeraldPrimary
            VpnStatus.CONNECTING -> CyanAccent
            VpnStatus.ERROR -> CoralAlert
            VpnStatus.DISCONNECTED -> TextSecondary
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "shield_accent",
    )

    // Bouncy spring scale on core glass dome when toggling or pressing
    val buttonScale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.91f
            status == VpnStatus.CONNECTING -> 0.97f
            status == VpnStatus.CONNECTED -> 1.045f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "orb_scale",
    )

    // Outer frosted ring expands smoothly with spring physics on connect
    val outerRingFactor by animateFloatAsState(
        targetValue = when (status) {
            VpnStatus.CONNECTED -> 0.85f
            VpnStatus.CONNECTING -> 0.80f
            else -> 0.74f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "outer_ring_factor",
    )

    // Ambient halo glow intensity settles cleanly with spring physics
    val haloAlpha by animateFloatAsState(
        targetValue = when (status) {
            VpnStatus.CONNECTED -> 0.30f
            VpnStatus.CONNECTING -> 0.22f
            else -> 0.09f
        },
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "halo_alpha",
    )

    // Subtle specular ring rotation snap on state toggle
    val ringRotation by animateFloatAsState(
        targetValue = if (status == VpnStatus.CONNECTED) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "ring_rotation",
    )

    val shouldAnimatePulse = isScreenActive && status == VpnStatus.CONNECTED && !ecoMode
    val shouldAnimateSpinner = isScreenActive && status == VpnStatus.CONNECTING

    val pulseValue: Float = if (shouldAnimatePulse) {
        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
        val p by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "p",
        )
        p
    } else {
        0f
    }

    val spinValue: Float = if (shouldAnimateSpinner) {
        val infiniteTransition = rememberInfiniteTransition(label = "spin")
        val s by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "s",
        )
        s
    } else {
        0f
    }

    val cdText = stringResource(R.string.cd_connect_shield)

    Box(
        modifier = modifier
            .size(218.dp)
            .semantics { contentDescription = cdText },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = ringRotation },
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f

            // Ambient radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryAccent.copy(alpha = haloAlpha), Color.Transparent),
                    center = center,
                    radius = maxR,
                ),
                radius = maxR,
                center = center,
            )

            // Outer spring-expanded frosted glass ring
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (status == VpnStatus.CONNECTED) 0.24f else 0.12f),
                        primaryAccent.copy(alpha = if (status == VpnStatus.CONNECTED) 0.38f else 0.08f),
                        Color.White.copy(alpha = 0.06f),
                        Color.White.copy(alpha = if (status == VpnStatus.CONNECTED) 0.24f else 0.12f),
                    ),
                    center = center,
                ),
                radius = maxR * outerRingFactor,
                center = center,
                style = Stroke(width = 1.2.dp.toPx()),
            )

            // Static precision halo (replaces infinite animation in Eco Mode)
            if (status == VpnStatus.CONNECTED) {
                drawCircle(
                    color = EmeraldPrimary.copy(alpha = 0.58f),
                    radius = maxR * 0.70f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }

            // Optional slow pulse ring (disabled in Eco Mode to save GPU/battery)
            if (shouldAnimatePulse) {
                val r = maxR * (0.69f + 0.27f * pulseValue)
                drawCircle(
                    color = EmeraldPrimary.copy(alpha = (1f - pulseValue) * 0.34f),
                    radius = r,
                    center = center,
                    style = Stroke(width = 1.75.dp.toPx()),
                )
            }

            // Rotating arc only during handshake
            if (shouldAnimateSpinner) {
                drawArc(
                    color = CyanAccent,
                    startAngle = spinValue,
                    sweepAngle = 100f,
                    useCenter = false,
                    topLeft = Offset(center.x - maxR * 0.73f, center.y - maxR * 0.73f),
                    size = Size(maxR * 1.46f, maxR * 1.46f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        // Core liquid glass dome button with subtle shimmer when linking
        val domeFill = Brush.verticalGradient(
            colors = if (status == VpnStatus.CONNECTED) {
                listOf(EmeraldPrimary.copy(alpha = 0.28f), Color(0xCC06201A))
            } else if (status == VpnStatus.CONNECTING) {
                listOf(CyanAccent.copy(alpha = 0.22f), Color(0xCC071C2B))
            } else {
                listOf(Color.White.copy(alpha = 0.15f), Color(0xCC0E1420))
            }
        )
        val domeBorder = Brush.linearGradient(
            colors = listOf(
                if (status == VpnStatus.CONNECTED) EmeraldPrimary.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.38f),
                primaryAccent.copy(alpha = 0.30f),
                Color.White.copy(alpha = 0.08f),
            )
        )

        Box(
            modifier = Modifier
                .scale(buttonScale)
                .size(136.dp)
                .clip(CircleShape)
                .background(domeFill)
                .glassShimmer(active = shouldAnimateSpinner, accentTint = CyanAccent)
                .border(width = 1.5.dp, brush = domeBorder, shape = CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = primaryAccent),
                    role = Role.Button,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClick()
                    },
                )
                .testTag("power_shield_button"),
            contentAlignment = Alignment.Center,
        ) {
            // Subtle top specular glass reflection arc
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.36f), Color.Transparent)
                    ),
                    startAngle = 210f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(14.dp.toPx(), 10.dp.toPx()),
                    size = Size(size.width - 28.dp.toPx(), size.height * 0.55f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            AnimatedContent(
                targetState = status,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(
                        initialScale = 0.72f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                    )) togetherWith (fadeOut(tween(120)) + scaleOut(targetScale = 0.78f))
                },
                label = "orb_icon_state",
            ) { state ->
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = when (state) {
                            VpnStatus.CONNECTED -> Icons.Rounded.GppGood
                            VpnStatus.CONNECTING -> Icons.Rounded.Sync
                            else -> Icons.Rounded.PowerSettingsNew
                        },
                        contentDescription = null,
                        tint = if (state == VpnStatus.CONNECTED) EmeraldPrimary else if (state == VpnStatus.CONNECTING) CyanAccent else TextPrimary,
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when (state) {
                            VpnStatus.CONNECTED -> "PROTECTED"
                            VpnStatus.CONNECTING -> "LINKING"
                            VpnStatus.ERROR -> "RETRY"
                            VpnStatus.DISCONNECTED -> "CONNECT"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (state == VpnStatus.CONNECTED) EmeraldPrimary else if (state == VpnStatus.CONNECTING) CyanAccent else TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
fun TrafficSparklineChart(
    samples: List<TrafficSample>,
    modifier: Modifier = Modifier,
) {
    val baselineColor = Color.White.copy(alpha = 0.12f)
    val barAllowedColor = CyanAccent.copy(alpha = 0.55f)
    val barBlockedColor = EmeraldPrimary

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(86.dp),
    ) {
        val buckets = if (samples.isEmpty()) {
            List(16) { TrafficSample(0, 0) }
        } else {
            samples.takeLast(18)
        }
        val maxVal = buckets.maxOfOrNull { it.totalQueriesDelta }?.coerceAtLeast(4) ?: 4
        val count = buckets.size
        val slotWidth = size.width / count.toFloat()
        val barWidth = (slotWidth * 0.52f).coerceAtLeast(4.dp.toPx())

        drawLine(
            color = baselineColor,
            start = Offset(0f, size.height - 2.dp.toPx()),
            end = Offset(size.width, size.height - 2.dp.toPx()),
            strokeWidth = 1.dp.toPx(),
        )

        buckets.forEachIndexed { idx, sample ->
            val x = idx * slotWidth + (slotWidth - barWidth) / 2f
            val totalRatio = (sample.totalQueriesDelta.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
            val blockedRatio = (sample.blockedDelta.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
            val totalHeight = (totalRatio * (size.height - 10.dp.toPx())).coerceAtLeast(3.dp.toPx())
            val blockedHeight = if (sample.blockedDelta > 0) {
                (blockedRatio * (size.height - 10.dp.toPx())).coerceAtLeast(3.dp.toPx())
            } else {
                0f
            }

            drawRoundRect(
                color = if (sample.totalQueriesDelta > 0) barAllowedColor else baselineColor.copy(alpha = 0.5f),
                topLeft = Offset(x, size.height - 2.dp.toPx() - totalHeight),
                size = Size(barWidth, totalHeight),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            if (blockedHeight > 0f) {
                drawRoundRect(
                    color = barBlockedColor,
                    topLeft = Offset(x, size.height - 2.dp.toPx() - blockedHeight),
                    size = Size(barWidth, blockedHeight),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
            }
        }
    }
}

@Composable
fun RiskScoreGauge(
    score: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    val gaugeColor = when {
        score <= 0 -> EmeraldPrimary
        score < 30 -> CyanAccent
        score < 60 -> AmberWarning
        else -> CoralAlert
    }
    val animatedSweep by animateFloatAsState(
        targetValue = (score.coerceIn(0, 100) / 100f) * 260f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "risk_arc",
    )

    Box(
        modifier = modifier.size(108.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = Color.White.copy(alpha = 0.10f),
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (animatedSweep > 0f) {
                drawArc(
                    color = gaugeColor,
                    startAngle = 140f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = score.toString(),
                style = MonoLarge,
                color = gaugeColor,
            )
            Text(
                text = label.uppercase(),
                style = MonoSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp),
                color = TextSecondary,
            )
        }
    }
}

@Composable
fun MetricMiniTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .background(Brush.verticalGradient(listOf(GlassSheenOverlay, Color.Transparent)))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(GlassSpecularTop, GlassSpecularBottom)
                ),
                shape = shape,
            ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MonoLarge,
                color = accent,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary.copy(alpha = 0.82f),
        )
    }
}
