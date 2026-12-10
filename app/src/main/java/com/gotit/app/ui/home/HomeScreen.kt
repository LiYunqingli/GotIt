package com.gotit.app.ui.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gotit.app.domain.DAY_MS
import com.gotit.app.domain.WorkMath
import com.gotit.app.domain.clock
import com.gotit.app.domain.clockShort
import com.gotit.app.domain.money
import com.gotit.app.domain.moneyShort
import com.gotit.app.domain.startOfDay
import com.gotit.app.domain.timeOfDay
import com.gotit.app.domain.weekdayLabel
import com.gotit.app.ui.AppUiState
import com.gotit.app.ui.components.ColSpacer
import com.gotit.app.ui.components.GhostButton
import com.gotit.app.ui.components.PillTag
import com.gotit.app.ui.components.PrimaryButton
import com.gotit.app.ui.components.RingProgress
import com.gotit.app.ui.components.RollingAmount
import com.gotit.app.ui.components.RollingMoney
import com.gotit.app.ui.components.SectionCard
import com.gotit.app.ui.components.StatBlock
import com.gotit.app.ui.theme.Green
import com.gotit.app.ui.theme.Coral
import com.gotit.app.ui.theme.AccentDeep
import com.gotit.app.ui.theme.AccentHi
import com.gotit.app.ui.theme.BgDeep
import com.gotit.app.ui.theme.Card
import com.gotit.app.ui.theme.CardSoft
import com.gotit.app.ui.theme.CtaGradient
import com.gotit.app.ui.theme.Fill
import com.gotit.app.ui.theme.Night
import com.gotit.app.ui.theme.Accent
import com.gotit.app.ui.theme.Stroke
import com.gotit.app.ui.theme.TextHi
import com.gotit.app.ui.theme.TextLo
import com.gotit.app.ui.theme.TextMid
import com.gotit.app.ui.theme.Track
import com.gotit.app.ui.theme.Violet
import com.gotit.app.util.haptic
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private data class DayBar(
    val date: LocalDate,
    val earned: Double,
    val isToday: Boolean,
)

