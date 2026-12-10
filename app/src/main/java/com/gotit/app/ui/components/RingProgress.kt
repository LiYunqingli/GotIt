package com.gotit.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gotit.app.ui.theme.Accent
import com.gotit.app.ui.theme.AccentHi
import com.gotit.app.ui.theme.Track

/**
 * 圆环进度：带渐变、带外发光、圆角端点。
 * 画布整体旋转 -90°，让 0% 从正上方开始。
 */
@Composable
fun RingProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 14.dp,
    trackColor: Color = Track,
    colors: List<Color> = listOf(Accent, AccentHi),
    // 默认不开外发光：短进度时 1.9 倍粗的 round 端点会糊成一个凸起的胶囊，
    // 看着像渲染 bug。需要氛围感时由调用方显式打开，且强度已经调低。
    glow: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val p by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "ringProgress",
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = -90f }
        ) {
            val sw = strokeWidth.toPx()
            val inset = sw / 2f
            val arcSize = Size(size.width - sw, size.height - sw)
            val topLeft = Offset(inset, inset)
            val sweep = 360f * p

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = sw, cap = StrokeCap.Round),
            )

            if (sweep > 0.1f) {
                // 渐变按「当前进度」分配，而不是整圈分配：
                // 否则进度只有 5% 时永远只取到最前面那一小段颜色，看起来是个纯绿胶囊。
                val brush = Brush.sweepGradient(
                    colorStops = arrayOf(
                        0f to colors.first(),
                        p.coerceIn(0.001f, 1f) to colors.last(),
                    ),
                )
                if (glow) {
                    drawArc(
                        brush = brush,
                        startAngle = 0f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        alpha = 0.08f,
                        style = Stroke(width = sw * 1.45f, cap = StrokeCap.Round),
                    )
                }
                drawArc(
                    brush = brush,
                    startAngle = 0f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    alpha = 1f,
                    style = Stroke(width = sw, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

/** 静态圆环（首页小卡片用） */
@Composable
fun MiniRing(
    progress: Float,
    color: Color,
    size: Dp = 44.dp,
    stroke: Dp = 5.dp,
    modifier: Modifier = Modifier,
) {
    val p by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(600),
        label = "miniRing",
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = -90f }) {
            val sw = stroke.toPx()
            val inset = sw / 2f
            val arcSize = Size(this.size.width - sw, this.size.height - sw)
            drawArc(
                color = Track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = sw, cap = StrokeCap.Round),
            )
            drawArc(
                color = color,
                startAngle = 0f,
                sweepAngle = 360f * p,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = sw, cap = StrokeCap.Round),
            )
        }
    }
}
