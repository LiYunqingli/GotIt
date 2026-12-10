package com.gotit.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gotit.app.data.AppSettings
import com.gotit.app.domain.clockShort
import com.gotit.app.domain.money
import com.gotit.app.ui.AppUiState
import com.gotit.app.ui.components.ColSpacer
import com.gotit.app.ui.components.PillTag
import com.gotit.app.ui.components.SectionCard
import com.gotit.app.ui.theme.CardSoft
import com.gotit.app.ui.theme.Coral
import com.gotit.app.ui.theme.DarkPalette
import com.gotit.app.ui.theme.Fill
import com.gotit.app.ui.theme.Hairline
import com.gotit.app.ui.theme.LightPalette
import com.gotit.app.ui.theme.Night
import com.gotit.app.ui.theme.OnAccent
import com.gotit.app.ui.theme.Accent
import com.gotit.app.ui.theme.Stroke
import com.gotit.app.ui.theme.TextHi
import com.gotit.app.ui.theme.TextLo
import com.gotit.app.ui.theme.TextMid
import com.gotit.app.ui.theme.Violet
import java.util.Locale

@Composable
fun SettingsScreen(
    state: AppUiState,
    onEdit: ((AppSettings) -> AppSettings) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = state.settings
    var confirmClear by remember { mutableStateOf(false) }
    val finished = remember(state.sessions) { state.sessions.filter { it.isFinished } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 28.dp),
    ) {
        Text("设置", color = TextHi, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        ColSpacer(16.dp)

        // ---------- 收入 ----------
        SettingTitle("收入")
        SectionCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                NumberRow(
                    label = "正常时薪",
                    hint = "白天每小时的收入",
                    value = s.baseHourlyRate,
                    currency = s.currency,
                    step = 1.0,
                    onCommit = { v -> onEdit { it.copy(baseHourlyRate = v) } },
                )
                Spacer(Modifier.height(14.dp))
                NumberRow(
                    label = "夜班时薪",
                    hint = "含津贴后的价格",
                    value = s.nightHourlyRate,
                    currency = s.currency,
                    step = 1.0,
                    accent = Night,
                    onCommit = { v -> onEdit { it.copy(nightHourlyRate = v) } },
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Night.copy(alpha = 0.09f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "夜班每小时多赚",
                        color = TextLo,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${s.currency}${money(s.nightAllowance, 2)}",
                        color = Night,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(10.dp))
                NumberRow(
                    label = "每日目标",
                    hint = "首页进度环用，0 表示不设目标",
                    value = s.dailyGoal,
                    currency = s.currency,
                    step = 50.0,
                    decimals = 0,
                    accent = Accent,
                    onCommit = { v -> onEdit { it.copy(dailyGoal = v) } },
                )
            }
        }

        ColSpacer(18.dp)

        // ---------- 夜班时段 ----------
        SettingTitle("加班 / 夜班时段")
        SectionCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                TimeStepper(
                    label = "开始时间",
                    minute = s.nightStartMinute,
                    accent = Night,
                    onMinute = { m -> onEdit { it.copy(nightStartMinute = m) } },
                )
                Spacer(Modifier.height(12.dp))
                TimeStepper(
                    label = "结束时间",
                    minute = s.nightEndMinute,
                    accent = Night,
                    onMinute = { m -> onEdit { it.copy(nightEndMinute = m) } },
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (s.nightCoversMidnight) "跨零点：${s.nightWindowText}"
                    else "同一天内：${s.nightWindowText}",
                    color = TextLo,
                    fontSize = 10.sp,
                )
                Spacer(Modifier.height(12.dp))
                FlowPresets(
                    presets = listOf(
                        "22:00-06:00" to (22 * 60 to 6 * 60),
                        "21:00-06:00" to (21 * 60 to 6 * 60),
                        "00:00-08:00" to (0 to 8 * 60),
                        "23:00-07:00" to (23 * 60 to 7 * 60),
                    ),
                ) { start, end ->
                    onEdit { it.copy(nightStartMinute = start, nightEndMinute = end) }
                }
            }
        }

        ColSpacer(18.dp)

        // ---------- 外观 ----------
        SettingTitle("外观")
        SectionCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text("界面配色", color = TextHi, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "深色适合长时间盯屏，浅色在白天和户外更抗反光",
                    color = TextLo,
                    fontSize = 9.sp,
                )
                Spacer(Modifier.height(12.dp))
                ThemePicker(
                    current = s.themeMode,
                    onPick = { mode -> onEdit { it.copy(themeMode = mode) } },
                )
            }
        }

        ColSpacer(18.dp)

        // ---------- 体验 ----------
        SettingTitle("体验")
        SectionCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                SwitchRow(
                    title = "震动反馈",
                    subtitle = "开始、暂停、下班时轻震一下",
                    checked = s.vibrate,
                    onChange = { v -> onEdit { it.copy(vibrate = v) } },
                )
                Spacer(Modifier.height(6.dp))
                SwitchRow(
                    title = "上班时保持屏幕常亮",
                    subtitle = "方便随时看一眼赚了多少",
                    checked = s.keepScreenOn,
                    onChange = { v -> onEdit { it.copy(keepScreenOn = v) } },
                )
            }
        }

        ColSpacer(18.dp)

        // ---------- 数据 ----------
        SettingTitle("数据")
        SectionCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("打卡记录", color = TextLo, fontSize = 10.sp)
                        Spacer(Modifier.height(3.dp))
                        Text("${finished.size} 条", color = TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("累计在岗", color = TextLo, fontSize = 10.sp)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            clockShort(finished.sumOf { it.netWorkedMs }),
                            color = TextHi,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text("累计收入", color = TextLo, fontSize = 10.sp)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "${s.currency}${money(finished.sumOf { it.totalEarned }, 2)}",
                            color = Accent,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Coral.copy(alpha = 0.10f))
                        .border(1.dp, Coral.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .clickable { confirmClear = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("清空所有记录", color = Coral, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "数据只存在本机 SQLite，卸载 App 即彻底删除。",
                    color = TextLo,
                    fontSize = 9.sp,
                )
            }
        }

        ColSpacer(18.dp)

        // ---------- 关于 ----------
        SettingTitle("关于")
        SectionCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("赚了么 GotIt", color = TextHi, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    PillTag("v1.0.0", Accent)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "实时计算你的在岗时长与收入，夜班津贴自动叠加。" +
                        "金额每 100ms 刷新一次，精确到小数点后四位。" +
                        "进程被杀掉也不会丢数据——所有数值都由开始时间和暂停区间推算，重进即恢复。",
                    color = TextLo,
                    fontSize = 10.sp,
                    lineHeight = 16.sp,
                )
            }
        }

        ColSpacer(10.dp)
        Text(
            text = "每分钟都在赚钱，别浪费看手机的时间。",
            color = TextLo.copy(alpha = 0.7f),
            fontSize = 9.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("清空所有记录？") },
            text = { Text("这会删除全部打卡历史和统计，无法恢复。设置项会保留。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClearAll()
                }) { Text("确定清空", color = Coral) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("取消", color = TextMid) }
            },
            containerColor = CardSoft,
            titleContentColor = TextHi,
            textContentColor = TextMid,
        )
    }
}

