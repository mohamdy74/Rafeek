package com.rafeek.app.guardian

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_LOCKED_BOOT_COMPLETED
        ) {
            GuardianScheduler.schedulePeriodicChecks(context)
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { GuardianScheduler.scheduleAllDailyReminders(context) }
            }
        }
    }
}
