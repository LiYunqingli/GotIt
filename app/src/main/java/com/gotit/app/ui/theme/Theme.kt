package com.gotit.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

// ---------- 调色板 ----------
//
// 两套皮肤共用同一组语义槽位，只是取值不同：
//
//   Dark   暖中性黑 + 琥珀金。长时间盯着看更省眼，也是这个 App 的原生皮肤。
//   Light  暖纸白 + 深琥珀。白天/户外看不清楚屏幕时用，白底比黑底更抗反光。
//
// 浅色不是「把深色反相」：反相会让金变土、蓝变紫。这里逐个重新取值：
//   - 底色带一点暖黄（不是纯白），跟金色同族，界面不至于冷得像系统设置页。
//   - 金在浅色下必须压深，否则 11sp 的小字在白色上直接糊掉。
//   - 蓝色/紫色/绿色/红色同理，全部降明度，保证小字也能读。
//
// 所有颜色都通过下面的顶层 val 暴露。这些 val 的 getter 读的是一个 snapshot state，
// 所以切换皮肤时，凡是读过颜色的 Composable 都会自动重组 —— 这样 300 多处调用点
// 一行都不用改，也不需要引入 CompositionLocal 层层穿透。

data class Palette(
    val dark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgDeep: Color,
    val card: Color,
    val cardSoft: Color,
    val track: Color,
    val stroke: Color,
    val accent: Color,
    val accentDeep: Color,
    val accentHi: Color,
    /**
     * 主按钮的三段渐变。必须单独给：深色皮肤下按钮要靠「亮→暗」出厚度，
     * 浅色皮肤下反过来要整体提亮 —— 直接用 Accent 的深金会变成一坨土棕色块，
     * 深棕文字压在上面几乎看不见。
     */
    val ctaTop: Color,
    val ctaMid: Color,
    val ctaBottom: Color,
    val night: Color,
    val violet: Color,
    val green: Color,
    val coral: Color,
    val textHi: Color,
    val textMid: Color,
    val textLo: Color,
    /** 卡片描边 / 分割线：深色下是白 6%，浅色下必须换成黑，否则白描边在白底上消失 */
    val hairline: Color,
    /** 更明显一档的描边（次按钮边框等） */
    val hairlineStrong: Color,
    /** 极淡的层叠填充（列表行、次要按钮底） */
    val fill: Color,
    /** 主色块上的文字：两套都用深棕，压在金色渐变上对比度够 */
    val onAccent: Color,
    /** 主按钮顶部内高光 */
    val sheen: Color,
    /** 顶部环境光晕强度 */
    val glowAlpha: Float,
)

val DarkPalette = Palette(
    dark = true,
    bgTop = Color(0xFF110E0B),
    bgMid = Color(0xFF0B0908),
    bgDeep = Color(0xFF080706),
    card = Color(0xFF151311),
    cardSoft = Color(0xFF1E1B17),
    track = Color(0xFF1E1A15),
    stroke = Color(0xFF2F2A23),
    accent = Color(0xFFFBC35F),
    accentDeep = Color(0xFFD99526),
    accentHi = Color(0xFFFFE2AE),
    ctaTop = Color(0xFFFFE2AE),
    ctaMid = Color(0xFFFBC35F),
    ctaBottom = Color(0xFFD99526),
    night = Color(0xFF7FA6FF),
    violet = Color(0xFFA78BFA),
    green = Color(0xFF5FD9A0),
    coral = Color(0xFFFF7B72),
    textHi = Color(0xFFF5F3EF),
    textMid = Color(0xFFA8A29A),
    textLo = Color(0xFF8A837A),
    hairline = Color(0x0FFFFFFF),
    hairlineStrong = Color(0x1FFFFFFF),
    fill = Color(0x09FFFFFF),
    onAccent = Color(0xFF2A1C06),
    sheen = Color(0x38FFFFFF),
    glowAlpha = 0.05f,
)

val LightPalette = Palette(
    dark = false,
    // 暖纸白：顶部最亮、向下略沉，保留和深色版一样的「光从上面打下来」的层次
    bgTop = Color(0xFFFCF9F4),
    bgMid = Color(0xFFF6F1E8),
    bgDeep = Color(0xFFEFE9DE),
    card = Color(0xFFFFFFFF),
    cardSoft = Color(0xFFF7F2E9),
    track = Color(0xFFE9E1D3),
    stroke = Color(0xFFE0D7C8),
    // 深琥珀：白底上 ¥ 数字要够重，才压得住
    accent = Color(0xFFB87717),
    accentDeep = Color(0xFF8A5205),
    accentHi = Color(0xFFE4AC4E),
    ctaTop = Color(0xFFF7CB77),
    ctaMid = Color(0xFFE9A738),
    ctaBottom = Color(0xFFD28D18),
    night = Color(0xFF3F63C8),
    violet = Color(0xFF6B49C4),
    green = Color(0xFF1C8B5C),
    coral = Color(0xFFC93A32),
    textHi = Color(0xFF1A1512),
    textMid = Color(0xFF5D554A),
    textLo = Color(0xFF7B7266),
    hairline = Color(0x14000000),
    hairlineStrong = Color(0x24000000),
    fill = Color(0x0D000000),
    onAccent = Color(0xFF2A1C06),
    sheen = Color(0x66FFFFFF),
    glowAlpha = 0.14f,
)

