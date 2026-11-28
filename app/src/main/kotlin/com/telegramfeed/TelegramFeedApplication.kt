package com.telegramfeed

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class TelegramFeedApplication : Application() {
    override fun onCreate() {
        super.onCreate()
    }
}
