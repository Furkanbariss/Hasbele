package com.virata.hasbele.core.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.virata.hasbele.core.domain.reminder.ReminderTime
import java.time.ZonedDateTime

/**
 * Kesin zamanlı alarm izni (SCHEDULE_EXACT_ALARM / USE_EXACT_ALARM) istemez; [AlarmManager.setWindow]
 * ile seçilen saatten itibaren en fazla ~10 dakikalık pencerede tetiklenir (API 31+ en küçük pencere).
 */
class AlarmReminderScheduler(
    private val context: Context,
    private val now: () -> ZonedDateTime = ZonedDateTime::now,
) : ReminderScheduler {

    override fun schedule(minuteOfDay: Int) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        if (alarmManager == null) {
            Log.e(TAG, "AlarmManager alınamadı; günlük hatırlatma kurulamadı")
            return
        }
        val triggerAt = ReminderTime.nextTriggerAt(now(), minuteOfDay)
        val pendingIntent = buildPendingIntent(PendingIntent.FLAG_UPDATE_CURRENT)
        if (pendingIntent == null) {
            Log.e(TAG, "PendingIntent oluşturulamadı; günlük hatırlatma kurulamadı")
            return
        }
        alarmManager.setWindow(
            AlarmManager.RTC_WAKEUP,
            triggerAt.toInstant().toEpochMilli(),
            WINDOW_MILLIS,
            pendingIntent,
        )
    }

    override fun cancel() {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = buildPendingIntent(PendingIntent.FLAG_NO_CREATE) ?: return
        alarmManager?.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun buildPendingIntent(flag: Int): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_SHOW_DAILY_VERSE
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            flag or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        private const val TAG = "AlarmReminderScheduler"
        private const val REQUEST_CODE = 1001
        private const val WINDOW_MILLIS = 10L * 60L * 1000L
    }
}
