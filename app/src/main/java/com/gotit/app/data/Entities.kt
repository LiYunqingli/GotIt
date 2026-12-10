package com.gotit.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

const val STATUS_RUNNING = 0
const val STATUS_PAUSED = 1
const val STATUS_FINISHED = 2

/**
 * 一次「上班」记录。
 *
 * 关键设计：所有实时数值都不落库，只存「开始时间 / 暂停区间 / 费率快照」。
 * 这样 App 被杀死、被清理、重启手机之后，重新打开只需要用当前时间重新算一遍，
 * 结果和一直在前台跑完全一致。
 */
@Entity(tableName = "work_sessions")
data class WorkSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** 上班时间戳 */
    val startAt: Long,
    /** 下班时间戳，未结束为 null */
    val endAt: Long? = null,
    /** STATUS_RUNNING / STATUS_PAUSED / STATUS_FINISHED */
    val status: Int = STATUS_RUNNING,
    /** 费率。上班开始时快照一份，结束时按当时设置再覆盖一次，保证「改了时薪立刻生效」 */
    val baseRate: Double,
    val nightRate: Double,
    val nightStartMinute: Int,
    val nightEndMinute: Int,
    /** 已累计暂停时长（不含当前正在进行的暂停） */
    val pausedMs: Long = 0L,
    /** 当前暂停开始时间，非暂停状态为 null */
    val pauseStartedAt: Long? = null,
    /** 结束时的净工作时长 */
    val netWorkedMs: Long = 0L,
    /** 结束时的夜班时长 */
    val nightWorkedMs: Long = 0L,
    /** 结束时的总收入 */
    val totalEarned: Double = 0.0,
    /** 结束时的夜班津贴部分 */
    val allowanceEarned: Double = 0.0,
    val note: String = "",
) {
    val isFinished: Boolean get() = status == STATUS_FINISHED
    val isRunning: Boolean get() = status == STATUS_RUNNING
    val isPaused: Boolean get() = status == STATUS_PAUSED
}

/**
 * 暂停区间。用于精确计算「夜班时长」——只把实际在岗的时间算进去。
 */
@Entity(
    tableName = "pause_records",
    indices = [Index("sessionId")]
)
data class PauseRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long,
    val startAt: Long,
    /** null 表示仍在暂停中 */
    val endAt: Long? = null,
)
