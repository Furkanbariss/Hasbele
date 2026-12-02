package com.virata.hasbele.testing

import com.virata.hasbele.core.reminder.ReminderScheduler

class FakeReminderScheduler : ReminderScheduler {
    val scheduledMinutes = mutableListOf<Int>()
    var cancelCount = 0
        private set

    override fun schedule(minuteOfDay: Int) {
        scheduledMinutes += minuteOfDay
    }

    override fun cancel() {
        cancelCount++
    }
}
