package com.focuslauncher.app

import android.app.Application
import com.focuslauncher.app.util.CrashLogger

class FocusLauncherApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLogger.install(this)
    }
}
