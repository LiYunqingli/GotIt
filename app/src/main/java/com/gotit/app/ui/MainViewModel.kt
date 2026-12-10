package com.gotit.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gotit.app.AppContainer
import com.gotit.app.data.AppSettings
import com.gotit.app.data.PauseRecord
import com.gotit.app.data.WorkRepository
import com.gotit.app.data.WorkSession
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppUiState(
    val ready: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val sessions: List<WorkSession> = emptyList(),
    val active: WorkSession? = null,
    val activePauses: List<PauseRecord> = emptyList(),
    /** 统一时间源：日历/统计要把进行中的班次算进去，需要跟着时钟走 */
    val now: Long = System.currentTimeMillis(),
)

class MainViewModel(private val repo: WorkRepository) : ViewModel() {

    // 只在界面订阅时走时，用来刷新「进行中」班次的实时金额
    private val ticker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(300)
        }
    }

    val state: StateFlow<AppUiState> = combine(
        repo.settingsFlow,
        repo.sessions,
        repo.activeSession,
        repo.activePauses,
        ticker,
    ) { settings, sessions, active, pauses, now ->
        // 进行中的这班始终跟随当前设置：用户改完时薪立刻生效
        val live = active?.copy(
            baseRate = settings.baseHourlyRate,
            nightRate = settings.nightHourlyRate,
            nightStartMinute = settings.nightStartMinute,
            nightEndMinute = settings.nightEndMinute,
        )
        AppUiState(
            ready = true,
            settings = settings,
            sessions = sessions,
            active = live,
            activePauses = pauses,
            now = now,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppUiState())

    private val _justFinished = MutableStateFlow<WorkSession?>(null)
    val justFinished: StateFlow<WorkSession?> = _justFinished

    fun startWork() = viewModelScope.launch { repo.start() }

    fun pauseWork() = viewModelScope.launch {
        state.value.active?.let { repo.pause(it.id) }
    }

    fun resumeWork() = viewModelScope.launch {
        state.value.active?.let { repo.resume(it.id) }
    }

    fun finishWork() = viewModelScope.launch {
        state.value.active?.let { repo.finish(it.id) }?.let { _justFinished.value = it }
    }

    fun dismissFinished() {
        _justFinished.value = null
    }

    fun deleteSession(id: Long) = viewModelScope.launch { repo.delete(id) }

    fun updateNote(id: Long, note: String) = viewModelScope.launch { repo.updateNote(id, note) }

    fun clearAll() = viewModelScope.launch { repo.deleteEverything() }

    fun editSettings(block: (AppSettings) -> AppSettings) = viewModelScope.launch {
        repo.settings.mutate(block)
    }
}

class MainViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MainViewModel(container.repository) as T
    }
}
