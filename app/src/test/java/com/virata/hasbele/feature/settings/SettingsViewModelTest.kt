package com.virata.hasbele.feature.settings

import com.virata.hasbele.core.data.repository.SettingsRepository
import com.virata.hasbele.core.domain.model.AdsConsent
import com.virata.hasbele.core.domain.model.AppSettings
import com.virata.hasbele.core.domain.model.ThemeMode
import com.virata.hasbele.core.domain.model.Tour
import com.virata.hasbele.testing.FakeAdsController
import com.virata.hasbele.testing.FakeReminderScheduler
import com.virata.hasbele.testing.FakeSettingsStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val store = FakeSettingsStore()
    private val reminderScheduler = FakeReminderScheduler()

    private fun TestScope.viewModel(): SettingsViewModel {
        val viewModel = SettingsViewModel(
            SettingsRepository(store, backgroundScope),
            FakeAdsController(),
            reminderScheduler,
            now = { CONSENT_TIME },
        )
        runCurrent()
        return viewModel
    }

    @Test
    fun `each control changes only its own setting`() = runTest {
        val viewModel = viewModel()
        val changes: List<Pair<() -> Unit, AppSettings>> = listOf(
            { viewModel.onSoundChange(true) } to AppSettings(soundEnabled = true),
            { viewModel.onHapticsChange(false) } to AppSettings(hapticsEnabled = false),
            { viewModel.onVolumeKeysChange(false) } to AppSettings(volumeKeysEnabled = false),
            { viewModel.onKeepScreenOnChange(false) } to AppSettings(keepScreenOn = false),
            { viewModel.onThemeChange(ThemeMode.DARK) } to AppSettings(theme = ThemeMode.DARK),
            { viewModel.onBeadStyleChange("dark_wood") } to AppSettings(beadStyleId = "dark_wood"),
            { viewModel.onAdsConsentGiven() } to
                AppSettings(adsConsent = AdsConsent.GRANTED, adsConsentAt = CONSENT_TIME),
            { viewModel.onAdsConsentDenied() } to AppSettings(adsConsent = AdsConsent.DENIED),
        )

        changes.forEach { (change, expected) ->
            store.update { AppSettings() }
            runCurrent()

            change()
            runCurrent()

            assertEquals(expected, store.current)
        }
    }

    @Test
    fun `tips can be shown again on every page`() = runTest {
        val viewModel = viewModel()
        store.update { it.copy(toursSeen = Tour.entries.toSet()) }
        runCurrent()

        viewModel.onShowToursAgain()
        runCurrent()

        assertTrue(store.current.toursSeen.isEmpty())
    }

    @Test
    fun `no ads until consent is given`() = runTest {
        viewModel()

        assertEquals(AdsConsent.UNKNOWN, store.current.adsConsent)
        assertFalse(store.current.adsAllowed)
        assertNull(store.current.adsConsentAt)
    }

    @Test
    fun `declining later withdraws the consent and its record`() = runTest {
        val viewModel = viewModel()
        viewModel.onAdsConsentGiven()
        runCurrent()
        assertTrue(store.current.adsAllowed)

        viewModel.onAdsConsentDenied()
        runCurrent()

        assertEquals(AdsConsent.DENIED, store.current.adsConsent)
        assertFalse(store.current.adsAllowed)
        assertNull(store.current.adsConsentAt)
    }

    @Test
    fun `consent can be given again after a refusal`() = runTest {
        val viewModel = viewModel()
        viewModel.onAdsConsentDenied()
        runCurrent()

        viewModel.onAdsConsentGiven()
        runCurrent()

        assertTrue(store.current.adsAllowed)
        assertEquals(CONSENT_TIME, store.current.adsConsentAt)
    }

    @Test
    fun `screen follows the stored settings`() = runTest {
        val viewModel = viewModel()

        store.update { it.copy(theme = ThemeMode.LIGHT) }
        runCurrent()

        assertEquals(ThemeMode.LIGHT, viewModel.settings.value.theme)
    }

    @Test
    fun `enabling reminder stores setting and schedules alarm`() = runTest {
        val viewModel = viewModel()

        viewModel.onReminderEnabledChange(true)
        runCurrent()

        assertTrue(store.current.reminderEnabled)
        assertTrue(store.current.reminderAsked)
        assertEquals(listOf(20 * 60), reminderScheduler.scheduledMinutes)
        assertEquals(0, reminderScheduler.cancelCount)
    }

    @Test
    fun `disabling reminder stores setting and cancels alarm`() = runTest {
        val viewModel = viewModel()
        viewModel.onReminderEnabledChange(true)
        runCurrent()

        viewModel.onReminderEnabledChange(false)
        runCurrent()

        assertFalse(store.current.reminderEnabled)
        assertEquals(1, reminderScheduler.cancelCount)
    }

    @Test
    fun `changing reminder time reschedules only when reminder is enabled`() = runTest {
        val viewModel = viewModel()

        viewModel.onReminderTimeChange(7 * 60 + 15)
        runCurrent()

        assertEquals(7 * 60 + 15, store.current.reminderMinuteOfDay)
        assertTrue("disabled reminder should not schedule", reminderScheduler.scheduledMinutes.isEmpty())

        viewModel.onReminderEnabledChange(true)
        runCurrent()
        viewModel.onReminderTimeChange(21 * 60 + 45)
        runCurrent()

        assertEquals(21 * 60 + 45, store.current.reminderMinuteOfDay)
        assertEquals(listOf(7 * 60 + 15, 21 * 60 + 45), reminderScheduler.scheduledMinutes)
    }
}

private const val CONSENT_TIME = 1_000L
