package com.rafeek.app.guardian

import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.rafeek.app.MainActivity
import com.rafeek.app.R

class GuardianForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NotificationHelper.ensureChannels(this)
        val openWaveIntent = Intent(this, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_WAVE, true)
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            901,
            openWaveIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, NotificationHelper.CH_GUARDIAN)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("الوضع الهادئ مفعّل")
            .setContentText("اضغط هنا في أي لحظة لوقفة تنفس سريعة.")
            .setContentIntent(pi)
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()

        startForeground(9001, notif)
        return START_STICKY
    }
}
