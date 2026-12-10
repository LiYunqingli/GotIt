package com.gotit.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingStore by preferencesDataStore(name = "gotit_settings")

/**
 * 全部可配置项。默认值保证首次安装就能用。
 */
data class AppSettings(
    /** 正常时薪（元/小时） */
    val baseHourlyRate: Double = 22.0,
    /** 夜班时薪 = 正常时薪 + 津贴（元/小时） */
    val nightHourlyRate: Double = 32.0,
    /** 夜班开始时间，当天分钟数 */
    val nightStartMinute: Int = 22 * 60,
    /** 夜班结束时间，当天分钟数（小于开始时间表示跨零点） */
    val nightEndMinute: Int = 6 * 60,
    /** 每日收入目标，用于进度环 */
    val dailyGoal: Double = 200.0,
    /** 操作震动反馈 */
    val vibrate: Boolean = true,
    /** 货币符号 */
    val currency: String = "¥",
    /** 上班中保持屏幕常亮 */
    val keepScreenOn: Boolean = true,
    /**
     * 界面配色。
     * [THEME_DARK] 暖黑（默认，原生皮肤） · [THEME_LIGHT] 暖白 · [THEME_SYSTEM] 跟随系统
     */
    val themeMode: String = THEME_DARK,
) {
    val nightAllowance: Double
        get() = (nightHourlyRate - baseHourlyRate).coerceAtLeast(0.0)

    val nightWindowText: String
        get() = "${minuteText(nightStartMinute)} — ${minuteText(nightEndMinute)}（次日）"

    val nightCoversMidnight: Boolean
        get() = nightEndMinute <= nightStartMinute

    companion object {
        const val THEME_DARK = "dark"
        const val THEME_LIGHT = "light"
        const val THEME_SYSTEM = "system"

        val THEME_MODES = listOf(THEME_DARK, THEME_LIGHT, THEME_SYSTEM)

        fun themeLabel(mode: String): String = when (mode) {
            THEME_LIGHT -> "浅色"
            THEME_SYSTEM -> "跟随系统"
            else -> "深色"
        }
    }
}

private fun minuteText(m: Int): String {
    val mm = ((m % 1440) + 1440) % 1440
    return String.format(java.util.Locale.US, "%02d:%02d", mm / 60, mm % 60)
}

class SettingsRepository(context: Context) {

    private object K {
        val BASE = doublePreferencesKey("base_rate")
        val NIGHT = doublePreferencesKey("night_rate")
        val NIGHT_START = intPreferencesKey("night_start")
        val NIGHT_END = intPreferencesKey("night_end")
        val GOAL = doublePreferencesKey("daily_goal")
        val VIBRATE = booleanPreferencesKey("vibrate")
        val CURRENCY = stringPreferencesKey("currency")
        val KEEP_AWAKE = booleanPreferencesKey("keep_awake")
        val THEME = stringPreferencesKey("theme_mode")
    }

    private val store = context.applicationContext.settingStore

    val values: Flow<AppSettings> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p -> p.toSettings() }

    private fun Preferences.toSettings() = AppSettings(
        baseHourlyRate = this[K.BASE] ?: 22.0,
        nightHourlyRate = this[K.NIGHT] ?: 32.0,
        nightStartMinute = this[K.NIGHT_START] ?: 22 * 60,
        nightEndMinute = this[K.NIGHT_END] ?: 6 * 60,
        dailyGoal = this[K.GOAL] ?: 200.0,
        vibrate = this[K.VIBRATE] ?: true,
        currency = this[K.CURRENCY] ?: "¥",
        keepScreenOn = this[K.KEEP_AWAKE] ?: true,
        themeMode = (this[K.THEME] ?: AppSettings.THEME_DARK)
            .takeIf { it in AppSettings.THEME_MODES } ?: AppSettings.THEME_DARK,
    )

    suspend fun current(): AppSettings = values.first()

    /**
     * 读-改-写必须全部发生在同一个 [androidx.datastore.core.DataStore.edit] 里。
     *
     * 之前是「先 current() 取快照，再 edit 写入」：连续两次修改（比如快速连点两个开关）
     * 会各自基于同一份旧快照，后一次把前一次的改动整体覆盖掉。
     * edit 的 block 本身被 DataStore 串行化，在里面读最新值才是原子的。
     */
    suspend fun mutate(block: (AppSettings) -> AppSettings) {
        store.edit { p ->
            val next = block(p.toSettings())
            p[K.BASE] = next.baseHourlyRate.coerceIn(0.0, 100_000.0)
            p[K.NIGHT] = next.nightHourlyRate.coerceIn(0.0, 100_000.0)
            p[K.NIGHT_START] = ((next.nightStartMinute % 1440) + 1440) % 1440
            p[K.NIGHT_END] = ((next.nightEndMinute % 1440) + 1440) % 1440
            p[K.GOAL] = next.dailyGoal.coerceIn(0.0, 10_000_000.0)
            p[K.VIBRATE] = next.vibrate
            p[K.CURRENCY] = next.currency.ifBlank { "¥" }
            p[K.KEEP_AWAKE] = next.keepScreenOn
            p[K.THEME] = next.themeMode.takeIf { it in AppSettings.THEME_MODES }
                ?: AppSettings.THEME_DARK
        }
    }
}