@Composable
fun HomeScreen(
    state: AppUiState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val settings = state.settings
    val session = state.active
    val working = session?.isRunning == true
    val paused = session?.isPaused == true

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(session?.id) {
        if (session == null) {
            now = System.currentTimeMillis()
            return@LaunchedEffect
        }
        while (true) {
            now = System.currentTimeMillis()
            delay(100)
        }
    }

    // 上班中保持常亮
    val view = LocalView.current
    DisposableEffect(session?.id, settings.keepScreenOn) {
        view.keepScreenOn = session != null && settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    val snap = remember(session, state.activePauses, now) {
        session?.let { WorkMath.compute(it, now, state.activePauses) }
    }

    val today = LocalDate.now()
    val byDay = remember(state.sessions) {
        state.sessions
            .filter { it.isFinished }
            .groupBy {
                Instant.ofEpochMilli(it.startAt).atZone(ZoneId.systemDefault()).toLocalDate()
            }
    }
    val todayFinished = byDay[today].orEmpty()

    val todayEarnedPast = todayFinished.sumOf { it.totalEarned }
    val todayNetPast = todayFinished.sumOf { it.netWorkedMs }
    val todayEarned = todayEarnedPast + (snap?.totalEarned ?: 0.0)
    val todayNet = todayNetPast + (snap?.netMs ?: 0L)
    val todayNight = todayFinished.sumOf { it.nightWorkedMs } + (snap?.nightMs ?: 0L)
    val punchCount = todayFinished.size + if (session != null) 1 else 0

    val goal = settings.dailyGoal
    val goalProgress = if (goal <= 0.0) 0f else (todayEarned / goal).toFloat().coerceIn(0f, 1f)

    val weekBars = remember(state.sessions, today, todayEarned) {
        (6 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            DayBar(
                date = d,
                // 今天那根柱子要包含正在进行的这一班，否则和上方「今日收入」对不上
                earned = if (offset == 0) todayEarned else state.sessions
                    .filter { it.isFinished }
                    .filter {
                        Instant.ofEpochMilli(it.startAt).atZone(ZoneId.systemDefault()).toLocalDate() == d
                    }
                    .sumOf { it.totalEarned },
                isToday = offset == 0,
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 28.dp),
    ) {
        HeaderRow(working = working, paused = paused)

        ColSpacer(20.dp)

        if (session == null) {
            IdleBlock(
                currency = settings.currency,
                todayEarned = todayEarned,
                todayNet = todayNet,
                todayNight = todayNight,
                punchCount = punchCount,
                goal = goal,
                progress = goalProgress,
                onStart = {
                    haptic(context, settings.vibrate, 22L)
                    onStart()
                },
            )
        } else {
            WorkingBlock(
                currency = settings.currency,
                // 圆环标签是「今日收入」，这里必须传今天所有班次（含已完成）的合计，
                // 只传本班金额会和下方目标进度、日历、统计全部对不上
                totalEarned = todayEarned,
                sessionEarned = snap?.totalEarned ?: 0.0,
                allowance = snap?.allowanceEarned ?: 0.0,
                netMs = snap?.netMs ?: 0L,
                nightMs = snap?.nightMs ?: 0L,
                startAt = session.startAt,
                currentPauseMs = snap?.currentPauseMs ?: 0L,
                progress = goalProgress,
                goal = goal,
                todayEarned = todayEarned,
                baseRate = session.baseRate,
                nightRate = session.nightRate,
                paused = paused,
                onPause = {
                    haptic(context, settings.vibrate, 18L)
                    onPause()
                },
                onResume = {
                    haptic(context, settings.vibrate, 18L)
                    onResume()
                },
                onFinish = {
                    haptic(context, settings.vibrate, 26L)
                    onFinish()
                },
            )
        }

        ColSpacer(18.dp)
        WeekCard(bars = weekBars, currency = settings.currency)
    }
}

@Composable
private fun HeaderRow(working: Boolean, paused: Boolean) {
    val today = LocalDate.now()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = "${today.monthValue}月${today.dayOfMonth}日 · ${weekdayLabel(today)}",
                color = TextLo,
                fontSize = 12.sp,
                letterSpacing = 1.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = greeting(),
                color = TextHi,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        when {
            working -> PillTag("工作中", Accent, dot = true)
            paused -> PillTag("已暂停", Violet, dot = true)
            else -> PillTag("待命", TextMid)
        }
    }
}

private fun greeting(): String {
    val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when (h) {
        in 0..4 -> "夜班辛苦了"
        in 5..8 -> "早上好"
        in 9..11 -> "上午好"
        in 12..13 -> "午休一下"
        in 14..17 -> "下午好"
        in 18..21 -> "晚上好"
        else -> "还在扛着"
    }
}

@Composable
private fun IdleBlock(
    currency: String,
    todayEarned: Double,
    todayNet: Long,
    todayNight: Long,
    punchCount: Int,
    goal: Double,
    progress: Float,
    onStart: () -> Unit,
) {
    SectionCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("今日收入", color = TextLo, fontSize = 11.sp, letterSpacing = 1.5.sp)
                    Spacer(Modifier.height(8.dp))
                    RollingMoney(
                        value = todayEarned,
                        currency = currency,
                        style = BigAmount(28),
                        digitHeight = 38.dp,
                    )
                }
                PillTag(text = "$punchCount 次打卡", color = TextMid)
            }

            Spacer(Modifier.height(18.dp))
            GoalBar(progress = progress)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "目标 ${currency}${money(goal, 0)}",
                    color = TextLo,
                    fontSize = 11.sp,
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    color = if (progress >= 1f) Green else Accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth()) {
                StatBlock("在岗时长", clockShort(todayNet), Modifier.weight(1f))
                StatBlock("夜班时长", clockShort(todayNight), Modifier.weight(1f))
                StatBlock("打卡次数", "${punchCount} 次", Modifier.weight(1f))
            }
        }
    }

    ColSpacer(22.dp)

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        StartOrb(onStart = onStart)
    }
}

@Composable
private fun StartOrb(onStart: () -> Unit) {
    Box(Modifier.size(232.dp), contentAlignment = Alignment.Center) {
        // 用径向渐变做光晕，而不是两级同心圆盘：
        // 同心圆在深底上会读成「黑胶唱片」的沟纹，像旧素材
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(
                            Accent.copy(alpha = 0.26f),
                            Accent.copy(alpha = 0.07f),
                            Color.Transparent,
                        ),
                    )
                )
        )
        PrimaryButton(
            text = "开始上班",
            onClick = onStart,
            modifier = Modifier.size(144.dp),
            height = 144.dp,
            colors = CtaGradient,
        )
    }
}

