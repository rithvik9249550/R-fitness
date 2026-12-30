package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.rememberTiltParallax
import com.example.ui.AppViewModel
import com.example.ui.glass.AppDestination
import com.example.ui.glass.CelebrationAuraOverlay
import com.example.ui.glass.LiquidBackgroundLayer
import com.example.ui.glass.LiquidGlassNavBar
import com.example.ui.glass.SplashScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CardioScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NutritionScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.WorkoutScreen
import com.example.ui.theme.GlassThemeConfig
import com.example.ui.theme.RFitnessTheme
import com.example.ui.theme.accentById
import com.example.ui.theme.gradientById

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            RFitnessRoot(viewModel = viewModel)
        }
    }
}

@Composable
private fun RFitnessRoot(viewModel: AppViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val destination by viewModel.selectedDestination.collectAsStateWithLifecycle()
    val celebration by viewModel.celebration.collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }

    val accentPreset = remember(settings.accentId) { accentById(settings.accentId) }
    val gradientPreset = remember(settings.gradientId) { gradientById(settings.gradientId) }
    val glassConfig = remember(settings, accentPreset, gradientPreset) {
        GlassThemeConfig(
            accent = accentPreset.primary,
            accentSecondary = accentPreset.secondary,
            gradient = gradientPreset,
            backgroundImageUri = settings.backgroundImageUri.takeIf { it.isNotBlank() },
            backgroundBlur = settings.backgroundBlur,
            backgroundDarkness = settings.backgroundDarkness,
            glassTransparency = settings.glassTransparency,
            glowIntensity = settings.glowIntensity,
            animationsEnabled = settings.animationsEnabled,
            gyroscopeEnabled = settings.gyroscopeEnabled
        )
    }

    val tilt = rememberTiltParallax(enabled = settings.gyroscopeEnabled && settings.animationsEnabled)

    // Handle system back from secondary destinations to return cleanly to Home
    BackHandler(enabled = !showSplash && destination != AppDestination.HOME) {
        viewModel.navigateTo(AppDestination.HOME)
    }

    RFitnessTheme(glassConfig = glassConfig, tiltOffset = tilt) {
        Box(modifier = Modifier.fillMaxSize()) {
            LiquidBackgroundLayer {
                Scaffold(
                    containerColor = ComposeColor.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    AnimatedContent(
                        targetState = destination,
                        transitionSpec = {
                            if (settings.animationsEnabled) {
                                fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                            } else {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            }
                        },
                        label = "screen_transition"
                    ) { dest ->
                        when (dest) {
                            AppDestination.HOME -> HomeScreen(viewModel, innerPadding)
                            AppDestination.WORKOUT -> WorkoutScreen(viewModel, innerPadding)
                            AppDestination.CALENDAR -> CalendarScreen(viewModel, innerPadding)
                            AppDestination.PROGRESS -> ProgressScreen(viewModel, innerPadding)
                            AppDestination.PROFILE -> ProfileScreen(viewModel, innerPadding)
                            AppDestination.NUTRITION -> NutritionScreen(viewModel, innerPadding)
                            AppDestination.CARDIO -> CardioScreen(viewModel, innerPadding)
                        }
                    }
                }

                // Floating Scrollable 7-Destination Glass Navigation Bar
                LiquidGlassNavBar(
                    selected = destination,
                    onSelect = { viewModel.navigateTo(it) },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                // Tasteful Celebration Aura Overlay
                CelebrationAuraOverlay(
                    message = celebration?.title,
                    subtitle = celebration?.subtitle,
                    emoji = celebration?.emoji ?: "✨",
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 64.dp)
                )
            }

            // Cinematic Opening Splash Screen
            AnimatedVisibility(
                visible = showSplash,
                enter = fadeIn(tween(0)),
                exit = fadeOut(tween(if (settings.animationsEnabled) 450 else 0))
            ) {
                SplashScreen(
                    animationsEnabled = settings.animationsEnabled,
                    onFinished = { showSplash = false }
                )
            }
        }
    }
}
