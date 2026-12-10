package com.gotit.app.ui.components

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
import com.gotit.app.ui.theme.AccentHi
import com.gotit.app.ui.theme.Green
import com.gotit.app.ui.theme.Night
import com.gotit.app.ui.theme.Accent
import com.gotit.app.ui.theme.Violet
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Particle(
    val angle: Float,
    val power: Float,
    val radius: Float,
    val color: Color,
    val spin: Float,
)

/**
 * 结束上班时的撒花。纯 Canvas 粒子，不引第三方库。
 */
@Composable
fun ConfettiBurst(
    trigger: Any?,
    modifier: Modifier = Modifier,
    count: Int = 64,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger == null) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 1700, easing = LinearEasing))
    }

    val palette = listOf(Accent, AccentHi, Violet, Green, Night)
    // 用颜色当 key：换皮肤后粒子要跟着换色，否则浅色底下会飞出一把深色碎片
    val particles = remember(Accent, AccentHi, Violet, Green, Night) {
        val rnd = Random(2024)
        List(count) {
            Particle(
                angle = (-90f + (rnd.nextFloat() * 150f - 75f)) * (Math.PI / 180f).toFloat(),
                power = 0.35f + rnd.nextFloat() * 0.85f,
                radius = 3f + rnd.nextFloat() * 5f,
                color = palette[rnd.nextInt(palette.size)],
                spin = rnd.nextFloat() * 2f - 1f,
            )
        }
    }

    Canvas(modifier.fillMaxSize()) {
        val t = progress.value
        if (t <= 0f || t >= 1f) return@Canvas
        val origin = Offset(size.width / 2f, size.height * 0.32f)
        val fade = (1f - t * t).coerceIn(0f, 1f)
        particles.forEach { p ->
            val travel = size.minDimension * p.power * t
            val x = origin.x + cos(p.angle) * travel
            val y = origin.y + sin(p.angle) * travel + size.minDimension * 0.55f * t * t
            drawCircle(
                color = p.color,
                radius = p.radius * (1f - t * 0.35f),
                center = Offset(x + p.spin * 26f * t, y),
                alpha = fade * 0.9f,
            )
        }
    }
}
