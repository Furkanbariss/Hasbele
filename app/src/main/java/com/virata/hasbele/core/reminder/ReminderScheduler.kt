package com.virata.hasbele.core.reminder

interface ReminderScheduler {
    fun schedule(minuteOfDay: Int)
    fun cancel()
}