@Composable
private fun WorkingBlock(
    currency: String,
    totalEarned: Double,
    /** 本班自己的收入，只用来算折算时薪，别和今日累计混用 */
    sessionEarned: Double,
    allowance: Double,
    netMs: Long,
    nightMs: Long,
    startAt: Long,
    currentPauseMs: Long,
    progress: Float,
    goal: Double,
    todayEarned: Double,
    baseRate: Double,
    nightRate: Double,
    paused: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinish: () -> Unit,
) {
    val ringColors = if (paused) listOf(Violet, Violet.copy(alpha = 0.55f)) else listOf(Accent, AccentHi)

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        RingProgress(
            progress = progress,
            modifier = Modifier.size(272.dp),
            strokeWidth = 16.dp,
            trackColor = Stroke,
            colors = ringColors,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (paused) "已暂停" else "今日收入",
                    color = if (paused) Violet else TextLo,
                    fontSize = 11.sp,
                    letterSpacing = 1.6.sp,
                )
                Spacer(Modifier.height(6.dp))
                RollingMoney(
                    value = totalEarned,
                    currency = currency,
                    style = BigAmount(30),
                    digitHeight = 42.dp,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "+$currency",
                        color = Night,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                    RollingAmount(
                        value = allowance,
                        decimals = 4,
                        style = BigAmount(11),
                        color = Night,
                        digitHeight = 15.dp,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("夜班津贴", color = Night.copy(alpha = 0.75f), fontSize = 10.sp)
                }
            }
        }
    }

    ColSpacer(18.dp)

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Crossfade(
            targetState = paused,
            animationSpec = tween(200),
            label = "clockLabel",
        ) { isPaused ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isPaused) "暂停中 ${clock(currentPauseMs)}" else clock(netMs),
                    color = if (isPaused) Violet else TextHi,
                    fontSize = if (isPaused) 20.sp else 30.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isPaused) "收入已冻结，继续后接着算" else "净在岗时长",
                    color = TextLo,
                    fontSize = 11.sp,
                )
                if (!isPaused && netMs > 16 * 3_600_000L) {
                    Spacer(Modifier.height(10.dp))
                    PillTag(
                        text = "已连续 ${netMs / 3_600_000L} 小时，是不是忘了下班？",
                        color = Coral,
                        dot = true,
                    )
                }
            }
        }
    }

    ColSpacer(20.dp)

    Row(Modifier.fillMaxWidth()) {
        if (paused) {
            PrimaryButton(
                text = "继续上班",
                onClick = onResume,
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.PlayArrow,
            )
            Spacer(Modifier.width(12.dp))
            GhostButton(
                text = "下班",
                onClick = onFinish,
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.Stop,
            )
        } else {
            GhostButton(
                text = "暂停",
                onClick = onPause,
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.Pause,
            )
            Spacer(Modifier.width(12.dp))
            PrimaryButton(
                text = "下班",
                onClick = onFinish,
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.Stop,
            )
        }
    }

    ColSpacer(18.dp)

    SectionCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 16.dp, horizontal = 18.dp)) {
            Row(Modifier.fillMaxWidth()) {
                StatBlock("上班时间", timeOfDay(startAt), Modifier.weight(1f))
                StatBlock("夜班时长", clockShort(nightMs), Modifier.weight(1f), valueColor = Night)
                StatBlock(
                    "折算时薪",
                    // 必须用本班的收入算，用今日累计除以本班时长会算出离谱的数（比如 ¥66）
                    "$currency${money(if (netMs > 0) (sessionEarned / (netMs / 3_600_000.0)) else baseRate, 2)}",
                    Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(14.dp))
            GoalBar(progress = progress)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = if (goal > 0) "今日目标 $currency${money(goal, 0)}" else "未设置目标",
                    color = TextLo,
                    fontSize = 10.sp,
                )
                Text(
                    text = if (goal > todayEarned) {
                        "还差 $currency${money(goal - todayEarned, 2)}"
                    } else {
                        "已达标 🎉"
                    },
                    color = if (goal > todayEarned) TextMid else Accent,
                    fontSize = 10.sp,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "夜班时薪 $currency${money(nightRate, 2)} · 正常 $currency${money(baseRate, 2)}",
                color = TextLo,
                fontSize = 10.sp,
            )
        }
    }
}

@Composable
private fun GoalBar(progress: Float) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            // 轨道必须用 Track 而不是 CardSoft：浅色皮肤下 CardSoft 几乎等于卡片白，
            // 进度为 0 时整条 bar 会彻底消失
            .background(Track)
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Brush.horizontalGradient(listOf(Accent, AccentHi)))
        )
    }
}

@Composable
private fun WeekCard(bars: List<DayBar>, currency: String) {
    val maxEarned = bars.maxOfOrNull { it.earned } ?: 0.0
    SectionCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("近 7 天", color = TextHi, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "$currency${money(bars.sumOf { it.earned }, 2)}",
                    color = Accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                bars.forEach { bar ->
                    val ratio = if (maxEarned <= 0.0) 0f else (bar.earned / maxEarned).toFloat()
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = if (bar.earned > 0) moneyShort(bar.earned) else "",
                            color = if (bar.isToday) Accent else TextLo,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height((if (bar.earned > 0) 8f + 46f * ratio else 3f).dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when {
                                        bar.isToday -> Brush.verticalGradient(
                                            listOf(Accent, Accent.copy(alpha = 0.35f))
                                        )
                                        bar.earned > 0 -> Brush.verticalGradient(
                                            listOf(Accent.copy(alpha = 0.75f), Accent.copy(alpha = 0.22f))
                                        )
                                        else -> Brush.verticalGradient(
                                            listOf(Fill, Fill)
                                        )
                                    }
                                )
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (bar.isToday) "今天" else weekdayLabel(bar.date).takeLast(1),
                            color = if (bar.isToday) Accent else TextLo,
                            fontSize = 9.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

private fun BigAmount(size: Int) = androidx.compose.ui.text.TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = size.sp,
    fontWeight = FontWeight.Bold,
    // 负间距会把等宽字形的测量宽度压窄，滚动数字会被裁掉右半边，这里保持 0
    letterSpacing = 0.sp,
)
