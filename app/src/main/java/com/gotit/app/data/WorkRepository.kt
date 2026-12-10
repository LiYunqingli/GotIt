package com.gotit.app.data

import com.gotit.app.domain.WorkMath
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

@OptIn(ExperimentalCoroutinesApi::class)
class WorkRepository(
    private val sessionDao: WorkSessionDao,
    private val pauseDao: PauseRecordDao,
    val settings: SettingsRepository,
) {
    val sessions: Flow<List<WorkSession>> = sessionDao.observeAll()

    val activeSession: Flow<WorkSession?> = sessionDao.observeActive()

    val activePauses: Flow<List<PauseRecord>> = activeSession.flatMapLatest { s ->
        if (s == null) flowOf(emptyList()) else pauseDao.observeFor(s.id)
    }

    val settingsFlow: Flow<AppSettings> = settings.values

    suspend fun start(): Long? {
        if (sessionDao.findActive() != null) return null
        val s = settings.current()
        val now = System.currentTimeMillis()
        return sessionDao.insert(
            WorkSession(
                startAt = now,
                status = STATUS_RUNNING,
                baseRate = s.baseHourlyRate,
                nightRate = s.nightHourlyRate,
                nightStartMinute = s.nightStartMinute,
                nightEndMinute = s.nightEndMinute,
            )
        )
    }

    suspend fun pause(id: Long) {
        val s = sessionDao.findById(id) ?: return
        if (!s.isRunning) return
        val now = System.currentTimeMillis()
        pauseDao.insert(PauseRecord(sessionId = id, startAt = now))
        sessionDao.update(s.copy(status = STATUS_PAUSED, pauseStartedAt = now))
    }

    suspend fun resume(id: Long) {
        val s = sessionDao.findById(id) ?: return
        if (!s.isPaused) return
        val now = System.currentTimeMillis()
        pauseDao.closeOpen(id, now)
        val extra = s.pauseStartedAt?.let { (now - it).coerceAtLeast(0L) } ?: 0L
        sessionDao.update(
            s.copy(
                status = STATUS_RUNNING,
                pauseStartedAt = null,
                pausedMs = s.pausedMs + extra,
            )
        )
    }

    /** 结束上班，把最终结果写死到记录里 */
    suspend fun finish(id: Long): WorkSession? {
        val s = sessionDao.findById(id) ?: return null
        if (s.isFinished) return s
        val now = System.currentTimeMillis()
        if (s.isPaused) pauseDao.closeOpen(id, now)
        val pauses = pauseDao.listFor(id)
        // 与界面显示保持一致：结束瞬间按当前设置结算
        val cfg = settings.current()
        val priced = s.copy(
            baseRate = cfg.baseHourlyRate,
            nightRate = cfg.nightHourlyRate,
            nightStartMinute = cfg.nightStartMinute,
            nightEndMinute = cfg.nightEndMinute,
            pauseStartedAt = null,
        )
        val snap = WorkMath.compute(priced, now, pauses)
        val closed = priced.copy(
            endAt = now,
            status = STATUS_FINISHED,
            pausedMs = snap.pausedMs,
            netWorkedMs = snap.netMs,
            nightWorkedMs = snap.nightMs,
            totalEarned = snap.totalEarned,
            allowanceEarned = snap.allowanceEarned,
        )
        sessionDao.update(closed)
        return closed
    }

    suspend fun updateNote(id: Long, note: String) {
        val s = sessionDao.findById(id) ?: return
        sessionDao.update(s.copy(note = note))
    }

    suspend fun delete(id: Long) {
        pauseDao.deleteFor(id)
        sessionDao.deleteById(id)
    }

    suspend fun deleteEverything() {
        pauseDao.deleteAll()
        sessionDao.deleteAll()
    }
}
