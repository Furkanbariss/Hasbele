package com.virata.hasbele.core.domain.reminder

import java.time.LocalTime
import java.time.ZonedDateTime

object ReminderTime {
    const val DEFAULT_MINUTE_OF_DAY: Int = 20 * 60
    const val MINUTES_PER_DAY: Int = 24 * 60

    fun hourOf(minuteOfDay: Int): Int {
        require(minuteOfDay in 0 until MINUTES_PER_DAY) { "minuteOfDay out of range: $minuteOfDay" }
        return minuteOfDay / 60
    }

    fun minuteOf(minuteOfDay: Int): Int {
        require(minuteOfDay in 0 until MINUTES_PER_DAY) { "minuteOfDay out of range: $minuteOfDay" }
        return minuteOfDay % 60
    }

    fun of(hour: Int, minute: Int): Int {
        require(hour in 0..23) { "hour out of range: $hour" }
        require(minute in 0..59) { "minute out of range: $minute" }
        return hour * 60 + minute
    }

    /**
     * O günün hedef saati henüz gelmediyse bugünü, geldiyse ya da geçtiyse yarını döner.
     * [ZonedDateTime] kullanıldığı için yaz/kış saati geçişlerinde de yerel saat korunur.
     */
    fun nextTriggerAt(now: ZonedDateTime, minuteOfDay: Int): ZonedDateTime {
        require(minuteOfDay in 0 until MINUTES_PER_DAY) { "minuteOfDay out of range: $minuteOfDay" }
        val targetTime = LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)
        val today = ZonedDateTime.of(now.toLocalDate(), targetTime, now.zone)
        return if (today.isAfter(now)) {
            today
        } else {
            ZonedDateTime.of(now.toLocalDate().plusDays(1), targetTime, now.zone)
        }
    }
}
