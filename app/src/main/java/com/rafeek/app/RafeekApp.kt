package com.rafeek.app

import android.app.Application
import com.rafeek.app.guardian.GuardianScheduler
import com.rafeek.app.guardian.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RafeekApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        GuardianScheduler.schedulePeriodicChecks(this)
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { GuardianScheduler.scheduleAllDailyReminders(this@RafeekApp) }
        }
    }
}
