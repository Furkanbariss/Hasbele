package com.virata.hasbele.core.domain.model

import com.virata.hasbele.core.domain.reminder.ReminderTime

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * Reklam için KVKK açık rızasının durumu. İlk açılışta bir kez sorulur; Ayarlar'daki "Reklam tercihi"
 * satırından her an verilip geri alınabilir. Yalnız [GRANTED] reklam gösterir.
 */
enum class AdsConsent { UNKNOWN, GRANTED, DENIED }

data class AppSettings(
    // Camide ilk dokunuş duyulmasın diye ses kapalı başlar.
    val soundEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val volumeKeysEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val beadStyleId: String = DEFAULT_BEAD_STYLE_ID,
    // Sessizlik rıza değildir: cevap verilmeden reklam gösterilmez.
    val adsConsent: AdsConsent = AdsConsent.UNKNOWN,
    /** Reklam için açık rızanın verildiği an (epoch ms); KVKK'da ispat yükü bizde. Geri alınca silinir. */
    val adsConsentAt: Long? = null,
    /** İlk açılış bilgilendirmesi okundu; ayar değildir ama açılışta hazır olsun diye burada durur. */
    val welcomeSeen: Boolean = false,
    /** Kullanım ipucu gösterilmiş sayfalar; her sayfanın ipucu bir kez çıkar. */
    val toursSeen: Set<Tour> = emptySet(),
    /** Günlük ayet ve hadis hatırlatma bildirimi açık mı. */
    val reminderEnabled: Boolean = false,
    /** Günlük hatırlatmanın gün içi dakikası (varsayılan 20:00). */
    val reminderMinuteOfDay: Int = ReminderTime.DEFAULT_MINUTE_OF_DAY,
    /** İlk açılıştaki günlük hatırlatma sorusu cevaplandı mı. */
    val reminderAsked: Boolean = false,
) {
    /** Reklam yalnız açık rızayla gösterilir; reddeden ya da cevap vermeyen reklam görmez. */
    val adsAllowed: Boolean get() = adsConsent == AdsConsent.GRANTED

    /** Rıza verildi: an kaydedilir. */
    fun withAdsConsentGiven(at: Long): AppSettings =
        copy(adsConsent = AdsConsent.GRANTED, adsConsentAt = at)

    /** Ret ya da geri alma: reklam durur, rızanın anı silinir. */
    fun withAdsConsentDenied(): AppSettings =
        copy(adsConsent = AdsConsent.DENIED, adsConsentAt = null)

    /** Sayfanın ipucu yalnız ilk açılış bilgilendirmesinden sonra ve bir kez gösterilir. */
    fun shouldShowTour(tour: Tour): Boolean = welcomeSeen && tour !in toursSeen

    fun withTourSeen(tour: Tour): AppSettings = copy(toursSeen = toursSeen + tour)

    companion object {
        const val DEFAULT_BEAD_STYLE_ID = "amber"
    }
}
