package com.virata.hasbele.core.content

import com.virata.hasbele.core.domain.reminder.VerseKind
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyVersesTest {

    private val verses = DailyVerses.all

    @Test
    fun `list is not empty and includes both ayet and hadis`() {
        assertTrue(verses.isNotEmpty())
        assertTrue(verses.any { it.kind == VerseKind.AYET })
        assertTrue(verses.any { it.kind == VerseKind.HADIS })
    }

    @Test
    fun `ids are unique and non blank`() {
        assertTrue(verses.all { it.id.isNotBlank() })
        assertEquals(verses.size, verses.map { it.id }.toSet().size)
    }

    @Test
    fun `every text fits within 160 characters`() {
        for (verse in verses) {
            assertTrue("${verse.id} text is blank", verse.text.isNotBlank())
            assertTrue(
                "${verse.id} text length ${verse.text.length} exceeds 160",
                verse.text.length <= 160,
            )
        }
    }

    @Test
    fun `every title fits within 24 characters`() {
        for (verse in verses) {
            assertTrue("${verse.id} title is blank", verse.title.isNotBlank())
            assertTrue(
                "${verse.id} title length ${verse.title.length} exceeds 24",
                verse.title.length <= 24,
            )
        }
    }

    @Test
    fun `every verse names its simplified source`() {
        for (verse in verses) {
            assertTrue("${verse.id} source is blank", verse.source.isNotBlank())
            assertTrue(
                "${verse.id} source should note simplification",
                verse.source.endsWith(", sadeleştirilmiştir"),
            )
        }
    }

    @Test
    fun `daily verses and reminder domain have no android imports`() {
        val files = listOf(
            sourceFile("core/content/DailyVerses.kt"),
            sourceFile("core/domain/reminder/DailyVerse.kt"),
            sourceFile("core/domain/reminder/ReminderTime.kt"),
            sourceFile("core/domain/reminder/VersePicker.kt"),
        )
        for (file in files) {
            val forbidden = file.readLines().filter { line ->
                val trimmed = line.trim()
                trimmed.startsWith("import android.") || trimmed.startsWith("import androidx.")
            }
            assertTrue("${file.name} must not import android/androidx: $forbidden", forbidden.isEmpty())
        }
    }

    private fun sourceFile(relativePath: String): File {
        val fromModule = File("src/main/java/com/virata/hasbele/$relativePath")
        if (fromModule.exists()) return fromModule
        val fromRoot = File("app/src/main/java/com/virata/hasbele/$relativePath")
        if (fromRoot.exists()) return fromRoot
        error("Source file not found: $relativePath (cwd=${File(".").absolutePath})")
    }
}
