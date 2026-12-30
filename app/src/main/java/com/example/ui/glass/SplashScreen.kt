package com.example.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AuraBlue
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SilverWhite
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Cinematic opening splash featuring the user's Ultra Instinct artwork,
 * glowing electric blue rising particles, light reflection sweep, and
 * animated "R fitness" / "EVOLVE EVERY DAY" typography.
 */
@Composable
fun SplashScreen(
    animationsEnabled: Boolean,
    onFinished: () -> Unit
) {
    val logoAlpha = remember { Animatable(if (animationsEnabled) 0f else 1f) }
    val logoScale = remember { Animatable(if (animationsEnabled) 0.86f else 1f) }
    val titleAlpha = remember { Animatable(if (animationsEnabled) 0f else 1f) }
    val subAlpha = remember { Animatable(if (animationsEnabled) 0f else 1f) }

    val particles = remember {
        val rng = Random(42)
        List(28) {
            Triple(rng.nextFloat(), rng.nextFloat(), 0.25f + rng.nextFloat() * 0.75f)
        }
    }

    val infinite = rememberInfiniteTransition(label = "splash_fx")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "drift"
    )
    val sweep by infinite.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "sweep"
    )

    LaunchedEffect(Unit) {
        if (animationsEnabled) {
            logoAlpha.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
            logoScale.animateTo(1.0f, tween(700, easing = FastOutSlowInEasing))
            titleAlpha.animateTo(1f, tween(550))
            subAlpha.animateTo(1f, tween(500))
            delay(950)
        } else {
            delay(350)
        }
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .clickable { onFinished() },
        contentAlignment = Alignment.Center
    ) {
        // Subtle atmospheric portrait backdrop
        Image(
            painter = painterResource(id = R.drawable.splash_goku_art),
            contentDescription = stringResource(id = R.string.content_desc_app_logo),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.32f * logoAlpha.value)
        )

        // Deep obsidian vignette + electric blue core bloom
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBlack.copy(alpha = 0.78f),
                            ObsidianBlack.copy(alpha = 0.56f),
                            ObsidianBlack.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        // Rising blue aura particles + diagonal light reflection sweep
        if (animationsEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                particles.forEach { (px, py, speed) ->
                    val yNorm = ((py - drift * speed) % 1f + 1f) % 1f
                    val alpha = (1f - yNorm) * 0.65f
                    drawCircle(
                        color = if (speed > 0.65f) Color.White.copy(alpha = alpha) else AuraBlue.copy(alpha = alpha),
                        radius = (2f + speed * 4f).dp.toPx(),
                        center = Offset(px * size.width, yNorm * size.height)
                    )
                }

                // Light reflection sweep
                val sx = sweep * size.width
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, AuraBlue.copy(alpha = 0.22f), Color.Transparent),
                        start = Offset(sx - 120f, 0f),
                        end = Offset(sx + 120f, size.height)
                    ),
                    start = Offset(sx - 120f, 0f),
                    end = Offset(sx + 120f, size.height),
                    strokeWidth = 90.dp.toPx()
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
                    .size(148.dp)
                    .glowBorder(cornerRadius = 74.dp, accentColor = AuraBlue, strokeWidth = 2.dp, highlighted = true),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_goku_foreground),
                    contentDescription = stringResource(id = R.string.content_desc_app_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(142.dp)
                        .clip(CircleShape)
                )
            }

            Spacer(Modifier.height(28.dp))

            Text(
                text = "R fitness",
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 44.sp,
                color = SilverWhite,
                letterSpacing = (-1).sp,
                modifier = Modifier.alpha(titleAlpha.value)
            )

            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .alpha(subAlpha.value)
                    .fillMaxWidth(0.36f)
                    .height(2.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, AuraBlue, Color.Transparent)))
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = stringResource(id = R.string.splash_subtitle),
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                letterSpacing = 3.2.sp,
                color = AuraBlue,
                modifier = Modifier.alpha(subAlpha.value)
            )

            Spacer(Modifier.height(42.dp))

            Text(
                text = "Tap to enter",
                style = MaterialTheme.typography.labelSmall,
                color = SilverWhite.copy(alpha = 0.42f * subAlpha.value)
            )
        }
    }
}
