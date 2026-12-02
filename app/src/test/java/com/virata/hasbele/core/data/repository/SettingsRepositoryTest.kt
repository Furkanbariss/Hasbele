package com.virata.hasbele.core.data.repository

import com.virata.hasbele.core.domain.model.AdsConsent
import com.virata.hasbele.core.domain.model.AppSettings
import com.virata.hasbele.core.domain.model.ThemeMode
import com.virata.hasbele.testing.FakeSettingsStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsRepositoryTest {

    @Test
    fun `defaults start silent, without ad consent and keep the other features on`() {
        assertEquals(
            AppSettings(
                soundEnabled = false,
                hapticsEnabled = true,
                volumeKeysEnabled = true,
                keepScreenOn = true,
                theme = ThemeMode.SYSTEM,
                beadStyleId = "amber",
                adsConsent = AdsConsent.UNKNOWN,
                adsConsentAt = null,
                welcomeSeen = false,
                reminderEnabled = false,
                reminderMinuteOfDay = 20 * 60,
                reminderAsked = false,
            ),
            AppSettings(),
        )
    }

    @Test
    fun `stored settings replace the defaults once read`() = runTest {
        val stored = AppSettings(soundEnabled = true, theme = ThemeMode.DARK)
        val repository = SettingsRepository(FakeSettingsStore(stored), backgroundScope)

        runCurrent()

        assertEquals(stored, repository.settings.value)
    }

    @Test
    fun `awaitLoaded waits for the first read`() = runTest {
        val stored = AppSettings(theme = ThemeMode.LIGHT)
        val repository = SettingsRepository(FakeSettingsStore(stored), backgroundScope)

        val waiting = async { repository.awaitLoaded() }
        assertFalse(waiting.isCompleted)
        runCurrent()

        assertTrue(waiting.isCompleted)
        assertEquals(ThemeMode.LIGHT, repository.settings.value.theme)
    }

    @Test
    fun `update reaches the store and the live value`() = runTest {
        val store = FakeSettingsStore()
        val repository = SettingsRepository(store, backgroundScope)
        runCurrent()

        repository.update { it.copy(hapticsEnabled = false) }
        runCurrent()

        assertFalse(store.current.hapticsEnabled)
        assertFalse(repository.settings.value.hapticsEnabled)
    }

    @Test
    fun `quick updates to different settings do not overwrite each other`() = runTest {
        val store = FakeSettingsStore()
        val repository = SettingsRepository(store, backgroundScope)
        runCurrent()

        repository.update { it.copy(soundEnabled = true) }
        repository.update { it.copy(keepScreenOn = false) }
        runCurrent()

        assertTrue(store.current.soundEnabled)
        assertFalse(store.current.keepScreenOn)
    }

    @Test
    fun `reminder fields are stored and read back`() = runTest {
        val store = FakeSettingsStore()
        val repository = SettingsRepository(store, backgroundScope)
        runCurrent()

        repository.update {
            it.copy(reminderEnabled = true, reminderMinuteOfDay = 8 * 60 + 30, reminderAsked = true)
        }
        runCurrent()

        assertTrue(store.current.reminderEnabled)
        assertEquals(8 * 60 + 30, store.current.reminderMinuteOfDay)
        assertTrue(store.current.reminderAsked)
        assertEquals(store.current, repository.settings.value)
    }
}
