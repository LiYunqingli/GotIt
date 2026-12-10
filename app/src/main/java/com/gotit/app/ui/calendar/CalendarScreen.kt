package com.gotit.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gotit.app.domain.WorkMath
import com.gotit.app.domain.clockShort
import com.gotit.app.domain.money
import com.gotit.app.domain.moneyShort
import com.gotit.app.domain.timeOfDay
import com.gotit.app.ui.AppUiState
import com.gotit.app.ui.components.ColSpacer
import com.gotit.app.ui.components.EmptyHint
import com.gotit.app.ui.components.PillTag
import com.gotit.app.ui.components.RollingMoney
import com.gotit.app.ui.components.SectionCard
import com.gotit.app.ui.theme.Night
import com.gotit.app.ui.theme.Accent
import com.gotit.app.ui.theme.Stroke
import com.gotit.app.ui.theme.TextHi
import com.gotit.app.ui.theme.TextLo
import com.gotit.app.ui.theme.TextMid
import com.gotit.app.data.WorkSession
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@Composable
fun CalendarScreen(state: AppUiState, modifier: Modifier = Modifier) {
    val zone = remember { ZoneId.systemDefault() }
    // 进行中的班次也要出现在日历里，否则上班期间首页显示在赚钱、日历却是一片空白
    val live = remember(state.active, state.activePauses, state.now) {
        state.active?.let { s ->
            val snap = WorkMath.compute(s, state.now, state.activePauses)
            s.copy(
                totalEarned = snap.totalEarned,
                netWorkedMs = snap.netMs,
                nightWorkedMs = snap.nightMs,
                pausedMs = snap.pausedMs,
            )
        }
    }
    // 注意：state.sessions 里本来就带着那条还没结算的 running 记录（全为 0），
    // 必须剔掉再拼实时快照，否则同一条班次会被算两遍：行里显示 ¥0.00，合计里却多算一份。
    val allSessions = remember(state.sessions, live) {
        state.sessions.filter { it.isFinished } + listOfNotNull(live)
    }
    val byDay = remember(allSessions) {
        allSessions.groupBy { Instant.ofEpochMilli(it.startAt).atZone(zone).toLocalDate() }
    }

    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(LocalDate.now()) }

    val monthSessions = remember(byDay, month) {
        byDay.filterKeys { YearMonth.from(it) == month }.values.flatten()
    }
    val monthEarned = monthSessions.sumOf { it.totalEarned }
    val monthNet = monthSessions.sumOf { it.netWorkedMs }
    val monthDays = byDay.keys.count { YearMonth.from(it) == month }

    val today = LocalDate.now()
    val maxDayEarned = (1..month.lengthOfMonth())
        .map { byDay[month.atDay(it)]?.sumOf { s -> s.totalEarned } ?: 0.0 }
        .maxOrNull() ?: 0.0

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 28.dp),
    ) {
        Text("上班日历", color = TextHi, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        ColSpacer(16.dp)

        SectionCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MonthArrow(Icons.AutoMirrored.Filled.KeyboardArrowLeft) {
                        month = month.minusMonths(1)
                        selected = month.atDay(1)
                    }
                    Text(
                        text = "${month.year} 年 ${month.monthValue} 月",
                        color = TextHi,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    MonthArrow(Icons.AutoMirrored.Filled.KeyboardArrowRight) {
                        month = month.plusMonths(1)
                        selected = month.atDay(1)
                    }
                }

                ColSpacer(14.dp)

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("本月收入", color = TextLo, fontSize = 10.sp, letterSpacing = 1.2.sp)
                        Spacer(Modifier.height(4.dp))
                        RollingMoney(
                            value = monthEarned,
                            currency = state.settings.currency,
                            style = MonthStyle,
                            digitHeight = 30.dp,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "在岗 ${clockShort(monthNet)}",
                            color = TextMid,
                            fontSize = 11.sp,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "出勤 $monthDays 天",
                            color = TextMid,
                            fontSize = 11.sp,
                        )
                    }
                }

                ColSpacer(16.dp)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("一", "二", "三", "四", "五", "六", "日").forEach {
                        Text(
                            text = it,
                            color = TextLo,
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                ColSpacer(8.dp)

                val firstDay = month.atDay(1)
                val leading = firstDay.dayOfWeek.value - 1
                val cells = ArrayList<LocalDate?>()
                repeat(leading) { cells.add(null) }
                (1..month.lengthOfMonth()).forEach { cells.add(month.atDay(it)) }
                while (cells.size % 7 != 0) cells.add(null)

                cells.chunked(7).forEach { week ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        week.forEach { date ->
                            Box(Modifier.weight(1f)) {
                                if (date == null) {
                                    Box(Modifier.aspectRatio(1f))
                                } else {
                                    val earned = byDay[date]?.sumOf { it.totalEarned } ?: 0.0
                                    val intensity = if (maxDayEarned <= 0.0) 0f
                                    else (earned / maxDayEarned).toFloat().coerceIn(0f, 1f)
                                    DayCell(
                                        date = date,
                                        earned = earned,
                                        intensity = intensity,
                                        isSelected = date == selected,
                                        isToday = date == today,
                                        hasActive = date == today && state.active != null,
                                    ) {
                                        selected = date
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
        }

        ColSpacer(18.dp)

        val detail = byDay[selected].orEmpty().sortedBy { it.startAt }
        Text(
            text = if (selected == today) "今天 · ${selected.monthValue}/${selected.dayOfMonth}"
            else "${selected.monthValue} 月 ${selected.dayOfMonth} 日",
            color = TextHi,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 10.dp),
        )

        if (detail.isEmpty()) {
            SectionCard(Modifier.fillMaxWidth()) {
                EmptyHint("这天没有打卡记录")
            }
        } else {
            val earned = detail.sumOf { it.totalEarned }
            val net = detail.sumOf { it.netWorkedMs }
            SectionCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("当天合计", color = TextLo, fontSize = 11.sp)
                        Text(
                            "${state.settings.currency}${money(earned, 4)} · ${clockShort(net)}",
                            color = Accent,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    detail.forEach { s ->
                        Spacer(Modifier.height(10.dp))
                        SessionRow(s, state.settings.currency)
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionRow(session: WorkSession, currency: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.03f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${timeOfDay(session.startAt)} → ${session.endAt?.let { timeOfDay(it) } ?: "进行中"}",
                    color = TextHi,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                )
                if (session.nightWorkedMs > 60_000L) {
                    Spacer(Modifier.width(6.dp))
                    PillTag(
                        text = "夜班 ${clockShort(session.nightWorkedMs)}",
                        color = Night,
                        background = Night.copy(alpha = 0.12f),
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = "净在岗 ${clockShort(session.netWorkedMs)}" +
                    if (session.pausedMs > 60_000L) " · 暂停 ${clockShort(session.pausedMs)}" else "",
                color = TextLo,
                fontSize = 10.sp,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "$currency${money(session.totalEarned, 2)}",
                color = TextHi,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
            )
            if (session.allowanceEarned > 0.0) {
                Text(
                    text = "含津贴 ${money(session.allowanceEarned, 2)}",
                    color = Night,
                    fontSize = 9.sp,
                )
            }
        }
    }
}

@Composable
private fun MonthArrow(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.05f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = TextMid, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    earned: Double,
    intensity: Float,
    isSelected: Boolean,
    isToday: Boolean,
    hasActive: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (earned > 0.0) {
        Brush.linearGradient(
            listOf(
                Accent.copy(alpha = 0.05f + 0.20f * intensity),
                Accent.copy(alpha = 0.02f + 0.09f * intensity),
            )
        )
    } else {
        Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .then(
                when {
                    // 选中：实心描边；今天但未选中：淡描边 + 顶点。
                    // 上一版今天格子靠高 alpha 金底 + 右上角小点区分，金底把 8sp 的收入小字吃掉了
                    isSelected -> Modifier.border(1.2.dp, Accent, RoundedCornerShape(10.dp))
                    isToday -> Modifier.border(1.dp, Accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    else -> Modifier
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = date.dayOfMonth.toString(),
                color = when {
                    isSelected -> Accent
                    isToday -> TextHi
                    earned > 0.0 -> TextMid
                    else -> TextMid.copy(alpha = 0.78f)
                },
                fontSize = 11.sp,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
            )
            if (earned > 0.0) {
                Text(
                    text = moneyShort(earned),
                    color = Accent.copy(alpha = 0.72f),
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                )
            } else if (hasActive) {
                Box(
                    Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(Accent)
                )
            }
        }
        if (isToday) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(Accent)
            )
        }
    }
}

private val MonthStyle = androidx.compose.ui.text.TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 22.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-1).sp,
)
