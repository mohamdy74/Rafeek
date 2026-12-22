package com.rafeek.app.guardian

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(EXTRA_ID, 1001)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "تذكير لطيف"
        val body = intent.getStringExtra(EXTRA_BODY) ?: "وقفة قصيرة لترتيب يومك."
        val openWave = intent.getBooleanExtra(EXTRA_OPEN_WAVE, false)

        NotificationHelper.showDiscreetNotification(
            context = context,
            id = id,
            channelId = NotificationHelper.CH_REMINDERS,
            title = title,
            body = body,
            openWave = openWave
        )

        // Reschedule daily reminders for next day
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { GuardianScheduler.scheduleAllDailyReminders(context) }
        }
    }

    companion object {
        const val EXTRA_ID = "extra_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_OPEN_WAVE = "extra_open_wave"
    }
}