@Composable
private fun SettingTitle(text: String) {
    Text(
        text = text,
        color = TextLo,
        fontSize = 11.sp,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}

@Composable
private fun NumberRow(
    label: String,
    hint: String,
    value: Double,
    currency: String,
    step: Double,
    onCommit: (Double) -> Unit,
    decimals: Int = 2,
    accent: Color = Accent,
) {
    Column {
        Text(label, color = TextHi, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(2.dp))
        Text(hint, color = TextLo, fontSize = 9.sp)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepChip("−", accent) {
                onCommit((value - step).coerceAtLeast(0.0))
            }
            Spacer(Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardSoft)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(currency, color = accent, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.width(6.dp))
                NumberText(
                    value = value,
                    decimals = decimals,
                    onCommit = onCommit,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.width(8.dp))
            StepChip("+", accent) {
                onCommit(value + step)
            }
        }
    }
}

@Composable
private fun NumberText(
    value: Double,
    decimals: Int,
    onCommit: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    fun fmt(v: Double) = if (decimals <= 0) {
        String.format(Locale.US, "%.0f", v)
    } else {
        String.format(Locale.US, "%.${decimals}f", v)
    }

    var text by remember { mutableStateOf(fmt(value)) }
    LaunchedEffect(value) {
        if ((text.toDoubleOrNull() ?: Double.NaN) != value) text = fmt(value)
    }

    BasicTextField(
        value = text,
        onValueChange = { raw ->
            if (raw.length <= 8 && raw.matches(Regex("^\\d{0,6}(\\.\\d{0,4})?$"))) {
                text = raw
                raw.toDoubleOrNull()?.let(onCommit)
            }
        },
        modifier = modifier,
        textStyle = TextStyle(
            color = TextHi,
            fontSize = 16.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
        ),
        singleLine = true,
        cursorBrush = SolidColor(Accent),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}

@Composable
private fun StepChip(label: String, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.12f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TimeStepper(
    label: String,
    minute: Int,
    accent: Color,
    onMinute: (Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = TextMid, fontSize = 12.sp, modifier = Modifier.weight(1f))
        StepChip("−", accent) { onMinute((minute - 30 + 1440) % 1440) }
        Box(
            modifier = Modifier
                .width(86.dp)
                .height(40.dp)
                .padding(horizontal = 6.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CardSoft),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = String.format(Locale.US, "%02d:%02d", minute / 60, minute % 60),
                color = accent,
                fontSize = 16.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
            )
        }
        StepChip("+", accent) { onMinute((minute + 30) % 1440) }
    }
}

