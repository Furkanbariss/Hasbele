package com.virata.hasbele.core.domain.reminder

import com.virata.hasbele.core.content.DailyVerses
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VersePickerTest {

    @Test
    fun `selection is deterministic for the same date`() {
        val date = LocalDate.of(2026, 12, 2)

        val first = VersePicker.forDate(date, DailyVerses.all)
        val second = VersePicker.forDate(date, DailyVerses.all)

        assertEquals(first, second)
    }

    @Test
    fun `consecutive days return different verses`() {
        val start = LocalDate.of(2026, 12, 2)
        val verses = DailyVerses.all

        for (day in 0 until verses.size) {
            val today = VersePicker.forDate(start.plusDays(day.toLong()), verses)
            val tomorrow = VersePicker.forDate(start.plusDays(day.toLong() + 1), verses)
            assertNotEquals("day $day and ${day + 1} should differ", today.id, tomorrow.id)
        }
    }

    @Test
    fun `cycles through every verse and repeats after list length`() {
        val start = LocalDate.of(2026, 1, 1)
        val verses = DailyVerses.all

        val cycle = (0 until verses.size).map { offset ->
            VersePicker.forDate(start.plusDays(offset.toLong()), verses)
        }

        assertEquals(verses.size, cycle.map { it.id }.toSet().size)
        assertEquals(cycle.first(), VersePicker.forDate(start.plusDays(verses.size.toLong()), verses))
    }

    @Test
    fun `verses and hadiths are interleaved rather than grouped in two blocks`() {
        val start = LocalDate.of(2026, 1, 1)
        val verses = DailyVerses.all
        val kinds = (0 until verses.size).map { offset ->
            VersePicker.forDate(start.plusDays(offset.toLong()), verses).kind
        }
        val transitions = kinds.zipWithNext().count { (a, b) -> a != b }

        assertTrue("expected ayet and hadis to be mixed, transitions=$transitions", transitions > 2)
    }

    @Test
    fun `works for dates before unix epoch`() {
        val oldDate = LocalDate.of(1960, 5, 15)
        val picked = VersePicker.forDate(oldDate, DailyVerses.all)

        assertTrue(DailyVerses.all.contains(picked))
    }
}
