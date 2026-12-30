package com.example.ui.glass

import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.LocalGlassTheme
import com.example.ui.theme.LocalTiltOffset
import com.example.ui.theme.MistGray
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SilverWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusCompleted
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-bleed atmospheric Liquid Glass background supporting built-in gradients,
 * local gallery image via Photo Picker (with API 12+ hardware blur + scrim fallback),
 * darkness control, and subtle gyroscope-driven electric aura bloom.
 */
@Composable
fun LiquidBackgroundLayer(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val cfg = LocalGlassTheme.current
    val tilt = LocalTiltOffset.current
    val accent = cfg.accent
    val grad = cfg.gradient

    val infinite = rememberInfiniteTransition(label = "bg_aura")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val effectivePulse = if (cfg.animationsEnabled) pulse else 0.35f

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Base gradient canvas
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(grad.topColor, grad.midColor, grad.bottomColor)
                    )
                )
        )

        // 2. Optional user-selected gallery wallpaper (zero-permission Photo Picker URI)
        if (!cfg.backgroundImageUri.isNullOrBlank()) {
            val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && cfg.backgroundBlur > 0f) {
                Modifier.blur(cfg.backgroundBlur.dp)
            } else {
                Modifier
            }
            AsyncImage(
                model = Uri.parse(cfg.backgroundImageUri),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier)
            )
            // Darkness + frosted fallback scrim
            val extraFallbackAlpha = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                (cfg.backgroundBlur / 120f).coerceIn(0f, 0.25f)
            } else 0f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack.copy(alpha = (cfg.backgroundDarkness + extraFallbackAlpha).coerceIn(0.15f, 0.92f)))
            )
        }

        // 3. Dynamic ambient radial aura blooms shifting softly with gyroscope tilt
        Canvas(modifier = Modifier.fillMaxSize()) {
            val shiftX = tilt.first * size.width * 0.08f
            val shiftY = tilt.second * size.height * 0.06f
            val glowAlpha = (0.14f + 0.08f * effectivePulse) * (0.4f + cfg.glowIntensity * 0.6f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = glowAlpha),
                        grad.auraColor.copy(alpha = glowAlpha * 0.35f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.22f + shiftX, size.height * 0.14f + shiftY),
                    radius = size.width * 0.95f
                ),
                center = Offset(size.width * 0.22f + shiftX, size.height * 0.14f + shiftY),
                radius = size.width * 0.95f
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        cfg.accentSecondary.copy(alpha = glowAlpha * 0.65f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f - shiftX, size.height * 0.72f - shiftY),
                    radius = size.width * 0.82f
                ),
                center = Offset(size.width * 0.88f - shiftX, size.height * 0.72f - shiftY),
                radius = size.width * 0.82f
            )

            // Subtle crisp hairline grid shimmer at top edge
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.03f), Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.25f
                )
            )
        }

        content()
    }
}

/**
 * Multi-pass glowing border modifier giving Liquid Glass panels a luminous specular rim.
 */
@Composable
fun Modifier.glowBorder(
    cornerRadius: Dp = 24.dp,
    accentColor: Color = LocalGlassTheme.current.accent,
    strokeWidth: Dp = 1.dp,
    glowStrength: Float = LocalGlassTheme.current.glowIntensity,
    highlighted: Boolean = false
): Modifier {
    val tilt = LocalTiltOffset.current
    val effectiveGlow = if (highlighted) (glowStrength + 0.35f).coerceAtMost(1.25f) else glowStrength
    return this.drawBehind {
        val radiusPx = cornerRadius.toPx()
        val start = Offset(
            x = size.width * (0.15f + tilt.first * 0.15f),
            y = size.height * (0.0f + tilt.second * 0.1f)
        )
        val end = Offset(
            x = size.width * (0.85f - tilt.first * 0.15f),
            y = size.height
        )

        if (effectiveGlow > 0.08f) {
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.14f * effectiveGlow),
                        Color.Transparent,
                        accentColor.copy(alpha = 0.08f * effectiveGlow)
                    ),
                    start = start,
                    end = end
                ),
                topLeft = Offset(-3.dp.toPx(), -3.dp.toPx()),
                size = Size(size.width + 6.dp.toPx(), size.height + 6.dp.toPx()),
                cornerRadius = CornerRadius(radiusPx + 3.dp.toPx(), radiusPx + 3.dp.toPx()),
                style = Stroke(width = 4.dp.toPx())
            )
        }

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (highlighted) 0.45f else 0.24f),
                    accentColor.copy(alpha = (if (highlighted) 0.58f else 0.30f) * (0.4f + effectiveGlow * 0.6f)),
                    Color.White.copy(alpha = 0.06f),
                    accentColor.copy(alpha = (if (highlighted) 0.36f else 0.16f) * (0.4f + effectiveGlow * 0.6f))
                ),
                start = start,
                end = end
            ),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = strokeWidth.toPx())
        )
    }
}

