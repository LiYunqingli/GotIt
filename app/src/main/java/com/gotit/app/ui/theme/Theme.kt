package com.gotit.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// ---------- 调色板 ----------
val BgDeep = Color(0xFF06080D)
val BgMid = Color(0xFF0B111B)
val BgTop = Color(0xFF101827)
val Card = Color(0xFF141B27)
val CardSoft = Color(0xFF1B2331)
val Stroke = Color(0xFF232D3D)
val Mint = Color(0xFF2BE39B)
val MintDeep = Color(0xFF0FA772)
val Gold = Color(0xFFFFC24B)
val Violet = Color(0xFF8A6CFF)
val Coral = Color(0xFFFF6B6B)
val TextHi = Color(0xFFF1F5FA)
val TextMid = Color(0xFFA6B2C4)
val TextLo = Color(0xFF6C7A8D)

val NumFont = FontFamily.Monospace

val BigNumber = TextStyle(
    fontFamily = NumFont,
    fontSize = 40.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-1).sp,
)

private val scheme = darkColorScheme(
    primary = Mint,
    onPrimary = Color(0xFF032015),
    secondary = Gold,
    onSecondary = Color(0xFF221700),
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
    // 这个 App 只用深色：运动健康类界面深色底更适合长时间盯着看
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(),
        content = content,
    )
}
