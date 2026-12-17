package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val startX: Float,
    val speedX: Float,
    val speedY: Float,
    val size: Float,
    val color: Color,
    val phase: Float
)

@Composable
fun ConfettiOverlay(
    triggerKey: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (triggerKey <= 0) return

    val progress = remember(triggerKey) { Animatable(0f) }
    val particles = remember(triggerKey) {
        val colors = listOf(
            Color(0xFF00E5FF),
            Color(0xFFB14DFF),
            Color(0xFFFF3DA5),
            Color(0xFFFFC53D),
            Color(0xFF2EE59D)
        )
        List(52) { i ->
            val rnd = Random(triggerKey * 97 + i)
            ConfettiParticle(
                startX = rnd.nextFloat(),
                speedX = (rnd.nextFloat() - 0.5f) * 0.35f,
                speedY = 0.65f + rnd.nextFloat() * 0.6f,
                size = 6f + rnd.nextFloat() * 8f,
                color = colors[i % colors.size],
                phase = rnd.nextFloat() * 6.28f
            )
        }
    }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1900, easing = LinearEasing)
        )
        onFinished()
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = progress.value
        val alpha = (1f - t).coerceIn(0f, 1f)
        particles.forEach { p ->
            val x = (p.startX + p.speedX * t) * size.width + sin(t * 10f + p.phase) * 18f
            val y = -20f + p.speedY * t * size.height * 0.9f + cos(t * 8f + p.phase) * 8f
            drawCircle(
                color = p.color.copy(alpha = alpha),
                radius = p.size,
                center = Offset(x, y)
            )
        }
    }
}