private var activePalette by mutableStateOf(DarkPalette)

/** 当前皮肤。给需要在非 Composable 上下文取色的地方用。 */
val palette: Palette get() = activePalette

val BgTop: Color get() = activePalette.bgTop
val BgMid: Color get() = activePalette.bgMid
val BgDeep: Color get() = activePalette.bgDeep

val Card: Color get() = activePalette.card
val CardSoft: Color get() = activePalette.cardSoft
val Track: Color get() = activePalette.track
val Stroke: Color get() = activePalette.stroke

/** 主强调：钱、进度、主按钮。 */
val Accent: Color get() = activePalette.accent
val AccentDeep: Color get() = activePalette.accentDeep
val AccentHi: Color get() = activePalette.accentHi

/** 夜班 / 津贴：冷色，跟金拉开距离。 */
val Night: Color get() = activePalette.night
val Violet: Color get() = activePalette.violet
val Green: Color get() = activePalette.green
val Coral: Color get() = activePalette.coral

val TextHi: Color get() = activePalette.textHi
val TextMid: Color get() = activePalette.textMid
val TextLo: Color get() = activePalette.textLo

val Hairline: Color get() = activePalette.hairline
val HairlineStrong: Color get() = activePalette.hairlineStrong
val Fill: Color get() = activePalette.fill
val OnAccent: Color get() = activePalette.onAccent
val Sheen: Color get() = activePalette.sheen

/** 主按钮渐变（自上而下）。两套皮肤取值不同，不能拿 Accent 现拼。 */
val CtaGradient: List<Color>
    get() = activePalette.let { listOf(it.ctaTop, it.ctaMid, it.ctaBottom) }

val NumFont = FontFamily.Monospace

val BigNumber = TextStyle(
    fontFamily = NumFont,
    fontSize = 40.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-1).sp,
)

private fun schemeFor(p: Palette) = if (p.dark) {
    darkColorScheme(
        primary = p.accent,
        onPrimary = p.onAccent,
        secondary = p.night,
        onSecondary = Color(0xFF081329),
        tertiary = p.violet,
        background = p.bgDeep,
        onBackground = p.textHi,
        surface = p.card,
        onSurface = p.textHi,
        surfaceVariant = p.cardSoft,
        onSurfaceVariant = p.textMid,
        outline = p.stroke,
        error = p.coral,
    )
} else {
    lightColorScheme(
        primary = p.accent,
        onPrimary = p.onAccent,
        secondary = p.night,
        onSecondary = Color.White,
        tertiary = p.violet,
        background = p.bgDeep,
        onBackground = p.textHi,
        surface = p.card,
        onSurface = p.textHi,
        surfaceVariant = p.cardSoft,
        onSurfaceVariant = p.textMid,
        outline = p.stroke,
        error = p.coral,
    )
}

@Composable
fun GotItTheme(dark: Boolean = true, content: @Composable () -> Unit) {
    val p = if (dark) DarkPalette else LightPalette

    // 在内容之前同步写入，保证本帧内所有子组件读到的就是新皮肤。
    // （放在 SideEffect 里会晚一帧，切换瞬间能看见旧色闪一下。）
    activePalette = p

    // 状态栏 / 导航栏图标要跟着皮肤走：白底必须换成深色图标，否则时间、电量直接隐形。
    // enableEdgeToEdge() 默认按系统深色模式给图标，不认 App 自己的皮肤。
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    MaterialTheme(
        colorScheme = schemeFor(p),
        typography = Typography(),
    ) {
        // Material3 的 LocalContentColor 默认是「黑色」，只有包在 Surface 里才会被
        // colorScheme.onSurface 覆盖。本 App 的根是自定义的 AppBackground(Box)，
        // 一旦某个 Text / 图标没显式写 color，就会继承到这个黑色，在深底上直接隐形。
        // 在主题层统一注入一次，所有子组件都有正确的默认前景色。
        CompositionLocalProvider(LocalContentColor provides p.textHi, content = content)
    }
}

private fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}