/**
 * Core Liquid Glass Panel / Card inspired by Apple Liquid Glass.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    accentColor: Color = LocalGlassTheme.current.accent,
    highlighted: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cfg = LocalGlassTheme.current
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null && cfg.animationsEnabled) 0.985f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glass_press"
    )
    val baseAlpha = (cfg.glassTransparency + if (highlighted) 0.05f else 0f).coerceIn(0.05f, 0.36f)
    val haptics = LocalHapticFeedback.current

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(color = accentColor.copy(alpha = 0.35f)),
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        )
    } else Modifier

    val tagMod = if (testTag != null) Modifier.testTag(testTag) else Modifier

    Box(
        modifier = modifier
            .then(tagMod)
            .scale(scale)
            .glowBorder(
                cornerRadius = cornerRadius,
                accentColor = accentColor,
                highlighted = highlighted || pressed
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = baseAlpha * 1.15f),
                        Color(0xFF0A1426).copy(alpha = (0.48f - cfg.glassTransparency * 0.6f).coerceIn(0.24f, 0.62f)),
                        accentColor.copy(alpha = baseAlpha * 0.32f)
                    ),
                    start = Offset.Zero,
                    end = Offset(900f, 900f)
                )
            )
            .then(clickMod)
    ) {
        // Subtle specular sheen reflection at top inner lip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent)
                    )
                )
        )
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * Animated Circular Liquid Progress Ring with dual-tone gradient, aura glow halo, and endpoint spark.
 */
@Composable
fun LiquidProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 116.dp,
    strokeWidth: Dp = 10.dp,
    accentColor: Color = LocalGlassTheme.current.accent,
    secondaryColor: Color = LocalGlassTheme.current.accentSecondary,
    trackColor: Color = Color.White.copy(alpha = 0.10f),
    centerContent: @Composable BoxScope.() -> Unit
) {
    val cfg = LocalGlassTheme.current
    val clamped = progress.coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = clamped,
        animationSpec = if (cfg.animationsEnabled) {
            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
        } else {
            tween(0)
        },
        label = "ring_sweep"
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx * 0.9f
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val sweepAngle = animatedSweep * 360f

            // Track
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (sweepAngle > 0.5f) {
                // Soft outer aura glow stroke
                if (cfg.glowIntensity > 0.05f) {
                    drawArc(
                        color = accentColor.copy(alpha = 0.24f * cfg.glowIntensity),
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx * 1.95f, cap = StrokeCap.Round)
                    )
                }

                // Main active gradient ring
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(secondaryColor, accentColor, Color.White.copy(alpha = 0.92f), secondaryColor)
                    ),
                    startAngle = -90f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Luminous endpoint spark dot
                val rad = ((-90f + sweepAngle) * PI / 180.0)
                val radius = arcSize.width / 2f
                val cx = this.size.width / 2f + (radius * cos(rad)).toFloat()
                val cy = this.size.height / 2f + (radius * sin(rad)).toFloat()
                drawCircle(
                    color = Color.White.copy(alpha = 0.95f),
                    radius = strokePx * 0.34f,
                    center = Offset(cx, cy)
                )
            }
        }
        centerContent()
    }
}

/**
 * Primary or secondary glowing pill button with minimum 48dp accessible touch height.
 */
