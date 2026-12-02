package com.virata.hasbele.core.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.virata.hasbele.TesbihApp
import kotlinx.coroutines.launch

/**
 * Cihaz yeniden başladığında, saat ya da saat dilimi değiştiğinde veya uygulama güncellendiğinde
 * günlük hatırlatma alarmını yeniden kurar.
 */
class ReminderRescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED_ACTIONS) return
        val app = context.applicationContext as? TesbihApp ?: return
        val container = app.container
        val pendingResult = goAsync()
        container.applicationScope.launch {
            try {
                container.settingsRepository.awaitLoaded()
                val settings = container.settingsRepository.settings.value
                if (settings.reminderEnabled) {
                    container.reminderScheduler.schedule(settings.reminderMinuteOfDay)
                } else {
                    container.reminderScheduler.cancel()
                }
            } catch (exception: Exception) {
                Log.e(TAG, "Günlük hatırlatma yeniden kurulamadı", exception)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "ReminderReschedule"
        private val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
        )
    }
}
