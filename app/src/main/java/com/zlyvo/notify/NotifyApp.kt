package com.zlyvo.notify

import android.app.Application
import com.zlyvo.notify.data.HistoryStore
import com.zlyvo.notify.data.SettingsRepository

class NotifyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SettingsRepository.get(this)
        HistoryStore.get(this)
    }
}
