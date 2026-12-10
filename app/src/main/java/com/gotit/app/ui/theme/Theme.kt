package com.gotit.app.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// ---------- 调色板 ----------
//
// 暖中性黑 + 琥珀金。
//
// 上一版是「深蓝黑 + 荧光薄荷绿 + 黄 + 紫」，四个高饱和色互抢，像外挂皮肤。
// 这一版的原则：
//   1. 底色彻底去掉蓝调。蓝底配荧光色是廉价感的主要来源，改中性暖黑后所有彩色都更贵。
//   2. 只留一个主强调色（金），因为它同时承载「钱」和「进度」两层语义。
//   3. 其余彩色全部降级为语义色，各自只表示一种状态，不做装饰：
//        Night  夜班（冷色，与金形成对比，一眼能区分「正常收入 / 津贴」）
//        Violet 暂停
//        Green  运行中
//   4. 文字用微暖白，而不是纯白或冷白 —— 冷白在暖底上会显脏。

val BgTop = Color(0xFF110E0B)
val BgMid = Color(0xFF0B0908)
val BgDeep = Color(0xFF080706)

val Card = Color(0xFF151311)
val CardSoft = Color(0xFF1E1B17)
val Track = Color(0xFF1E1A15)
val Stroke = Color(0xFF2F2A23)

/** 主强调：琥珀金。钱、进度、主按钮。 */
val Accent = Color(0xFFFBC35F)
val AccentDeep = Color(0xFFD99526)
/** 金色高光，用于渐变结尾 */
val AccentHi = Color(0xFFFFE2AE)

/** 夜班 / 津贴：雾蓝。冷色，跟金拉开距离。 */
val Night = Color(0xFF7FA6FF)
val Violet = Color(0xFFA78BFA)
val Green = Color(0xFF5FD9A0)
val Coral = Color(0xFFFF7B72)

val TextHi = Color(0xFFF5F3EF)
val TextMid = Color(0xFFA8A29A)
val TextLo = Color(0xFF8A837A)

val NumFont = FontFamily.Monospace

val BigNumber = TextStyle(
    fontFamily = NumFont,
    fontSize = 40.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-1).sp,
)

private val scheme = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF2A1C06),
    secondary = Night,
    onSecondary = Color(0xFF081329),
    tertiary = Violet,
    background = BgDeep,
    onBackground = TextHi,
    surface = Card,
    onSurface = TextHi,
    surfaceVariant = CardSoft,
    onSurfaceVariant = TextMid,
    outline = Stroke,
    error = Coral,
)

@Composable
fun GotItTheme(content: @Composable () -> Unit) {
    // 只做深色：这类界面常长时间盯着看，深色底更省眼
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(),
    ) {
        // 关键：Material3 的 LocalContentColor 默认是「黑色」，只有包在 Surface 里才会被
        // colorScheme.onSurface 覆盖。本 App 的根是自定义的 AppBackground(Box)，
        // 一旦某个 Text / 图标没显式写 color，就会继承到这个黑色，在深底上直接隐形
        // （滚动金额一度就是这样：金额画成黑的，看起来像没渲染出来）。
        // 在主题层统一注入一次，所有子组件都有正确的默认前景色。
        CompositionLocalProvider(LocalContentColor provides TextHi, content = content)
    }
}