@Composable
fun GlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    accentColor: Color = LocalGlassTheme.current.accent,
    enabled: Boolean = true,
    leadingEmoji: String? = null,
    testTag: String? = null
) {
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(999.dp)
    val bgBrush = if (primary) {
        Brush.horizontalGradient(
            colors = listOf(
                accentColor.copy(alpha = if (enabled) 0.92f else 0.35f),
                LocalGlassTheme.current.accentSecondary.copy(alpha = if (enabled) 0.88f else 0.30f)
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.06f))
        )
    }
    val tagMod = if (testTag != null) Modifier.testTag(testTag) else Modifier

    Row(
        modifier = modifier
            .then(tagMod)
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(bgBrush)
            .border(
                width = 1.dp,
                color = if (primary) Color.White.copy(alpha = 0.35f) else accentColor.copy(alpha = 0.38f),
                shape = shape
            )
            .clickable(enabled = enabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!leadingEmoji.isNullOrBlank()) {
            Text(text = leadingEmoji, fontSize = 15.sp)
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = if (primary) ObsidianBlack else SilverWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Interactive filter/selection glass chip with 48dp minimum touch target.
 */
@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = LocalGlassTheme.current.accent,
    emoji: String? = null,
    testTag: String? = null
) {
    val shape = RoundedCornerShape(999.dp)
    val tagMod = if (testTag != null) Modifier.testTag(testTag) else Modifier
    Box(
        modifier = modifier
            .then(tagMod)
            .heightIn(min = 48.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(shape)
                .background(
                    if (selected) accentColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f)
                )
                .border(
                    width = 1.dp,
                    color = if (selected) accentColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f),
                    shape = shape
                )
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!emoji.isNullOrBlank()) {
                Text(emoji, fontSize = 13.sp)
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                color = if (selected) SilverWhite else MistGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlassSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = SilverWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    suffix: String? = null
) {
    val accent = LocalGlassTheme.current.accent
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        suffix = suffix?.let { { Text(it, style = MaterialTheme.typography.labelMedium, color = SlateMuted) } },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = accent,
            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
            focusedLabelColor = accent,
            unfocusedLabelColor = SlateMuted,
            focusedTextColor = SilverWhite,
            unfocusedTextColor = SilverWhite,
            cursorColor = accent,
            focusedContainerColor = Color.White.copy(alpha = 0.06f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.04f)
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun GlassSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalGlassTheme.current.accent
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MistGray)
            Text(valueText, style = MaterialTheme.typography.labelLarge, color = accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = SilverWhite,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.12f)
            )
        )
    }
}

/**
 * Reusable celebration aura toast/overlay for streaks, self-care completion,
 * study energy burst, PR unlocks, and supportive habit milestones.
 */
@Composable
fun CelebrationAuraOverlay(
    message: String?,
    subtitle: String? = null,
    emoji: String = "✨",
    modifier: Modifier = Modifier
) {
    val cfg = LocalGlassTheme.current
    val ring = remember { Animatable(0f) }

    LaunchedEffect(message) {
        if (message != null && cfg.animationsEnabled) {
            ring.snapTo(0f)
            ring.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        }
    }

    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(220)) + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy), initialScale = 0.85f),
        exit = fadeOut(tween(280)),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (cfg.animationsEnabled) {
                Canvas(modifier = Modifier.size(180.dp)) {
                    val radius = size.minDimension * 0.48f * ring.value
                    drawCircle(
                        color = cfg.accent.copy(alpha = (1f - ring.value) * 0.45f),
                        radius = radius,
                        style = Stroke(width = 6.dp.toPx())
                    )
                    // Subtle particle rays
                    for (i in 0 until 8) {
                        val angle = (i * 45.0) * PI / 180.0
                        val r = size.minDimension * 0.52f * ring.value
                        val px = center.x + (cos(angle) * r).toFloat()
                        val py = center.y + (sin(angle) * r).toFloat()
                        drawCircle(
                            color = cfg.accent.copy(alpha = (1f - ring.value) * 0.8f),
                            radius = 3.5.dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(28.dp))
                    .background(ObsidianBlack.copy(alpha = 0.88f))
                    .glowBorder(cornerRadius = 28.dp, accentColor = cfg.accent, highlighted = true)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = cfg.accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "$emoji  ${message.orEmpty()}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = SilverWhite
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MistGray)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = StatusCompleted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
