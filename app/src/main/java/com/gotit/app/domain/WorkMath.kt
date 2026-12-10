package com.gotit.app.domain

import com.gotit.app.data.PauseRecord
import com.gotit.app.data.WorkSession
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

const val HOUR_MS = 3_600_000.0
const val DAY_MS = 86_400_000L

/** 实时 / 结束时的计算结果 */
data class Snapshot(
    /** 从上班到现在的墙钟时长 */
    val grossMs: Long,
    /** 净工作时长（扣除暂停） */
    val netMs: Long,
    val pausedMs: Long,
    /** 本次暂停已持续多久，未暂停为 0 */
    val currentPauseMs: Long,
    val nightMs: Long,
    val normalMs: Long,
    val baseRate: Double,
    val nightRate: Double,
    val normalEarned: Double,
    val nightEarned: Double,
    /** 因为夜班而多出来的那部分钱 */
    val allowanceEarned: Double,
    val totalEarned: Double,
) {
    val nightShare: Float
        get() = if (netMs <= 0L) 0f else (nightMs.toDouble() / netMs).toFloat().coerceIn(0f, 1f)

    val effectiveRate: Double
        get() = if (netMs <= 0L) 0.0 else totalEarned / (netMs / HOUR_MS)
}

object WorkMath {

    private val zone: ZoneId get() = ZoneId.systemDefault()

    /**
     * 计算 [startMs, endMs) 区间内落在夜班窗口里的毫秒数。
     * 夜班窗口支持跨零点（例如 22:00 → 次日 06:00）。
     */
    fun nightOverlap(
        startMs: Long,
        endMs: Long,
        startMinute: Int,
        endMinute: Int,
    ): Long {
        if (endMs <= startMs) return 0L
        if (startMinute == endMinute) return 0L
        val z = zone
        var total = 0L
        var day: LocalDate = Instant.ofEpochMilli(startMs).atZone(z).toLocalDate()
        val lastDay = Instant.ofEpochMilli(endMs).atZone(z).toLocalDate()
        var guard = 0
        while (!day.isAfter(lastDay) && guard < 500) {
            guard++
            val dayStart = day.atStartOfDay(z)
            val winStart = dayStart.plusMinutes(startMinute.toLong())
            val winEnd = if (endMinute > startMinute) {
                dayStart.plusMinutes(endMinute.toLong())
            } else {
                dayStart.plusDays(1).plusMinutes(endMinute.toLong())
            }
            val s = max(startMs, winStart.toInstant().toEpochMilli())
            val e = min(endMs, winEnd.toInstant().toEpochMilli())
            if (e > s) total += e - s
            day = day.plusDays(1)
        }
        return total
    }

    fun compute(session: WorkSession, now: Long, pauses: List<PauseRecord>): Snapshot {
        var pausedTotal = 0L
        var nightRemoved = 0L
        for (p in pauses) {
            val end = p.endAt ?: now
            if (end <= p.startAt) continue
            pausedTotal += end - p.startAt
            nightRemoved += nightOverlap(
                p.startAt, end, session.nightStartMinute, session.nightEndMinute
            )
        }
        // 兜底：暂停记录缺失时退回 session 上的汇总值
        if (pausedTotal == 0L && session.pausedMs > 0L) pausedTotal = session.pausedMs

        val gross = (now - session.startAt).coerceAtLeast(0L)
        val net = (gross - pausedTotal).coerceAtLeast(0L)
        val nightRaw = nightOverlap(
            session.startAt, now, session.nightStartMinute, session.nightEndMinute
        ) - nightRemoved
        val night = nightRaw.coerceIn(0L, net)

        val base = session.baseRate
        val nightRate = session.nightRate
        val normalEarned = (net - night) / HOUR_MS * base
        val nightEarned = night / HOUR_MS * nightRate

        val currentPause = session.pauseStartedAt
            ?.let { (now - it).coerceAtLeast(0L) } ?: 0L

        return Snapshot(
            grossMs = gross,
            netMs = net,
            pausedMs = pausedTotal,
            currentPauseMs = currentPause,
            nightMs = night,
            normalMs = net - night,
            baseRate = base,
            nightRate = nightRate,
            normalEarned = normalEarned,
            nightEarned = nightEarned,
            allowanceEarned = night / HOUR_MS * (nightRate - base).coerceAtLeast(0.0),
            totalEarned = normalEarned + nightEarned,
        )
    }

    /** 已结束的记录直接读快照字段，不重算，避免费率改动影响历史 */
    fun ofFinished(session: WorkSession): Snapshot {
        val net = session.netWorkedMs
        val night = session.nightWorkedMs
        val total = session.totalEarned
        val allowance = session.allowanceEarned
        val nightEarned = night / HOUR_MS * session.nightRate
        return Snapshot(
            grossMs = ((session.endAt ?: session.startAt) - session.startAt).coerceAtLeast(0L),
            netMs = net,
            pausedMs = session.pausedMs,
            currentPauseMs = 0L,
            nightMs = night,
            normalMs = (net - night).coerceAtLeast(0L),
            baseRate = session.baseRate,
            nightRate = session.nightRate,
            normalEarned = (total - nightEarned).coerceAtLeast(0.0),
            nightEarned = nightEarned,
            allowanceEarned = allowance,
            totalEarned = total,
        )
    }
}

/** 统一成「一条记录 = 一个可展示结果」 */
data class SessionStat(
    val session: WorkSession,
    val netMs: Long,
    val nightMs: Long,
    val totalEarned: Double,
    val allowanceEarned: Double,
    val day: LocalDate,
)

fun WorkSession.toStat(now: Long, pauses: List<PauseRecord>): SessionStat {
    val snap = if (isFinished) WorkMath.ofFinished(this) else WorkMath.compute(this, now, pauses)
    return SessionStat(
        session = this,
        netMs = snap.netMs,
        nightMs = snap.nightMs,
        totalEarned = snap.totalEarned,
        allowanceEarned = snap.allowanceEarned,
        day = Instant.ofEpochMilli(startAt).atZone(ZoneId.systemDefault()).toLocalDate(),
    )
}

// ---------- 格式化 ----------

fun money(value: Double, decimals: Int = 4): String =
    String.format(Locale.US, "%,.${decimals}f", value)

fun moneyShort(value: Double): String = when {
    value >= 10_000 -> String.format(Locale.US, "%.1fk", value / 1000)
    value >= 1000 -> String.format(Locale.US, "%.0f", value)
    else -> String.format(Locale.US, "%.0f", value)
}

fun clock(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d:%02d", total / 3600, (total % 3600) / 60, total % 60)
}

fun clockShort(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    return if (h > 0) "${h}h${m}m" else "${m}m"
}

fun hoursDecimal(ms: Long): String = String.format(Locale.US, "%.2f", ms / HOUR_MS)

fun timeOfDay(epochMs: Long): String {
    val t = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    return String.format(Locale.US, "%02d:%02d", t.hour, t.minute)
}

fun startOfDay(date: LocalDate = LocalDate.now()): Long =
    date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun weekdayLabel(date: LocalDate): String = when (date.dayOfWeek.value) {
    1 -> "周一"
    2 -> "周二"
    3 -> "周三"
    4 -> "周四"
    5 -> "周五"
    6 -> "周六"
    else -> "周日"
}
