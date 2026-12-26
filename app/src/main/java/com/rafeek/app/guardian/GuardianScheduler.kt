package com.rafeek.app.guardian

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.rafeek.app.core.data.RafeekDatabase
import com.rafeek.app.core.data.UserPreferences
import com.rafeek.app.domain.EgyptPrayerCalculator
import com.rafeek.app.domain.ReminderSchedulerLogic
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

object GuardianScheduler {

    suspend fun scheduleAllDailyReminders(context: Context) {
        val prefs = UserPreferences(context).getOnce()
        val waves = RafeekDatabase.getInstance(context).dao().getAllWavesOnce()
        val peakHour = waves.groupingBy { it.hour }.eachCount().maxByOrNull { it.value }?.key

        val reminders = ReminderSchedulerLogic.buildDailyReminders(
            prayer = prefs.prayerSchedule,
            learnedPeakRiskHour = peakHour
        )
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = ZonedDateTime.now(ZoneId.systemDefault())

        reminders.forEachIndexed { idx, r ->
            var target = now.withHour(r.hour).withMinute(r.minute).withSecond(0).withNano(0)
            if (!target.isAfter(now)) target = target.plusDays(1)
            val triggerMs = target.toInstant().toEpochMilli()

            val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                putExtra(ReminderAlarmReceiver.EXTRA_ID, 2000 + idx)
                putExtra(ReminderAlarmReceiver.EXTRA_TITLE, r.titleDiscreet)
                putExtra(ReminderAlarmReceiver.EXTRA_BODY, r.bodyDiscreet)
                putExtra(ReminderAlarmReceiver.EXTRA_OPEN_WAVE, r.category == "PRE_RISK" || r.category == "LEARNED")
            }
            val pi = PendingIntent.getBroadcast(
                context,
                2000 + idx,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            runCatching {
                if (android.os.Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
                }
            }.onFailure {
                runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi) }
            }
        }
    }

    fun schedulePeriodicChecks(context: Context) {
        val req = PeriodicWorkRequestBuilder<GuardianCheckWorker>(6, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "rafeek_guardian_check",
            ExistingPeriodicWorkPolicy.KEEP,
            req
        )
    }

    fun schedulePostBlockFollowUp(context: Context) {
        val req = OneTimeWorkRequestBuilder<PostBlockFollowUpWorker>()
            .setInitialDelay(10, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueue(req)
    }
}

class GuardianCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val userPrefs = UserPreferences(applicationContext)
        val currentPrefs = userPrefs.getOnce()
        // Only recalculate prayer times when user has auto-calc enabled
        if (currentPrefs.autoCalcPrayerTimes) {
            runCatching {
                val tzOffset = if (currentPrefs.egyptDstEnabled) 3.0 else 2.0
                val calc = EgyptPrayerCalculator.calculateForDate(
                    date = LocalDate.now(),
                    timeZoneOffsetHours = tzOffset
                )
                userPrefs.setPrayerSchedule(calc)
                GuardianScheduler.scheduleAllDailyReminders(applicationContext)
            }
        }
        val prefs = userPrefs.getOnce()
        val now = ZonedDateTime.now()
        val hour = now.hour

        // Gentle absence check (at most once every 36h)
        if (prefs.lastActiveDateKey.isNotBlank()) {
            val lastDate = runCatching { LocalDate.parse(prefs.lastActiveDateKey) }.getOrNull()
            if (lastDate != null && lastDate.plusDays(2).isBefore(LocalDate.now())) {
                val nowMs = System.currentTimeMillis()
                if (nowMs - prefs.lastAbsencePromptMs > 36L * 60L * 60L * 1000L) {
                    NotificationHelper.showDiscreetNotification(
                        applicationContext,
                        3001,
                        NotificationHelper.CH_REMINDERS,
                        "اطمئنان هادئ",
                        "خطوة دقيقة واحدة تكفي اليوم — نرحّب بعودتك دائمًا."
                    )
                    userPrefs.setLastAbsencePromptMs(nowMs)
                }
            }
        } else if (hour in 10..17 && now.minute < 25) {
            NotificationHelper.showDiscreetNotification(
                applicationContext,
                3002,
                NotificationHelper.CH_REMINDERS,
                "فحص سريع",
                "كيف إيقاع يومك ومزاجك الآن؟"
            )
        }
        return Result.success()
    }
}

class PostBlockFollowUpWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        NotificationHelper.showDiscreetNotification(
            applicationContext,
            3010,
            NotificationHelper.CH_REMINDERS,
            "اطمئنان بعد 10 دقائق",
            "هدأت اللحظة؟ تحقّق من نفسك أو اكتب سطرًا خفيفًا.",
            openWave = false
        )
        return Result.success()
    }
}
