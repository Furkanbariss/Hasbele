package com.virata.hasbele.core.domain.reminder

import java.time.LocalDate
import kotlin.random.Random

object VersePicker {
    private const val SHUFFLE_SEED = 20261202L

    /**
     * Belirlenimli, sabit tohumlu karıştırmayla günün metnini seçer; liste bitince başa döner.
     */
    fun forDate(date: LocalDate, verses: List<DailyVerse>): DailyVerse {
        require(verses.isNotEmpty()) { "verses must not be empty" }
        val shuffled = verses.shuffled(Random(SHUFFLE_SEED))
        val index = Math.floorMod(date.toEpochDay(), shuffled.size.toLong()).toInt()
        return shuffled[index]
    }
}
