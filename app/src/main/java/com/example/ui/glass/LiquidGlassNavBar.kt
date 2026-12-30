package com.example.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalGlassTheme
import com.example.ui.theme.ObsidianBlack

enum class AppDestination(val emoji: String, val label: String, val testTag: String) {
    HOME("🏠", "Home", "nav_home"),
    WORKOUT("🏋️", "Workout", "nav_workout"),
    CALENDAR("📅", "Calendar", "nav_calendar"),
    PROGRESS("📊", "Progress", "nav_progress"),
    PROFILE("👤", "Profile", "nav_profile"),
    NUTRITION("🥗", "Nutrition", "nav_nutrition"),
    CARDIO("🏃", "Cardio", "nav_cardio")
}

/**
 * Scrollable 7-item floating Liquid Glass navigation bar with emoji-only labels,
 * spring active glow pill, safe WindowInsets.navigationBars padding, and 48dp+ touch targets.
 */
@Composable
fun LiquidGlassNavBar(
    selected: AppDestination,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val cfg = LocalGlassTheme.current
    val scrollState = rememberScrollState()
    val pillShape = RoundedCornerShape(34.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .glowBorder(cornerRadius = 34.dp, accentColor = cfg.accent, highlighted = true)
                .clip(pillShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (cfg.glassTransparency + 0.06f).coerceIn(0.10f, 0.28f)),
                            ObsidianBlack.copy(alpha = 0.78f)
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(scrollState)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppDestination.entries.forEach { dest ->
                    LiquidNavBarItem(
                        destination = dest,
                        selected = dest == selected,
                        onClick = { onSelect(dest) }
                    )
                }
            }
        }
    }
}

@Composable
fun LiquidNavBarItem(
    destination: AppDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cfg = LocalGlassTheme.current
    val haptics = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (selected && cfg.animationsEnabled) 1.16f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "nav_scale"
    )
    val pillColor by animateColorAsState(
        targetValue = if (selected) cfg.accent.copy(alpha = 0.26f) else Color.Transparent,
        label = "nav_pill"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) cfg.accent.copy(alpha = 0.85f) else Color.Transparent,
        label = "nav_border"
    )
    val indicatorW by animateDpAsState(
        targetValue = if (selected) 16.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "nav_dot"
    )

    Box(
        modifier = modifier
            .size(52.dp) // Meets >= 48dp accessible touch target
            .testTag(destination.testTag)
            .semantics { contentDescription = destination.label }
            .clip(CircleShape)
            .background(pillColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = cfg.accent.copy(alpha = 0.45f)),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = destination.emoji,
            fontSize = 22.sp,
            modifier = Modifier.scale(scale)
        )
        if (indicatorW > 0.dp) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
                    .width(indicatorW)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(listOf(cfg.accent, Color.White))
                    )
            )
        }
    }
}
