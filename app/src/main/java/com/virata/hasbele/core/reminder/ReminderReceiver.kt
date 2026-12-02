package com.virata.hasbele.core.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.virata.hasbele.TesbihApp
import com.virata.hasbele.core.content.DailyVerses
import com.virata.hasbele.core.domain.reminder.VersePicker
import java.time.LocalDate
import kotlinx.coroutines.launch

/** Günlük alarm geldiğinde o günün ayet ya da hadisini gösterir ve ertesi günü kurar. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != null && intent.action != ACTION_SHOW_DAILY_VERSE) return
        val app = context.applicationContext as? TesbihApp ?: return
        val container = app.container
        val pendingResult = goAsync()
        container.applicationScope.launch {
            try {
                container.settingsRepository.awaitLoaded()
                val settings = container.settingsRepository.settings.value
                if (!settings.reminderEnabled) return@launch
                val verse = VersePicker.forDate(LocalDate.now(), DailyVerses.all)
                container.reminderNotifier.show(verse)
                container.reminderScheduler.schedule(settings.reminderMinuteOfDay)
            } catch (exception: Exception) {
                Log.e(TAG, "Günlük hatırlatma işlenirken hata oluştu", exception)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_SHOW_DAILY_VERSE = "com.virata.hasbele.action.SHOW_DAILY_VERSE"
        private const val TAG = "ReminderReceiver"
    }
}
