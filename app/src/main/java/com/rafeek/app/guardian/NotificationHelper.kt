package com.rafeek.app.guardian

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.rafeek.app.MainActivity
import com.rafeek.app.R

object NotificationHelper {

    const val CH_REMINDERS = "rafeek_reminders"
    const val CH_GUARDIAN = "rafeek_guardian"
    const val CH_TAMPER = "rafeek_tamper"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CH_REMINDERS, "تذكيرات هادئة", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "تذكيرات الصباح والفحص المسائي والصلوات بصياغة متخفية."
                lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_GUARDIAN, "حضور الحماية الليلية", NotificationManager.IMPORTANCE_LOW).apply {
                description = "حضور هادئ ومتخفٍ أثناء نافذة الحماية."
                lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_TAMPER, "مراجعة الحماية", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "تنبيهات محاولات التعديل أو تثبيت تطبيقات جديدة."
                lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            }
        )
    }

    fun showDiscreetNotification(
        context: Context,
        id: Int,
        channelId: String,
        title: String,
        body: String,
        openWave: Boolean = false
    ) {
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (openWave) putExtra(MainActivity.EXTRA_OPEN_WAVE, true)
        }
        val pi = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPriority(
                if (channelId == CH_TAMPER) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .build()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(id, notif)
    }
}
