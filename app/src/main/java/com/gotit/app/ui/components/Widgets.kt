package com.gotit.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gotit.app.ui.theme.BgDeep
import com.gotit.app.ui.theme.BgMid
import com.gotit.app.ui.theme.BgTop
import com.gotit.app.ui.theme.Card
import com.gotit.app.ui.theme.CardSoft
import com.gotit.app.ui.theme.Accent
import com.gotit.app.ui.theme.AccentDeep
import com.gotit.app.ui.theme.AccentHi
import com.gotit.app.ui.theme.CtaGradient
import com.gotit.app.ui.theme.Fill
import com.gotit.app.ui.theme.Hairline
import com.gotit.app.ui.theme.HairlineStrong
import com.gotit.app.ui.theme.OnAccent
import com.gotit.app.ui.theme.Sheen
import com.gotit.app.ui.theme.Stroke
import com.gotit.app.ui.theme.TextHi
import com.gotit.app.ui.theme.TextLo
import com.gotit.app.ui.theme.TextMid
import com.gotit.app.ui.theme.palette

@Composable
fun AppBackground(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.verticalGradient(
                    0f to BgTop,
                    0.35f to BgMid,
                    1f to BgDeep,
                )
            )
            // 只留一处暖光晕，位置比上一版更靠上、更淡，
            // 目的是让顶部有「灯光从上方打下来」的层次，而不是铺一层彩色雾
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Accent.copy(alpha = palette.glowAlpha), Color.Transparent),
                    center = Offset(size.width * 0.82f, size.height * 0.01f),
                    radius = size.width * 1.15f,
                ),
                radius = size.width * 1.15f,
                center = Offset(size.width * 0.82f, size.height * 0.01f),
            )
        }
        content()
    }
}

/** 呼吸点：工作中状态指示 */
@Composable
fun PulseDot(color: Color, size: Dp = 8.dp) {
    val t = rememberInfiniteTransition(label = "pulse")
    val scale by t.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseScale",
    )
    val pulseAlpha by t.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )
    Box(Modifier.size(size * 2), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(size * 1.6f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = pulseAlpha * 0.30f
                }
                .clip(RoundedCornerShape(50))
                .background(color)
        )
        Box(
            Modifier
                .size(size)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    }
}

@Composable
fun PillTag(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    background: Color = color.copy(alpha = 0.14f),
    dot: Boolean = false,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot) {
            Box(Modifier.size(6.dp).clip(RoundedCornerShape(50)).background(color))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    // 两层质感：卡片内是可感知但极轻的上下渐变（上亮下暗 = 受光），
    // 描边用 hairline 而不是固定灰实线 —— 两种皮肤下都要「有边但不显脏」
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(CardSoft, Card)))
            .border(1.dp, Hairline, shape)
    ) {
        content()
    }
}

@Composable
fun StatBlock(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = TextHi,
    sub: String? = null,
    align: TextAlign = TextAlign.Start,
) {
    Column(modifier) {
        Text(
            text = label,
            color = TextLo,
            fontSize = 11.sp,
            letterSpacing = 0.6.sp,
            textAlign = align,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = align,
            modifier = Modifier.fillMaxWidth(),
        )
        if (sub != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = sub,
                color = TextLo,
                fontSize = 10.sp,
                textAlign = align,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** 主按钮：渐变实心 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 54.dp,
    colors: List<Color> = CtaGradient,
    textColor: Color = OnAccent,
    icon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "btnScale")
    val shape = RoundedCornerShape(height / 2)
    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(Brush.verticalGradient(colors))
            // 顶部加一道内高光，实心色块有了厚度，不像一张贴纸
            .border(1.dp, Sheen, shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = textColor, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text = text, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** 次按钮：描边 */
@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 54.dp,
    color: Color = TextMid,
    borderColor: Color = HairlineStrong,
    icon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "ghostScale")
    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(height / 2))
            .background(Fill)
            .border(1.dp, borderColor, RoundedCornerShape(height / 2))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text = text, color = color, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun Divider(color: Color = Hairline, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
        Text(text = text, color = TextLo, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun RowSpacer(w: Dp) = Spacer(Modifier.width(w))

@Composable
fun ColSpacer(h: Dp) = Spacer(Modifier.height(h))

@Composable
fun SimpleRow(
    modifier: Modifier = Modifier,
    arrangement: Arrangement.Horizontal = Arrangement.SpaceBetween,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = arrangement, content = content)
}
