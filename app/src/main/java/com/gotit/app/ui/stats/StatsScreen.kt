package com.gotit.app.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gotit.app.domain.HOUR_MS
import com.gotit.app.domain.WorkMath
import com.gotit.app.domain.clockShort
import com.gotit.app.domain.money
import com.gotit.app.domain.weekdayLabel
import com.gotit.app.data.WorkSession
import com.gotit.app.ui.AppUiState
import com.gotit.app.ui.components.ColSpacer
import com.gotit.app.ui.components.PillTag
import com.gotit.app.ui.components.RollingMoney
import com.gotit.app.ui.components.SectionCard
import com.gotit.app.ui.components.StatBlock
import com.gotit.app.ui.theme.Green
import com.gotit.app.ui.theme.Coral
import com.gotit.app.ui.theme.Night
import com.gotit.app.ui.theme.Accent
import com.gotit.app.ui.theme.Stroke
import com.gotit.app.ui.theme.TextHi
import com.gotit.app.ui.theme.TextLo
import com.gotit.app.ui.theme.TextMid
import com.gotit.app.ui.theme.Violet
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@Composable
fun StatsScreen(state: AppUiState, modifier: Modifier = Modifier) {
    val zone = remember { ZoneId.systemDefault() }
    // 进行中的这一班也要算进统计，否则上班期间统计页永远显示 0
    val live = remember(state.active, state.activePauses, state.now) {
        state.active?.let { s ->
            val snap = WorkMath.compute(s, state.now, state.activePauses)
            s.copy(
                totalEarned = snap.totalEarned,
                netWorkedMs = snap.netMs,
                nightWorkedMs = snap.nightMs,
                pausedMs = snap.pausedMs,
                allowanceEarned = snap.allowanceEarned,
            )
        }
    }
    // state.sessions 里已经含那条未结算的 running 记录，剔掉后再拼实时快照，避免重复计算
    val finished = remember(state.sessions, live) {
        state.sessions.filter { it.isFinished } + listOfNotNull(live)
    }

    val thisMonth = YearMonth.now()
    val lastMonth = thisMonth.minusMonths(1)

    val monthSessions = remember(finished) {
        finished.filter { YearMonth.from(dayOf(it.startAt, zone)) == thisMonth }
    }
    val lastMonthSessions = remember(finished) {
        finished.filter { YearMonth.from(dayOf(it.startAt, zone)) == lastMonth }
    }

    val monthEarned = monthSessions.sumOf { it.totalEarned }
    val monthNet = monthSessions.sumOf { it.netWorkedMs }
    val monthAllowance = monthSessions.sumOf { it.allowanceEarned }
    val lastEarned = lastMonthSessions.sumOf { it.totalEarned }

    val avgRate = if (monthNet > 0) monthEarned / (monthNet / HOUR_MS) else 0.0
    val totalEarned = finished.sumOf { it.totalEarned }
    val totalNet = finished.sumOf { it.netWorkedMs }
    val totalAllowance = finished.sumOf { it.allowanceEarned }
    val totalDays = finished.map { dayOf(it.startAt, zone) }.distinct().size
    val avgDaily = if (totalDays > 0) totalEarned / totalDays else 0.0
    val totalNight = finished.sumOf { it.nightWorkedMs }

    val delta = if (lastEarned > 0.0) ((monthEarned - lastEarned) / lastEarned * 100).toInt() else 0
    val deltaUp = monthEarned >= lastEarned

    // 本月每日柱状
    val dailyEarned = remember(monthSessions) {
        val map = HashMap<Int, Double>()
        monthSessions.forEach { s ->
            val d = dayOf(s.startAt, zone).dayOfMonth
            map[d] = (map[d] ?: 0.0) + s.totalEarned
        }
        (1..thisMonth.lengthOfMonth()).map { it to (map[it] ?: 0.0) }
    }
    val maxDaily = dailyEarned.maxOfOrNull { it.second } ?: 0.0

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 28.dp),
    ) {
        Text("统计", color = TextHi, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        ColSpacer(16.dp)

        SectionCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${thisMonth.monthValue} 月收入", color = TextLo, fontSize = 11.sp, letterSpacing = 1.4.sp)
                    if (lastEarned > 0.0) {
                        PillTag(
                            text = if (delta == 0) "与上月持平"
                            else "${if (deltaUp) "↑" else "↓"} ${kotlin.math.abs(delta)}% 环比",
                            color = if (deltaUp) Green else Coral,
                        )
                    }
                }
                ColSpacer(10.dp)
                RollingMoney(
                    value = monthEarned,
                    currency = state.settings.currency,
                    style = androidx.compose.ui.text.TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1.5).sp,
                    ),
                    digitHeight = 46.dp,
                )
                ColSpacer(16.dp)
                Row(Modifier.fillMaxWidth()) {
                    StatBlock("在岗时长", clockShort(monthNet), Modifier.weight(1f))
                    StatBlock("打卡次数", "${monthSessions.size} 次", Modifier.weight(1f))
                    StatBlock(
                        "平均时薪",
                        "${state.settings.currency}${money(avgRate, 2)}",
                        Modifier.weight(1f),
                        valueColor = Accent,
                    )
                }
            }
        }

        ColSpacer(16.dp)

        SectionCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("本月每日收入", color = TextHi, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "峰值 ${state.settings.currency}${money(maxDaily, 0)}",
                        color = TextLo,
                        fontSize = 10.sp,
                    )
                }
                ColSpacer(14.dp)
                Row(
                    modifier = Modifier.fillMaxWidth().height(96.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    dailyEarned.forEach { (day, value) ->
                        val ratio = if (maxDaily <= 0.0) 0f else (value / maxDaily).toFloat()
                        val isToday = day == LocalDate.now().dayOfMonth
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height((6 + 84 * ratio).dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    when {
                                        value <= 0.0 -> Brush.verticalGradient(
                                            listOf(Color0, Color0)
                                        )
                                        isToday -> Brush.verticalGradient(listOf(Accent, Accent.copy(alpha = 0.35f)))
                                        else -> Brush.verticalGradient(
                                            listOf(Accent.copy(alpha = 0.9f), Accent.copy(alpha = 0.25f))
                                        )
                                    }
                                )
                        )
                    }
                }
                ColSpacer(8.dp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("1 日", color = TextLo, fontSize = 9.sp)
                    Text("${thisMonth.lengthOfMonth()} 日", color = TextLo, fontSize = 9.sp)
                }
            }
        }

        ColSpacer(16.dp)

        SectionCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text("夜班津贴", color = TextHi, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                ColSpacer(12.dp)
                Row(Modifier.fillMaxWidth()) {
                    StatBlock(
                        "本月津贴",
                        "${state.settings.currency}${money(monthAllowance, 2)}",
                        Modifier.weight(1f),
                        valueColor = Violet,
                    )
                    StatBlock(
                        "累计津贴",
                        "${state.settings.currency}${money(totalAllowance, 2)}",
                        Modifier.weight(1f),
                        valueColor = Violet,
                    )
                    StatBlock("夜班累计", clockShort(totalNight), Modifier.weight(1f))
                }
                ColSpacer(12.dp)
                Text(
                    text = "夜班时段 ${state.settings.nightWindowText}，每小时多赚 " +
                        "${state.settings.currency}${money(state.settings.nightAllowance, 2)}",
                    color = TextLo,
                    fontSize = 10.sp,
                )
            }
        }

        ColSpacer(16.dp)

        SectionCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text("全部累计", color = TextHi, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                ColSpacer(12.dp)
                Row(Modifier.fillMaxWidth()) {
                    StatBlock(
                        "总收入",
                        "${state.settings.currency}${money(totalEarned, 2)}",
                        Modifier.weight(1f),
                        valueColor = Accent,
                    )
                    StatBlock("总在岗", clockShort(totalNet), Modifier.weight(1f))
                }
                ColSpacer(12.dp)
                Row(Modifier.fillMaxWidth()) {
                    StatBlock("出勤天数", "$totalDays 天", Modifier.weight(1f))
                    StatBlock(
                        "日均收入",
                        "${state.settings.currency}${money(avgDaily, 2)}",
                        Modifier.weight(1f),
                    )
                }
                if (totalDays == 0) {
                    ColSpacer(10.dp)
                    Text("还没有任何记录，去首页开始第一次打卡", color = TextLo, fontSize = 10.sp)
                }
            }
        }

        ColSpacer(12.dp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(Stroke))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (totalDays > 0) "数据全部保存在本机，不上传任何服务器" else "",
                color = TextLo,
                fontSize = 9.sp,
            )
        }
    }
}

private fun dayOf(epochMs: Long, zone: ZoneId): LocalDate =
    Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate()

private val Color0 = androidx.compose.ui.graphics.Color(0xFF221E19)
