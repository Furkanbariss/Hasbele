package com.virata.hasbele.feature.about

import com.virata.hasbele.core.data.repository.SettingsRepository
import com.virata.hasbele.core.domain.model.AdsConsent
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

/** Google onayı Activity ister; onun bitişi burada [WelcomeViewModel.onAdsPrepared] ile taklit edilir. */
@OptIn(ExperimentalCoroutinesApi::class)
class WelcomeViewModelTest {

    private val store = FakeSettingsStore()
    private val reminderScheduler = FakeReminderScheduler()

    private fun TestScope.viewModel(): WelcomeViewModel {
        val viewModel = WelcomeViewModel(
            SettingsRepository(store, backgroundScope),
            FakeAdsController(),
            reminderScheduler,
            now = { CONSENT_TIME },
        )
        runCurrent()
        return viewModel
    }

    @Test
    fun `nothing is stored before the consent question is answered`() = runTest {
        val viewModel = viewModel()

        assertEquals(WelcomeStep.INTRO, viewModel.step.value)
        assertFalse(store.current.welcomeSeen)
        assertFalse(store.current.reminderAsked)
        assertEquals(AdsConsent.UNKNOWN, store.current.adsConsent)
    }

    @Test
    fun `accepting ads waits for google consent then asks about daily reminder`() = runTest {
        val viewModel = viewModel()

        viewModel.onAdsConsentAnswered(granted = true)
        runCurrent()

        assertEquals(AdsConsent.GRANTED, store.current.adsConsent)
        assertEquals(CONSENT_TIME, store.current.adsConsentAt)
        assertEquals(WelcomeStep.PREPARING_ADS, viewModel.step.value)
        assertFalse("welcome stays until google consent is done", store.current.welcomeSeen)

        viewModel.onAdsPrepared()
        runCurrent()

        assertEquals(WelcomeStep.ASK_REMINDER, viewModel.step.value)
        assertFalse("welcome stays until reminder question is answered", store.current.welcomeSeen)
        assertFalse(store.current.reminderAsked)

        viewModel.onReminderAnswered(enabled = true)
        runCurrent()

        assertEquals(WelcomeStep.DONE, viewModel.step.value)
        assertTrue(store.current.welcomeSeen)
        assertTrue(store.current.reminderAsked)
        assertTrue(store.current.reminderEnabled)
        assertEquals(listOf(20 * 60), reminderScheduler.scheduledMinutes)
    }

    @Test
    fun `declining ads skips google consent and asks about daily reminder`() = runTest {
        val viewModel = viewModel()

        viewModel.onAdsConsentAnswered(granted = false)
        runCurrent()

        assertEquals(AdsConsent.DENIED, store.current.adsConsent)
        assertNull(store.current.adsConsentAt)
        assertFalse(store.current.adsAllowed)
        assertEquals(WelcomeStep.ASK_REMINDER, viewModel.step.value)
        assertFalse(store.current.welcomeSeen)

        viewModel.onReminderAnswered(enabled = false)
        runCurrent()

        assertEquals(WelcomeStep.DONE, viewModel.step.value)
        assertTrue("welcome shows only once", store.current.welcomeSeen)
        assertTrue("reminder question is recorded as asked", store.current.reminderAsked)
        assertFalse(store.current.reminderEnabled)
        assertTrue(reminderScheduler.scheduledMinutes.isEmpty())
    }

    @Test
    fun `accepting reminder after declining ads enables and schedules reminder`() = runTest {
        val viewModel = viewModel()

        viewModel.onAdsConsentAnswered(granted = false)
        runCurrent()
        viewModel.onReminderAnswered(enabled = true)
        runCurrent()

        assertEquals(WelcomeStep.DONE, viewModel.step.value)
        assertTrue(store.current.reminderEnabled)
        assertTrue(store.current.reminderAsked)
        assertTrue(store.current.welcomeSeen)
        assertEquals(listOf(20 * 60), reminderScheduler.scheduledMinutes)
    }

    @Test
    fun `a second answer is ignored`() = runTest {
        val viewModel = viewModel()
        viewModel.onAdsConsentAnswered(granted = false)
        runCurrent()

        viewModel.onAdsConsentAnswered(granted = true)
        runCurrent()

        assertEquals(AdsConsent.DENIED, store.current.adsConsent)

        viewModel.onReminderAnswered(enabled = false)
        runCurrent()
        viewModel.onReminderAnswered(enabled = true)
        runCurrent()

        assertFalse(store.current.reminderEnabled)
        assertTrue(reminderScheduler.scheduledMinutes.isEmpty())
    }
}

private const val CONSENT_TIME = 1_000L
