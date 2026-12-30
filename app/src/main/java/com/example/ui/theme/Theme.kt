package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class GlassThemeConfig(
    val accent: Color = AuraBlue,
    val accentSecondary: Color = Color(0xFF818CF8),
    val gradient: GradientPreset = GradientPresets.first(),
    val backgroundImageUri: String? = null,
    val backgroundBlur: Float = 18f,          // 0..40 dp
    val backgroundDarkness: Float = 0.58f,    // 0.1..0.9
    val glassTransparency: Float = 0.11f,     // 0.04..0.28
    val glowIntensity: Float = 0.65f,         // 0.0..1.0
    val animationsEnabled: Boolean = true,
    val gyroscopeEnabled: Boolean = true
)

val LocalGlassTheme = staticCompositionLocalOf { GlassThemeConfig() }

val LocalTiltOffset = staticCompositionLocalOf { Pair(0f, 0f) }

val RFitnessShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun RFitnessTheme(
    glassConfig: GlassThemeConfig = GlassThemeConfig(),
    tiltOffset: Pair<Float, Float> = Pair(0f, 0f),
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = glassConfig.accent,
        onPrimary = ObsidianBlack,
        primaryContainer = glassConfig.accent.copy(alpha = 0.2f),
        onPrimaryContainer = SilverWhite,
        secondary = glassConfig.accentSecondary,
        onSecondary = ObsidianBlack,
        secondaryContainer = glassConfig.accentSecondary.copy(alpha = 0.18f),
        onSecondaryContainer = SilverWhite,
        tertiary = StatusCompleted,
        onTertiary = ObsidianBlack,
        background = glassConfig.gradient.topColor,
        onBackground = SilverWhite,
        surface = MidnightNavy.copy(alpha = 0.72f),
        onSurface = SilverWhite,
        surfaceVariant = Color.White.copy(alpha = 0.08f),
        onSurfaceVariant = MistGray,
        outline = glassConfig.accent.copy(alpha = 0.28f),
        outlineVariant = Color.White.copy(alpha = 0.12f),
        error = StatusMissed,
        onError = ObsidianBlack
    )

    CompositionLocalProvider(
        LocalGlassTheme provides glassConfig,
        LocalTiltOffset provides tiltOffset
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RFitnessTypography,
            shapes = RFitnessShapes,
            content = content
        )
    }
}
