package com.virata.hasbele.core.domain.reminder

import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderTimeTest {

    private val istanbul = ZoneId.of("Europe/Istanbul")
    private val berlin = ZoneId.of("Europe/Berlin")

    @Test
    fun `schedules for today when target time has not arrived yet`() {
        val now = ZonedDateTime.of(2026, 3, 10, 19, 59, 0, 0, istanbul)

        val trigger = ReminderTime.nextTriggerAt(now, ReminderTime.of(20, 0))

        assertEquals(ZonedDateTime.of(2026, 3, 10, 20, 0, 0, 0, istanbul), trigger)
    }

    @Test
    fun `schedules for tomorrow when target time has already passed`() {
        val now = ZonedDateTime.of(2026, 3, 10, 20, 1, 0, 0, istanbul)

        val trigger = ReminderTime.nextTriggerAt(now, ReminderTime.of(20, 0))

        assertEquals(ZonedDateTime.of(2026, 3, 11, 20, 0, 0, 0, istanbul), trigger)
    }

    @Test
    fun `schedules for tomorrow when now is at the exact target time`() {
        val now = ZonedDateTime.of(2026, 3, 10, 20, 0, 0, 0, istanbul)

        val trigger = ReminderTime.nextTriggerAt(now, ReminderTime.of(20, 0))

        assertEquals(ZonedDateTime.of(2026, 3, 11, 20, 0, 0, 0, istanbul), trigger)
    }

    @Test
    fun `handles midnight target time before and at midnight`() {
        val justBeforeMidnight = ZonedDateTime.of(2026, 3, 10, 23, 59, 0, 0, istanbul)
        assertEquals(
            ZonedDateTime.of(2026, 3, 11, 0, 0, 0, 0, istanbul),
            ReminderTime.nextTriggerAt(justBeforeMidnight, ReminderTime.of(0, 0)),
        )

        val atMidnight = ZonedDateTime.of(2026, 3, 11, 0, 0, 0, 0, istanbul)
        assertEquals(
            ZonedDateTime.of(2026, 3, 12, 0, 0, 0, 0, istanbul),
            ReminderTime.nextTriggerAt(atMidnight, ReminderTime.of(0, 0)),
        )

        assertEquals(
            ZonedDateTime.of(2026, 3, 11, 0, 1, 0, 0, istanbul),
            ReminderTime.nextTriggerAt(atMidnight, ReminderTime.of(0, 1)),
        )
    }

    @Test
    fun `preserves wall clock time across spring forward DST transition`() {
        // Europe/Berlin yaz saatine 29 Mart 2026 02:00 -> 03:00 geçer.
        val beforeSpringForward = ZonedDateTime.of(2026, 3, 28, 20, 0, 0, 0, berlin)

        val trigger = ReminderTime.nextTriggerAt(beforeSpringForward, ReminderTime.of(20, 0))

        assertEquals(ZonedDateTime.of(2026, 3, 29, 20, 0, 0, 0, berlin), trigger)
        assertEquals(20, trigger.hour)
        assertEquals(0, trigger.minute)
        assertEquals(Duration.ofHours(23), Duration.between(beforeSpringForward, trigger))
    }

    @Test
    fun `preserves wall clock time across fall back DST transition`() {
        // Europe/Berlin kış saatine 25 Ekim 2026 03:00 -> 02:00 geçer.
        val beforeFallBack = ZonedDateTime.of(2026, 10, 24, 20, 0, 0, 0, berlin)

        val trigger = ReminderTime.nextTriggerAt(beforeFallBack, ReminderTime.of(20, 0))

        assertEquals(ZonedDateTime.of(2026, 10, 25, 20, 0, 0, 0, berlin), trigger)
        assertEquals(20, trigger.hour)
        assertEquals(0, trigger.minute)
        assertEquals(Duration.ofHours(25), Duration.between(beforeFallBack, trigger))
    }

    @Test
    fun `does not fire twice during fall back repeated hour`() {
        val firstOccurrence = ZonedDateTime.of(2026, 10, 25, 2, 30, 0, 0, berlin)
            .withEarlierOffsetAtOverlap()

        val trigger = ReminderTime.nextTriggerAt(firstOccurrence, ReminderTime.of(2, 30))

        assertEquals(ZonedDateTime.of(2026, 10, 26, 2, 30, 0, 0, berlin), trigger)
    }

    @Test
    fun `hour and minute helpers round trip`() {
        val minuteOfDay = ReminderTime.of(20, 35)
        assertEquals(20, ReminderTime.hourOf(minuteOfDay))
        assertEquals(35, ReminderTime.minuteOf(minuteOfDay))
        assertEquals(20 * 60, ReminderTime.DEFAULT_MINUTE_OF_DAY)
    }
}
