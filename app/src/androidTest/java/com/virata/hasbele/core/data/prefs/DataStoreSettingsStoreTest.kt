package com.virata.hasbele.core.data.prefs

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.virata.hasbele.core.domain.model.AppSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DataStoreSettingsStoreTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun reminderFieldsPersistAcrossReads() = runBlocking {
        val store = DataStoreSettingsStore(context)
        val original = store.settings.first()
        try {
            store.update {
                AppSettings(
                    reminderEnabled = true,
                    reminderMinuteOfDay = 7 * 60 + 45,
                    reminderAsked = true,
                )
            }

            val saved = store.settings.first()
            assertTrue(saved.reminderEnabled)
            assertEquals(7 * 60 + 45, saved.reminderMinuteOfDay)
            assertTrue(saved.reminderAsked)

            store.update { it.copy(reminderEnabled = false) }

            val disabled = store.settings.first()
            assertFalse(disabled.reminderEnabled)
            assertEquals(7 * 60 + 45, disabled.reminderMinuteOfDay)
            assertTrue(disabled.reminderAsked)
        } finally {
            store.update { original }
        }
    }
}
