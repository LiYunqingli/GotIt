package com.gotit.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow

/**
 * 里程表式滚动数字。
 *
 * 不是「整串数字淡入淡出」，而是每一位单独做滚轮：
 * 位置 = (值 / 10^位) % 10，整数部分推动小数点向左进位，观感和真实计价器一致。
 * 每一帧只改变 digits 的位移，不重新排版字形，所以 10Hz 刷新 + 60fps 动画也不卡。
 */
@Composable
fun RollingAmount(
    value: Double,
    modifier: Modifier = Modifier,
    decimals: Int = 4,
    minIntegerDigits: Int = 1,
    style: TextStyle = BigNumberStyle,
    color: Color = Color.Unspecified,
    digitHeight: Dp = 52.dp,
) {
    val safe = if (value.isNaN() || value.isInfinite()) 0.0 else value.coerceAtLeast(0.0)

    // 平滑跟随目标值：每帧向目标逼近 28%，约 130ms 收敛到 95%。
    // 不用 Animatable：目标每 100ms 变一次，animateTo 会被反复取消，
    // 一旦取消就永久停在中间态（暂停时数字会卡成两个半截叠在一起）。
    // 自驱动的帧循环不会被取消，暂停时自然收敛到精确值。
    val target = rememberUpdatedState(safe)
    var shown by remember { mutableStateOf(0.0) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { _ ->
                val t = target.value
                val d = t - shown
                shown += if (kotlin.math.abs(d) < 1e-7) d else d * 0.28
            }
        }
    }
    val v = shown
    val fixed = style.copy(fontFamily = FontFamily.Monospace)

    val intDigits = max(minIntegerDigits, integerDigitsOf(v))

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        for (exp in intDigits - 1 downTo 0) {
            DigitWheel(
                position = wheelPosition(v, exp, fastest = decimals == 0 && exp == 0),
                style = fixed,
                color = color,
                height = digitHeight,
            )
        }
        if (decimals > 0) {
            Box(Modifier.height(digitHeight), contentAlignment = Alignment.Center) {
                Text(".", style = fixed, color = color)
            }
            for (i in 1..decimals) {
                DigitWheel(
                    position = wheelPosition(v, -i, fastest = i == decimals),
                    style = fixed,
                    color = color,
                    height = digitHeight,
                )
            }
        }
    }
}

/**
 * 机械里程表进位：最低位连续旋转，高位只在低位跨过 9→0 的最后 10% 里跟着挪一格。
 *
 * 例外：最低位（第 4 位小数）在 ¥22/时 下每秒要变 60 多次，比屏幕刷新还快，
 * 做滚动动画只会让两个数字长期叠在中间状态、看起来像乱码，所以这一位直接跳变。
 */
private fun wheelPosition(v: Double, exp: Int, fastest: Boolean): Float {
    val scale = 10.0.pow(exp.toDouble())
    val x = (v / scale) % 10.0
    val digit = floor(x)
    if (fastest) return digit.toFloat()
    val frac = x - digit

    val lowerX = (v / 10.0.pow((exp - 1).toDouble())) % 10.0
    val lowerDigit = floor(lowerX)
    val lowerFrac = lowerX - lowerDigit
    // 关键：只有低位本身是 9 时才可能进位。少这个判断的话，
    // 低位是任意数字、只要它的内部小数过了 0.9，高位就会跟着滚，整数位看起来永远卡半格。
    val roll = if (((lowerDigit.toInt() % 10) + 10) % 10 == 9) {
        ((lowerFrac - 0.9) / 0.1).coerceIn(0.0, 1.0)
    } else {
        0.0
    }
    return (digit + roll).toFloat()
}

private fun integerDigitsOf(v: Double): Int {
    val n = floor(v).toLong()
    return if (n <= 0L) 1 else n.toString().length
}

/**
 * 单个数字滚轮。
 *
 * 这里不用 Compose 的 Text：Text 的排版高度包含 ascent/descent 的额外留白，字形墨迹填不满格子，
 * 滚动到中间时上下两个数字之间会出现明显空档，看起来像两片碎掉的字符。
 *
 * 改用原生 Paint 绘制，并按 getTextBounds 量出数字墨迹的真实高度作为格子高度，
 * 让相邻数字严丝合缝地首尾相接，滚动过程就是一条连续的带子。
 */
@Composable
private fun DigitWheel(
    position: Float,
    style: TextStyle,
    color: Color,
    height: Dp,
) {
    val density = LocalDensity.current
    val resolvedColor = if (color == Color.Unspecified) LocalContentColor.current else color
    val fontSizePx = with(density) { style.fontSize.toPx() }
    val bold = (style.fontWeight?.weight ?: 400) >= 600

    val paint = remember(fontSizePx, bold, resolvedColor) {
        Paint().apply {
            isAntiAlias = true
            textSize = fontSizePx
            this.color = resolvedColor.toArgb()
            typeface = Typeface.create(Typeface.MONOSPACE, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
    }
    // 用整串数字取墨迹边界，保证 0-9 共用同一个高度基准（数字无下伸部，上下沿一致）
    val ink = remember(paint) {
        android.graphics.Rect().also { paint.getTextBounds("0123456789", 0, 10, it) }
    }
    val inkH = ink.height().toFloat()
    // 格子宽度取 0-9 里最宽的那个，避免窄数字（如 1）居中后与相邻位重叠
    val widest = remember(paint) { (0..9).maxOf { paint.measureText(it.toString()) } }
    val cellW = with(density) { widest.toDp() }
    val cellH = with(density) { inkH.toDp() }.coerceAtMost(height)

    val p = if (position < 0f) 0f else position
    val base = floor(p.toDouble()).toInt()
    val frac = p - base.toFloat()
    val d0 = ((base % 10) + 10) % 10
    val d1 = (d0 + 1) % 10

    Canvas(Modifier.width(cellW).height(cellH)) {
        val w = size.width
        val h = size.height
        // 墨迹顶部对齐格子顶部，底部的取整误差 < 1px，肉眼不可见
        val baseline = -ink.top.toFloat()

        // 原生 canvas 不受 Compose 语义裁剪约束，这里必须显式 clipRect
        clipRect(0f, 0f, w, h) {
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.save()
                nc.translate(0f, -frac * h)
                val t0 = d0.toString()
                nc.drawText(t0, (w - paint.measureText(t0)) / 2f, baseline, paint)
                nc.translate(0f, h)
                val t1 = d1.toString()
                nc.drawText(t1, (w - paint.measureText(t1)) / 2f, baseline, paint)
                nc.restore()
            }
        }
    }
}

val BigNumberStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 38.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-1.5).sp,
)

val MidNumberStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 20.sp,
    fontWeight = FontWeight.SemiBold,
)

/**
 * 「¥ 123.4567」整体：符号不滚动，数字滚动。
 */
@Composable
fun RollingMoney(
    value: Double,
    currency: String,
    modifier: Modifier = Modifier,
    style: TextStyle = BigNumberStyle,
    color: Color = Color.Unspecified,
    digitHeight: Dp = 50.dp,
    minIntegerDigits: Int = 1,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.height(digitHeight), contentAlignment = Alignment.Center) {
            Text(
                text = currency,
                style = style.copy(fontSize = style.fontSize * 0.55f),
                color = color,
                maxLines = 1,
            )
        }
        RollingAmount(
            value = value,
            decimals = 4,
            minIntegerDigits = minIntegerDigits,
            style = style,
            color = color,
            digitHeight = digitHeight,
        )
    }
}
