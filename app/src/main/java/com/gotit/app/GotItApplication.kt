package com.gotit.app

import android.app.Application
import android.content.Context
import com.gotit.app.data.AppDatabase
import com.gotit.app.data.SettingsRepository
import com.gotit.app.data.WorkRepository

class AppContainer(context: Context) {
    private val db = AppDatabase.get(context)
    val settings = SettingsRepository(context)
    val repository = WorkRepository(db.sessionDao(), db.pauseDao(), settings)
}

class GotItApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