@Composable
private fun FlowPresets(
    presets: List<Pair<String, Pair<Int, Int>>>,
    onPick: (Int, Int) -> Unit,
) {
    Column {
        Text("快速选择", color = TextLo, fontSize = 9.sp)
        Spacer(Modifier.height(8.dp))
        presets.chunked(2).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { (label, range) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Fill)
                            .clickable { onPick(range.first, range.second) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, color = TextMid, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                }
                if (rowItems.size < 2) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ThemePicker(current: String, onPick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppSettings.THEME_MODES.forEach { mode ->
            val selected = mode == current
            val shape = RoundedCornerShape(12.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(if (selected) Accent.copy(alpha = 0.12f) else Fill)
                    .border(
                        1.dp,
                        if (selected) Accent.copy(alpha = 0.45f) else Hairline,
                        shape,
                    )
                    .clickable { onPick(mode) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ThemeSwatch(mode)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = AppSettings.themeLabel(mode),
                    color = if (selected) Accent else TextMid,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

/**
 * 小样：把该配色的「底色 + 强调色」直接画出来，比文字更直观。
 * 「跟随系统」显示成左右对半，一眼就知道是两种都可能。
 */
@Composable
private fun ThemeSwatch(mode: String) {
    val shape = RoundedCornerShape(6.dp)
    val samples = when (mode) {
        AppSettings.THEME_LIGHT -> listOf(LightPalette)
        AppSettings.THEME_SYSTEM -> listOf(DarkPalette, LightPalette)
        else -> listOf(DarkPalette)
    }
    Row(
        Modifier
            .size(width = 32.dp, height = 22.dp)
            .clip(shape)
            .border(1.dp, Hairline, shape)
    ) {
        samples.forEach { p ->
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(p.bgTop),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(4.dp).clip(CircleShape).background(p.accent))
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextHi, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = TextLo, fontSize = 9.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnAccent,
                checkedTrackColor = Accent,
                uncheckedThumbColor = TextLo,
                uncheckedTrackColor = Stroke,
                uncheckedBorderColor = Stroke,
            ),
        )
    }
}
