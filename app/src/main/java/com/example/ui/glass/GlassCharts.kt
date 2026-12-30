package com.example.ui.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassTheme
import com.example.ui.theme.SlateMuted

data class ChartPoint(val label: String, val value: Float)

@Composable
fun GlassBarChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier,
    height: Dp = 148.dp,
    accentColor: Color = LocalGlassTheme.current.accent,
    unitSuffix: String = "",
    emptyHint: String = "Log data to see your trend."
) {
    val cfg = LocalGlassTheme.current
    if (points.isEmpty() || points.all { it.value <= 0f }) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height),
            contentAlignment = Alignment.Center
        ) {
            Text(emptyHint, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
        }
        return
    }

    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(points) { revealed = true }
    val progress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = if (cfg.animationsEnabled) spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow) else tween(0),
        label = "bar_reveal"
    )

    val maxVal = (points.maxOfOrNull { it.value } ?: 1f).coerceAtLeast(1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height - 24.dp)
        ) {
            val count = points.size
            val slotW = size.width / count
            val barW = (slotW * 0.56f).coerceIn(6.dp.toPx(), 28.dp.toPx())
            val maxH = size.height - 8.dp.toPx()

            // Subtle reference gridlines
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                val y = size.height - maxH * frac
                drawLine(
                    color = Color.White.copy(alpha = 0.06f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            points.forEachIndexed { index, pt ->
                val x = index * slotW + (slotW - barW) / 2f
                val frac = (pt.value / maxVal).coerceIn(0f, 1f) * progress
                val barH = (maxH * frac).coerceAtLeast(if (pt.value > 0f) 4.dp.toPx() else 0f)
                val y = size.height - barH

                // Background track
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.05f),
                    topLeft = Offset(x, size.height - maxH),
                    size = Size(barW, maxH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )

                if (barH > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.9f), accentColor, accentColor.copy(alpha = 0.45f)),
                            startY = y,
                            endY = size.height
                        ),
                        topLeft = Offset(x, y),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
        if (unitSuffix.isNotBlank()) {
            Text(
                text = "Peak: ${maxVal.toInt()} $unitSuffix",
                style = MaterialTheme.typography.labelSmall,
                color = accentColor.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(top = 4.dp)
            )
        }
    }
}

@Composable
fun GlassLineChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier,
    height: Dp = 156.dp,
    accentColor: Color = LocalGlassTheme.current.accent,
    unitSuffix: String = "kg",
    emptyHint: String = "Complete sets to plot progression."
) {
    val cfg = LocalGlassTheme.current
    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height),
            contentAlignment = Alignment.Center
        ) {
            Text(emptyHint, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
        }
        return
    }

    val minVal = points.minOf { it.value }
    val maxVal = points.maxOf { it.value }
    val span = (maxVal - minVal).coerceAtLeast(1f)
    val glow = cfg.glowIntensity

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height - 26.dp)
        ) {
            val padY = 12.dp.toPx()
            val padX = 8.dp.toPx()
            val drawW = size.width - padX * 2
            val drawH = size.height - padY * 2

            // Grid
            listOf(0f, 0.5f, 1f).forEach { f ->
                val y = padY + drawH * f
                drawLine(
                    color = Color.White.copy(alpha = 0.06f),
                    start = Offset(padX, y),
                    end = Offset(size.width - padX, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val coords = points.mapIndexed { i, pt ->
                val x = if (points.size == 1) size.width / 2f else padX + drawW * (i.toFloat() / (points.size - 1))
                val y = padY + drawH * (1f - ((pt.value - minVal) / span).coerceIn(0f, 1f))
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val curr = coords[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, size.height)
                    lineTo(coords.first().x, size.height)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(accentColor.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
                if (glow > 0.05f) {
                    drawPath(
                        path = linePath,
                        color = accentColor.copy(alpha = 0.24f * glow),
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                drawPath(
                    path = linePath,
                    brush = Brush.horizontalGradient(colors = listOf(accentColor, Color.White)),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            coords.forEach { pt ->
                drawCircle(color = accentColor.copy(alpha = 0.4f), radius = 6.dp.toPx(), center = pt)
                drawCircle(color = Color.White, radius = 3.dp.toPx(), center = pt)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(points.first().label, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            Text(
                text = "Latest: ${String.format("%.1f", points.last().value)} $unitSuffix",
                style = MaterialTheme.typography.labelSmall,
                color = accentColor
            )
            if (points.size > 1) {
                Text(points.last().label, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            }
        }
    }
}
