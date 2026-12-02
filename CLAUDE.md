# Tesbih Uygulaması – MVP Mimarisi


## Amaç ve kapsam

Uygulamanın adı **Hasbele** (mağaza başlığı "Hasbele: Tesbih ve Müezzin"), paket adı `com.virata.hasbele`. Geliştiricinin Google Play'deki adı "Virata"dır; bu bir mahlastır, şirket değildir. İletişim: virata.software@gmail.com. Eski çalışma adı "Tesbihat Pro" iki mağazada da başka uygulamalarca kullanıldığı için 13 Kasım 2026'da bırakıldı. Ardından seçilen "Hamdele" TÜRKPATENT'te başkası adına tescilli çıktığı için (2021/187592) o da bırakıldı; "Hasbele"yi kullanıcı TÜRKPATENT'te sorguladı, boş. Proje klasörü, `TesbihatProTheme` gibi iç adlar kullanıcıya görünmediği için değiştirilmedi.

MVP, namaz sonrası tesbihatı ve serbest zikri dokunarak, titreşimle ve ses tuşlarıyla sayan, sayımı asla kaybetmeyen bir Android tesbih uygulamasıdır. Hedef, 8 Şubat 2027'de başlayan Ramazan'dan önce yayında olmaktır.

**MVP'de olanlar**

- Kayan boncuklu tesbih ekranı: dokunma, kaydırma, tık sesi, titreşim
- Tesbihat akışı: 33 Sübhanallah → 33 Elhamdülillah → 33 Allahu Ekber → yüze tamamlayan 1 tehlil, adımlar arası otomatik geçiş
- Hazır zikirler ve kullanıcının kendi zikri, hedef sayısıyla
- Ses tuşlarıyla sayma, ekranı açık tutma, karartma modu
- Günlük geçmiş (zikir başına toplam)
- Ayarlar: ses, titreşim, ses tuşları, ekranı açık tut, tema, reklam tercihi (KVKK açık rızası)
- Türkçe ve İngilizce arayüz
- Küçük AdMob native reklam kartları (Zikirler, Müezzinlik vakit listesi, Geçmiş, Ayarlar; yalnız açık rızayla); uygulama ücretsizdir, satın alma yoktur

**Bilerek dışarıda bırakılanlar (sonraki sürümler)**

- Müezzin modu: müezzinin yaptıklarını adım adım izleten, müezzinlerin ve müezzinliği öğrenenlerin takip edeceği ayrı mod
- Wear OS saat uygulaması ve ana ekran widget'ı
- Yeni tesbih modelleri (oltu taşı vb.); ileride reklamla alınacak, boncuk görünümü yine de şimdiden veri olarak tanımlanır
- Hesap, bulut eşitleme, namaz vakitleri, hatırlatıcı bildirimler
- Ek diller (Arapça, Endonezce, Urduca)

Ekran tamamen kapalıyken sayım MVP'de yok: Android'de ses tuşları ekran kapalıyken uygulamaya güvenilir şekilde ulaşmaz. Onun yerine karartma modu var: ekran açık kalır ama siyah ve en düşük parlaklıktadır.

## Teknoloji seçimleri

Tek Activity, Jetpack Compose ve MVVM ile tek modüllü bir uygulama; kütüphane sayısı bilerek az tutulur.

| Konu | Seçim | Neden |
| --- | --- | --- |
| Dil | Kotlin | Mevcut deneyim |
| Arayüz | Jetpack Compose + Material 3, tek Activity | Canvas ile boncuk çizimi kolay |
| Mimari | MVVM + tek yönlü veri akışı (UiState + olaylar) | Test edilebilir, sade |
| Navigasyon | Navigation Compose | Tesbih, Zikirler, Müezzinlik, Geçmiş, Ayarlar, Hakkında, ilk açılış |
| Veritabanı | Room (KSP ile) | Zikirler ve günlük geçmiş |
| Ayarlar ve aktif oturum | DataStore (Preferences) | Küçük anahtar-değer verisi |
| Bağımlılık enjeksiyonu | Manuel `AppContainer` | MVP'de Hilt kurulumu gereksiz yük; büyüyünce Hilt'e geçilir |
| Asenkron | Coroutines + Flow | Standart |
| Ses | `SoundPool` | Düşük gecikmeli tık sesi |
| Titreşim | `VibrationEffect` | API 26+ |
| Reklam | Google Mobile Ads (AdMob) + UMP onay SDK'sı | Liste içi native reklam ve AB onayı |
| Değerlendirme | Google Play In-App Review (`com.google.android.play:review`) | Kullanıcının isteği; Play'den çıkmadan puan verme. `review-ktx` R8'de eksik sınıf hatası verdiği için kullanılmaz |
| Test | JUnit + kotlinx-coroutines-test | Motor ve ViewModel testleri |
| minSdk | 26 (Android 8.0) | `VibrationEffect` ve `java.time` doğrudan kullanılır |
| compileSdk / targetSdk | Android Studio şablonunun verdiği | Play'in güncel hedef API şartı |

Sürümler `gradle/libs.versions.toml` içinde tutulur. Şablonun verdiği sürümler esas alınır; yeni kütüphane eklenirken sürüm uydurulmaz.

## Proje yapısı

Tek `app` modülü, özellik bazlı paketler; `core/domain` ve `core/content` Android'e bağımlı olmadığı için Wear OS geldiğinde ayrı modüle taşımak mekanik bir iş olur.

&#91;embedded content: bir dokunuşun akışı · 2 girdi, 4 çıktı\]

Dokunuş ekrana ve titreşime aynı karede yansır; diske yazma 300 ms gecikmeyle arka planda yapılır, bu yüzden hızlı sayımda takılma olmaz.

```
app/src/main/java/com/virata/hasbele/
├── TesbihApp.kt              // Application; AppContainer'ı kurar
├── MainActivity.kt           // tek Activity; ses tuşlarını yönlendirir
├── di/
│   └── AppContainer.kt       // tüm repository ve servislerin tek kaynağı
├── navigation/
│   └── AppNavHost.kt
├── core/
│   ├── domain/               // SAF KOTLIN: android.* / androidx.* import'u yasak
│   │   ├── model/            // Zikir, TesbihatStep, CounterState
│   │   ├── engine/           // CounterEngine, CounterEvent, CounterEffect
│   │   ├── muezzin/          // PrayerFlow, MuezzinStep, Recitation, MuezzinEngine
│   │   ├── reminder/         // DailyVerse, VerseKind, ReminderTime, VersePicker
│   │   └── review/           // ReviewPolicy: değerlendirme ne zaman sorulur
│   ├── content/              // tüm dini metinler burada
│   │   ├── PresetContent.kt  // hazır zikirler ve tesbihat
│   │   ├── MuezzinContent.kt // müezzinin okuduğu metinler (ezan, kamet, dualar)
│   │   ├── MuezzinFlows.kt   // 8 vaktin adım adım akışı
│   │   └── DailyVerses.kt    // günlük bildirimlerdeki ayet ve hadisler
│   ├── data/
│   │   ├── db/               // AppDatabase, entity'ler, DAO'lar
│   │   ├── prefs/            // SettingsStore, SessionStore, ReviewStore (DataStore)
│   │   └── repository/       // ZikirRepository, HistoryRepository, SettingsRepository, SessionRepository
│   ├── feedback/             // HapticsController, SoundController
│   ├── input/                // VolumeKeyDispatcher
│   ├── reminder/             // ReminderScheduler, AlarmReminderScheduler, ReminderNotifier, Receiver'lar
│   ├── ads/                  // AdsController (arayüz), AdMobAdsController, ConsentManager
│   ├── review/               // ReviewController (arayüz), PlayReviewController
│   └── ui/                   // theme/, components/ (NativeAdSlot, AdsConsentDialog vb.)
└── feature/
    ├── counter/              // CounterScreen, CounterViewModel, TesbihBeads (Canvas), DimOverlay
    ├── zikirs/               // ZikirListScreen, ZikirEditDialog, ZikirsViewModel
    ├── history/              // HistoryScreen, HistoryViewModel
    ├── settings/             // SettingsScreen, SettingsViewModel
    ├── muezzin/              // MuezzinScreen (vakit listesi, adım ekranı), MuezzinViewModel
    └── about/                // AboutScreen (Hakkında), WelcomeScreen (ilk açılış), ViewModel'leri
```

`tools/` ses ve ikon üreten betikleri, `docs/` gizlilik politikasını ve Play notlarını tutar.

**Kurallar**

- `feature` paketleri birbirini import etmez; ortak her şey `core`'da durur.
- Her ekran üç parçadır: `XxxScreen` (durumsuz composable; UiState ve lambda alır), `XxxRoute` (ViewModel'i bağlar), `XxxViewModel` (`StateFlow<UiState>` yayınlar).
- ViewModel'ler bağımlılıklarını `AppContainer`'dan bir `ViewModelProvider.Factory` ile alır.

## Sayaç motoru

Sayma mantığının tamamı `CounterEngine` adlı saf Kotlin bir durum makinesindedir; ekran, veritabanı ve titreşim yalnızca onun çıktısını dinler.

```kotlin
data class Zikir(
    val id: Long,
    val arabic: String?,            // Arapça yazılış
    val transliterationTr: String,  // "Sübhânallah"
    val transliterationEn: String?,
    val meaningTr: String?,
    val meaningEn: String?,
    val defaultTarget: Int?,        // null = sınırsız sayım
    val isPreset: Boolean,
)

data class TesbihatStep(val zikirId: Long, val target: Int?)   // target null = sınırsız

data class CounterState(
    val steps: List<TesbihatStep>,  // tek zikir = tek adımlı liste
    val stepIndex: Int = 0,
    val count: Int = 0,
    val completed: Boolean = false,
)

sealed interface CounterEvent { data object Tap; data object Undo; data object ResetStep; data object ResetAll }
sealed interface CounterEffect { data object Tick; data class StepCompleted(val stepIndex: Int); data object SequenceCompleted; data object Milestone }

data class Transition(val state: CounterState, val effect: CounterEffect?)

object CounterEngine {
    fun reduce(state: CounterState, event: CounterEvent): Transition
}
```

**Davranış**

1. `Tap`: sayı 1 artar ve `Tick` döner. Sayı hedefe ulaşırsa `StepCompleted` döner; son adım değilse bir sonraki adıma geçilir ve sayı 0 olur. Son adımsa `completed = true` olur ve `SequenceCompleted` döner. `Transition` tek efekt taşır, en güçlüsü döner: `SequenceCompleted` > `StepCompleted` > `Milestone` > `Tick`.
2. `completed` iken `Tap` yok sayılır (efekt yok). Ekranda "Tamamlandı, yeniden başla" düğmesi `ResetAll` gönderir.
3. Sınırsız adımda (`target == null`) `Tap` hiç tamamlanmaz; her 33'te bir `Milestone` döner.
4. `Undo`: sayı > 0 ise 1 azalır. Sayı 0 ve önceki adım varsa o adıma `target - 1` ile dönülür. `completed` iken son adıma `target - 1` ile dönülür. Efekt yok.
5. `ResetStep`: sayı 0 ve `completed = false` olur. `ResetAll`: ilk adım, sayı 0, `completed = false`.

**Zorunlu birim testleri**: her olay için normal durum; adım geçişi; son adımda tamamlanma; tamamlanmışken Tap; adım sınırında Undo; tamamlanmışken Undo; sınırsız sayımda 33 ve 66'da Milestone; 1.000 ardışık Tap sonrası tutarlı durum.

**Hazır içerik** (`PresetContent.kt`, tek kaynak). Varsayılan tesbihat Diyanet fetvasına göredir: ilk üç satır 33'er, ardından yüze tamamlayan Tehlil 1 kez.

| Zikir | Arapça | Okunuş | Anlam | Varsayılan hedef |
| --- | --- | --- | --- | --- |
| Sübhanallah | سُبْحَانَ اللّٰهِ | Sübhânallah | Allah'ı her türlü eksiklikten tenzih ederim | 33 |
| Elhamdülillah | اَلْحَمْدُ لِلّٰهِ | Elhamdülillâh | Hamd Allah'a mahsustur | 33 |
| Allahu Ekber | اَللّٰهُ أَكْبَرُ | Allâhü ekber | Allah en büyüktür | 33 |
| Estağfirullah | أَسْتَغْفِرُ اللّٰهَ | Estağfirullâh | Allah'tan bağışlanma dilerim | 100 |
| Kelime-i tevhid | لَا إِلٰهَ إِلَّا اللّٰهُ | Lâ ilâhe illallâh | Allah'tan başka ilâh yoktur | 100 |
| Salavat | اَللّٰهُمَّ صَلِّ عَلٰى سَيِّدِنَا مُحَمَّدٍ | Allâhümme salli alâ seyyidinâ Muhammed | Allah'ım, efendimiz Muhammed'e salat eyle | 100 |
| Tehlil | لَا إِلَهَ إِلَّا اللهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ | Lâ ilâhe illallâh vahdehû lâ şerîke leh, lehü’l-mülkü ve lehü’l-hamdü ve hüve alâ külli şey’in kadîr | Allah’tan başka ilâh yoktur; yalnız Allah vardır. O tektir, ortağı yoktur. Mülk O’nundur, hamd O’na mahsustur. O’nun gücü her şeye yeter. | 1 |

Dini içerikte tek ölçü Diyanet'tir. Metinler yayından önce Diyanet kaynaklarından kontrol edilmeli. Claude Code kullanıcı istemedikçe bu tabloya metin eklemez, değiştirmez.

**Kaynaklar**

- Tesbihat sayıları, sırası, Tehlil'in Arapçası ve anlamı: [Din İşleri Yüksek Kurulu fetvası](https://kurul.diyanet.gov.tr/tr/fetva/namazlardan-sonra-tesbihat-nasil-yapilir/0193c42d-56d7-7df9-8636-ceba3a7927e6)
- Tehlil'in okunuşu: [Bayburt Müftülüğü](https://bayburt.diyanet.gov.tr/sayfalar/contentdetail.aspx?MenuCategory=Kurumsal&contentid=274)
- İngilizce: "Subhan Allah", "Alhamdulillah", "Allahu Akbar", "La ilaha illallah" yazımları ve "There is no god but Allah" Diyanet'in İngilizce hutbelerinden. Diğer İngilizce anlamlar Diyanet'in Türkçe anlamlarının çevirisidir. Estağfirullah, Salavat ve Tehlil'in İngilizce okunuşu için Diyanet'te İngilizce karşılık bulunamadı, Arapçadan yazıya aktarıldı.

## Veri katmanı

Zikirler ve günlük toplamlar Room'da, ayarlar ve aktif sayım DataStore'da durur; kural şu: uygulama kapansa, öldürülse, telefon yeniden başlasa da sayım kaybolmaz.

**Room tabloları**

| Tablo | Alanlar | Not |
| --- | --- | --- |
| `zikirs` | id, arabic, translit\_tr, translit\_en, meaning\_tr, meaning\_en, default\_target, is\_preset, sort\_order, created\_at | Hazırlar silinemez, düzenlenemez |
| `daily_counts` | date (yyyy-MM-dd, yerel saat), zikir\_id, count | Birincil anahtar (date, zikir\_id) |

Hazır zikirler ilk açılışta `PresetContent`'ten yüklenir. DataStore'daki `contentVersion` sayesinde sonraki sürümlerde yeni hazır içerik eklenebilir.

**DataStore**

- `SettingsStore`: soundEnabled, hapticsEnabled, volumeKeysEnabled, keepScreenOn, theme (sistem/açık/koyu), beadStyleId, adsConsent (UNKNOWN / GRANTED / DENIED), adsConsentAt (rızanın anı), toursSeen (kullanım ipucu gösterilen sayfalar), welcomeSeen (ilk açılış bilgilendirmesi okundu; ayar değildir ama açılışta hazır olsun diye burada), reminderEnabled (günlük ayet ve hadis bildirimi açık mı, varsayılan false), reminderMinuteOfDay (bildirim saati gün içi dakika, varsayılan 20:00 = 1200), reminderAsked (ilk açılıştaki hatırlatma sorusu soruldu mu)
- `SessionStore`: aktif adım listesi (zikir id + hedef), stepIndex, count, completed, updatedAt

**Sayımı kaybetmeme kuralı**

1. Sayım durumu bellekte, ViewModel'dedir; ekran anında güncellenir.
2. Her `Tap` / `Undo` sonrası `SessionStore` yazımı en geç 300 ms içinde yapılır. Gecikme her dokunuşta yeniden başlamaz; yeniden başlasaydı kesintisiz hızlı sayımda hiç yazım olmaz, çökmede tüm seri kaybolurdu.
3. Günlük toplam bellekte delta olarak birikir; aynı kuralla, en geç 300 ms içinde `count = count + delta` upsert edilir. `Undo` deltayı azaltır, toplam 0'ın altına inmez.
4. Uygulama arka plana geçince (`ProcessLifecycleOwner` ON\_STOP) bekleyen yazımlar anında yapılır.
5. Açılışta oturum `SessionStore`'dan geri yüklenir.
6. Tarih her yazımda `LocalDate.now()` ile hesaplanır; gece yarısını geçen oturum yeni güne yazılır.

Tüm yazımlar `Dispatchers.IO`'da yapılır; dokunuşun ekrana ve titreşime yansıması hiçbir zaman diske yazmayı beklemez.

## Ekranlar ve deneyim

İlk kurulumda bir kez bilgilendirme ekranı çıkar; "Anladım" denince bir daha kendiliğinden çıkmaz. Sonra uygulama hep Tesbih ekranıyla açılır ve bu ekranda reklam yoktur. Tesbih ekranının üst barında iki düğme vardır: minare (müezzinlik, uygulamanın asıl amacı olduğu için menünün dışında da durur) ve tek bir açılır menü (Müezzinlik, Zikirler, Geçmiş, Ayarlar, Hakkında; simgeli ve yazılı). Alt menü yoktur, sayım ekranı sade kalır. Menü açılırken yapılan dokunuşlar sayılmaz.

| Ekran | İçerik | Reklam |
| --- | --- | --- |
| İlk açılış bilgilendirmesi | Tek ekran: tesbih, müezzinlik, "Diyanet'in resmî uygulaması değildir" notu, gizlilik ve reklam; "Anladım, başla", ardından bir kez KVKK reklam rızası ve bir kez günlük ayet ve hadis hatırlatma sorusu | Yok |
| Tesbih (başlangıç) | Boncuklar, büyük sayı, adımın Arapçası ve okunuşu, adım göstergesi (1/3), geri al, sıfırla, karartma düğmesi | Yok |
| Zikirler | En üstte "Namaz sonrası tesbihat", altında hazır ve kendi zikirlerin; ekle, düzenle, sil (hazırlar hariç) | Native kart (rızayla) |
| Müezzinlik (üst bardaki minare ikonu) | Vakit listesi, teşrik ve bayram sabahı seçenekleri; seçilen vaktin adım adım akışı (yönlendirme, Arapça, okunuş, meal, kaynak; İleri/Geri). Yarıda kalan akış açılışta kalınan adımdan sürer. Tesbihat adımındaki "Tesbihatı say" Tesbih ekranını tesbihatla sıfırdan açar (`requestSteps(..., restart = true)`); devir sürdükçe Tesbih ekranının altında "Müezzin akışına dön" görünür, tesbihat bittiyse akış sonraki adımdan sürer | Yalnız vakit listesinde native kart (rızayla); adım akışında yok |
| Geçmiş | Bugünün özeti, son 30 gün, gün başına zikir toplamları; koşullar uyunca Google Play değerlendirme penceresi | Native kart (rızayla) |
| Ayarlar | Yalnız ayarlar: ses, titreşim, ses tuşları, ekranı açık tut, tema, tesbih görünümü, günlük ayet ve hadis hatırlatması (açma/kapama ve saat seçici), yardım, reklam tercihi (rıza diyaloğunu açar), gizlilik seçenekleri | Native kart (rızayla) |
| Hakkında (menüden) | Uygulamanın amacı, müezzinlik rehberi, dini içerik ve kaynaklar (Diyanet notu + günlük ayet ve hadislerin kaynak listesi), gizlilik ve gizlilik politikası, uygulamayı değerlendir, iletişim, açık kaynak lisansları, sürüm | Yok |

**Tesbih boncukları (`TesbihBeads`)**

- Compose `Canvas` ile çizilir: dikey, hafif kavisli bir ipte görünür yaklaşık 9 boncuk; ortadaki konum vurguludur.
- Ekranın herhangi bir yerine tek dokunuş = `Tap`. Dizi bir boncuk aralığı kadar aşağı kayar (spring, yaklaşık 150 ms).
- Çoklu dokunuş kapalıdır: üç parmakla basmak tek sayımdır, ekranda parmak varken inen parmaklar sayılmaz. Yeni sayım için bütün parmakların kalkması gerekir.
- Hızlı dokunuşlarda animasyon kuyruğa girmez, doğrudan hedef konuma atlar; sayı hiçbir zaman animasyonu beklemez.
- Kaydırma tek `Tap`'tir: parmak inişi bir sayımdır, kaydırma ne kadar uzun olursa olsun dizi bir boncuk ilerler.
- Adım hedefinde dizide daha büyük, farklı biçimli ve boncuktan ayrı renkte imame görünür; renk temanın sıcak tonlarından seçilir.
- Görünüm veriyle tanımlanır: `BeadStyle(id, nameRes, baseColor, highlightColor, threadColor, imameBaseColor, imameHighlightColor)`. MVP'de 2 ücretsiz stil (kehribar, koyu ahşap); gelecekteki modeller bu yapıya eklenir.

**Geri bildirim**

- `Tick`: hafif titreşim (API 29+ `EFFECT_TICK`, altında yaklaşık 10 ms) + `SoundPool` tık sesi
- `StepCompleted` ve `Milestone`: belirgin çift titreşim + farklı ses, ekranda bir sonraki zikrin adı
- `SequenceCompleted`: uzun titreşim deseni + "Tesbihat tamamlandı" mesajı ve yeniden başla düğmesi
- Ses ve titreşim ayarlardan ayrı ayrı kapatılabilir. Ses ilk kurulumda kapalı başlar, camide ilk dokunuş duyulmasın diye; titreşim açık başlar. Efektler olayla aynı karede, ana thread'de tetiklenir.

**Ses tuşları (`VolumeKeyDispatcher`)**

- Ayar açıkken ve Tesbih ekranı görünürken Ses Açma = `Tap`, Ses Kısma = `Undo`. Müezzin akışı görünürken Ses Açma = İleri, Ses Kısma = Geri.
- `MainActivity.onKeyDown` ve `onKeyUp` olayı `VolumeKeyDispatcher`'a iletir (`dispatchKeyEvent` `ComponentActivity`'de kısıtlı API'dir). `CounterRoute` görünürken `DisposableEffect` ile kayıt olur, ekrandan çıkınca kaydı siler.
- Kayıtlı dinleyici yoksa olay sisteme bırakılır, normal ses ayarı çalışır.
- Basılı tutmada tekrarlanan olaylar (`repeatCount > 0`) sayılmaz.

**Ekranı açık tutma ve karartma**

- Müezzin akışı açıkken ekran her zaman açık kalır. Bayrağı birden çok ekran isteyebildiği için `KeepScreenOnEffect` sayaçla çalışır; geçişte kapanan ekran yeni ekranın bayrağını silmez.
- `keepScreenOn` açıkken yalnızca Tesbih ekranında `FLAG_KEEP_SCREEN_ON` uygulanır. Bayrak doğrudan pencereye yazılır; `View.keepScreenOn` durgun ekranda kalkmayabilir.
- Karartma modu: tam ekran siyah katman + pencere parlaklığı 0.01. Dokunma ve ses tuşları saymaya devam eder; çıkış 1 saniyelik uzun basmayla yapılır. Dokunuş burada son parmak kalkınca sayılır, çıkış için yapılan uzun basış sayılmaz; çoklu dokunuş burada da tek sayımdır. "Çıkmak için 1 saniye basılı tutun" uyarısı 4 saniye görünür; parlaklık uyarıyı beklemeden hemen düşer. `keepScreenOn` kapalı olsa da ekran açık kalır. Sistem çubukları gizlenmez: gizlemek Android'in "tam ekran" uyarısını açar ve ilk dokunuşu yutar.

**Dil ve erişilebilirlik**

- Varsayılan `values/` İngilizce, `values-tr/` Türkçe. Arapça metinler string kaynağı değil, `PresetContent` verisidir.
- TalkBack sayıyı ve adımı okur ("Sübhânallah, 12 / 33"); sistem yazı boyutuna uyum sağlanır.
- Müezzin ekranında Arapça satırlar TalkBack'ten gizlenir (Türkçe sesle bozuk okunur), altındaki okunuş okunur; adım değişince yeni yönlendirme kendiliğinden duyurulur.
- Arapça metinlerde Android yazı tiplerinin çizemediği karakter (Unicode 15'ten yeni, örn. U+10EFF) kullanılmaz; test bunu denetler. Âyetü'l-kürsî'de bu yüzden Namaz İlmihali'nin U+06EB yazımı kullanılır.

**Değerlendirme (Google Play In-App Review)**

- Pencere yalnız Geçmiş ekranı açılınca denenir; Tesbih ve Zikirler'de, yani ibadet sırasında hiç çıkmaz.
- Koşul (`ReviewPolicy`): son 30 günde en az 3 farklı günde sayım yapılmış olmalı ve son denemeden en az 30 gün geçmiş olmalı. Deneme tarihi `ReviewStore`'da tutulur; pencere çıkmasa da deneme sayılır.
- Google kendi kotasıyla da sınırlar; uygulama Play'den kurulmadıysa pencere hiç çıkmaz. Bu yüzden düğmeyle açılmaz.
- Hakkında'daki "Uygulamayı değerlendir" satırı pencere yerine Google Play sayfasını açar; her zaman çalışır.

**Kullanım ipuçları** (`core/ui/components/TourOverlay.kt`, `TourHost`): Her sayfanın ipucu o sayfaya ilk girişte bir kez çıkar; hepsi baştan anlatılmaz (Tesbih 4 adım, Zikirler 2, Müezzinlik vakit listesi 2, müezzin akışı 2, Geçmiş 2). Ekran kararır, anlatılan öğe nabız gibi atan bir çerçeveyle vurgulanır, yanında emojili kısa kart (İleri, son adımda Anladım) durur; "Geç" düğmesi yoktur. Katman, kart düğmesine inen dokunuşa karışmaz: gerçek parmağın küçük kaymasını tüketirse düğme tıklamayı iptal eder (Kasım 2026 kapalı testte "İleri'ye on kez basınca ilerliyor" hatası buydu). Katman açıkken alttaki sayfa dokunuş almaz, okurken sayım olmaz; geri tuşu ipucunu bitirir. Görülenler `toursSeen`te; Ayarlar > Yardım > "Kullanım ipuçlarını yeniden göster" hepsini sıfırlar. Öğeler `Modifier.tourTarget(key)` ile işaretlenir; `TourHost` dışında etkisizdir.

**Günlük ayet ve hadis bildirimi** (`core/domain/reminder/`, `core/content/DailyVerses.kt`, `core/reminder/`): İsteğe bağlı olarak günde bir kez, kullanıcının seçtiği saatte (varsayılan 20:00) kısa bir ayet ya da hadis bildirimi gösterir. Metin tarihe göre belirlenimli sabit karıştırmayla seçilir (`VersePicker`), liste bitince başa döner; başlıkta kısa kaynak etiketi, içerikte sadeleştirilmiş metin (`BigTextStyle`) yer alır, dokununca `MainActivity` açılır. Ayetler Elmalılı Hamdi Yazır'ın Hak Dini Kur'an Dili mealinden (Diyanet İşleri Riyaseti, 1935–1939), hadisler Babanzâde Ahmed Naim'in Tecrîd-i Sarîh Tercemesi'nden (Diyanet) sadeleştirilmiştir; tam kaynak listesi Hakkında'da okunabilir. İlk açılışta reklam rızası bittikten sonra bir kez sorulur ("Evet, hatırlat" / "Hayır, teşekkürler", eşit ağırlıkta; kapatmak hayır sayılır), ibadet sırasında hiç sorulmaz. Ayarlar > Hatırlatma'dan açılıp kapatılır ve saat Material 3 `TimePicker` ile değiştirilir. Yalnız `POST_NOTIFICATIONS` (Android 13+) ve `RECEIVE_BOOT_COMPLETED` izinleri kullanılır; `SCHEDULE_EXACT_ALARM` ya da `USE_EXACT_ALARM` kullanılmaz (`AlarmManager.setWindow`, 10 dakikalık pencere — en fazla ~10 dakika gecikme). Yeniden başlatma, saat/saat dilimi değişimi, güncelleme ve uygulama açılışında (`TesbihApp`) kurulum tazelenir; internet ya da veri toplama yoktur.

**Diyanet'in adı**: Yalnız kaynak olarak geçer (adımların altındaki kaynak satırları, Hakkında, mağaza metni). İlk açılışta ve Hakkında'da "Bu uygulama Diyanet İşleri Başkanlığı'nın resmî uygulaması değildir; dini içerik Diyanet yayınları esas alınarak hazırlanmıştır" yazar. Diyanet logosu kullanılmaz.

## Reklam

Uygulama ücretsizdir ve hayır için yapılır; satın alma yoktur. Tek gelir, liste ekranlarındaki küçük AdMob native reklam kartlarıdır. 13 Kasım 2026'da kullanıcı reklamları açıp kapatan anahtarı kaldırttı ve reklamı Zikirler ile Müezzinlik vakit listesine de genişletti.

**Nerede**

- Zikirler: hazır zikirlerden sonra bir kart; "Zikirlerim" 5 veya daha fazla satırsa ikinci kart (`ZikirsAdSlots`).
- Müezzinlik: yalnız vakit listesinde, seçeneklerin altında bir kart. Adım adım akış ekranında reklam yoktur.
- Geçmiş: "Bugün" kartından sonra bir kart, sonra her 5 günde bir; en fazla 3 (`HistoryAdSlots`).
- Ayarlar: listenin sonunda, düğmelerden 24dp uzakta tek kart.
- Tesbih sayacı, müezzin adım akışı, Hakkında ve ilk açılışta reklam kodu hiç çalışmaz. Tam ekran (interstitial) reklam yoktur.
- Kartlar küçüktür (yaklaşık 72dp) ve "Reklam" etiketlidir; AdChoices simgesini SDK çizer. Video için MediaView yoktur; AdMob konsolunda native birim yalnız görsel reklama ayarlanır.

**Rıza (KVKK)**

- İlk açılışta "Anladım, başla"dan sonra bir kez KVKK diyaloğu çıkar (`core/ui/components/AdsConsentDialog`): aydınlatma ve açık rıza ayrı başlıktadır (İlke Kararı 2026/347), kabul ve ret eşit ağırlıktadır. Kabulde `adsConsent = GRANTED` ve `adsConsentAt` saklanır, aynı adımda UMP çalışır (AEA'da form gerekiyorsa orada çıkar), sonra sayaca geçilir. Retle `DENIED` saklanır, reklam SDK'sı hiç başlamaz, her özellik çalışır. Diyaloğu kapatmak cevap sayılmaz.
- Ayarlar'daki "Reklam tercihi" satırı aynı diyaloğu açar; rıza verilir ya da geri alınır (ret kaydı siler).
- Rıza diyaloğu ve UMP formu Zikirler ve Müezzinlik'te hiç açılmaz; gerekirse yalnız Geçmiş ve Ayarlar'da. Rıza yoksa reklam yuvası hiç çizilmez, istek yapılmaz.
- Reklam isteği her zaman `npa=1` ile kişiselleştirilmemiş gider: dini bir uygulamanın kullanımı inancı belli edebilir (KVKK md. 6).
- Veri sorumlusu metinlerde "Virata" (geliştiricinin Google Play'deki adı, şirket değil) ve virata.software@gmail.com olarak geçer; geliştirici adının görünmesini istemiyor. KVKK md. 10 gerçek kişi için kimlik ister; bu bilinen ve kullanıcıya söylenmiş bir risktir.

**Kimlikler**

- Debug'da yalnız Google'ın test kimlikleri kullanılır (native test birimi `ca-app-pub-3940256099942544/2247696110`). Gerçek App ID ve native birim ID'si `local.properties`'ten (`admob.appId`, `admob.nativeUnitId`) okunup yalnız release'e manifest placeholder / `BuildConfig` ile verilir; repoya girmez. Anahtarlar yoksa release de test kimlikleriyle derlenir, yayından önce mutlaka girilmeli.
- AB onay formunu denemek için `local.properties`'e `ump.testDeviceHash=<logcat'teki cihaz kimliği>` eklenir; yalnız debug'da etkilidir, denemeden sonra silinir.
- Kendi gerçek reklamına tıklamak AdMob hesabını riske atar; geliştirmede her zaman test ID.

**Kod dışında**: AdMob konsolunda kumar, alkol ve flört gibi hassas kategorileri engelle. Uygulama "çocuklara yönelik değil" olarak işaretlenir. Gizlilik politikası Google Sites'ta durur; app-ads.txt orada barındırılamaz (`docs/google-sites-kurulum.md`).

## Uygulama fazları

Claude Code her seferinde tek faz uygular; her faz derlenen, çalışan bir uygulamayla biter ve kabul ölçütü sağlanmadan sonraki faza geçilmez.

1. **İskelet**: version catalog'a bağımlılıklar (Navigation Compose, Room + KSP, DataStore, lifecycle-viewmodel-compose, lifecycle-process), tema, `TesbihApp`, `AppContainer`, `AppNavHost` ve 4 boş ekran.
    - Kabul: uygulama açılır, dört ekran arasında gidip gelinir.
2. **Domain ve motor**: modeller, `CounterEngine`, `PresetContent`, birim testleri.
    - Kabul: "Sayaç motoru" bölümündeki tüm testler geçer.
3. **Sade sayaç ekranı**: büyük sayı, tam ekran dokunma, geri al, sıfırla, titreşim, ses, `SessionStore` kalıcılığı (henüz boncuk yok).
    - Kabul: sayarken uygulama görev yöneticisinden kapatılıp açılınca sayı ve adım aynıdır.
4. **Boncuk animasyonu**: `TesbihBeads`, sürükleme, imame, `BeadStyle`.
    - Kabul: saniyede 8 dokunuşta sayı ve boncuk konumu tutarlı, belirgin takılma yok.
5. **Zikirler**: Room, hazır içerik yükleme, liste, ekle/düzenle/sil, seçilen zikri veya tesbihatı sayaçta açma.
    - Kabul: tesbihat 33-33-33-1 adımlarıyla baştan sona çalışır; kendi zikrim kaydedilip sayılır.
6. **Geçmiş**: `daily_counts`, gecikmeli yazım, son 30 gün ekranı.
    - Kabul: sayılanlar Geçmiş'te doğru toplamla görünür; Undo toplamı düşürür.
7. **Ayarlar ve girdi**: `SettingsStore`, ses tuşları, ekranı açık tut, karartma modu, tema.
    - Kabul: her ayar uygulama yeniden açılınca korunur; ayar kapalıyken ses tuşları sesi değiştirir.
8. **Reklam**: UMP ve AdMob banner (test ID'leri), gerçek `AdMobAdsController`.
    - Kabul: banner yalnız Geçmiş ve Ayarlar'da görünür; Tesbih ve Zikirler ekranında hiç reklam isteği yapılmaz.
9. **Satın alma kaldırıldı**: Uygulama ücretsizdir, hayır için yapılıyor. Play Billing ve `remove_ads` yoktur, `core/billing` silindi.
    - Kabul: kodda ve manifestte satın alma kütüphanesi ya da izni yoktur.
10. **Yayın hazırlığı**: uygulama ikonu, release build type, R8 ve keep kuralları, sürüm kodu, gizlilik politikası metni taslağı.
    - Kabul: `./gradlew bundleRelease` imzasız da olsa hatasız tamamlanır; release APK'da sayım ve reklam çalışır.

**v2: Müezzinlik Modu** (`dev` dalı; plan ve kararlar Faz 11 öncesinde kullanıcıyla netleşti)

11. **Domain ve motor**: `PrayerFlow`, `MuezzinStep`, `Recitation`, koşullu adımlar, `MuezzinEngine`.
12. **İçerik**: `MuezzinContent`, `MuezzinFlows` (8 vakit), `docs/muezzin-icerik-kaynaklari.md`; sıraları İlmihal'e göre denetleyen testler.
13. **Ekranlar**: vakit listesi, adım ekranı, minare ikonu, `MuezzinSessionStore` ile kalıcılık.
14. **Tesbih entegrasyonu**: tesbihat Tesbih ekranına sıfırdan devredilir, "Müezzin akışına dön"; ses tuşlarıyla İleri/Geri.
15. **Cila**: Arapça çizim (U+06EB), TalkBack, yatay ekran, boncuk taşması, mağaza metni (`docs/store/magaza-metni.md`).
16. **Menü, Hakkında ve ilk açılış**: dört ikon tek açılır menüde (minare dışarıda da durur), Hakkında sayfası Ayarlar'dan ayrıldı, ilk kurulumda bir kez bilgilendirme, Diyanet notu.

## Claude Code çalışma kuralları

Bu bölüm Claude Code'a doğrudan talimattır; dosya proje kökünde `CLAUDE.md` olarak durduğu için her oturumda okunur.

- Her seferinde yalnızca istenen fazı uygula. Faz sonunda `./gradlew assembleDebug` ve `./gradlew test` geçmeli; ardından kısa bir özet ver ve dur.
- Tesbih sayacına ve müezzin adım akışına reklam koyma; hiçbir ekranda reklamla ilgili kesinti (pencere, tam ekran reklam) olmasın.
- Bu dokümanda olmayan bir kütüphane ekleme; gerekiyorsa önce sor.
- Bağımlılıkları yalnızca `gradle/libs.versions.toml` üzerinden ekle. Emin olmadığın bir sürümü uydurma, sor.
- `core/domain` ve `core/content` içinde `android.*` veya `androidx.*` import'u olmaz.
- Composable'larda iş mantığı yok: composable olay gönderir, ViewModel motor ve repository'leri çağırır.
- Kullanıcıya görünen her metin `strings.xml`'de (`values/` İngilizce, `values-tr/` Türkçe). Dini metinler ve müezzin akışlarının yönlendirmeleri yalnızca `core/content` içinde durur (`PresetContent`, `MuezzinContent`, `MuezzinFlows`) ve yalnız Türkçedir; kullanıcı istemedikçe yeni dini metin ekleme, mevcutları değiştirme. Her müezzin metninin kaynağı `docs/muezzin-icerik-kaynaklari.md`'de yazılıdır; uzun mealler telifli olduğundan koda konmaz, kaynağı gösterilir.
- Dini konularda (metin, sayı, sıra, hüküm) tek ölçü Diyanet'tir: Din İşleri Yüksek Kurulu, Diyanet yayınları ve müftülükler. Başka kaynağa dayanma; Diyanet'te karşılığı yoksa sor.
- Gerçek AdMob ID'leri, keystore ve imzalama bilgileri koda veya repoya girmez.
- Hataları yutma; Room, DataStore ve AdMob hatalarını `Log` ile kaydet.
- Her faz ayrı commit: `faz-3: sade sayaç ekranı` biçiminde.
- **Commit'lere asla kendini ekleme.** Commit mesajlarına ve PR açıklamalarına `Co-Authored-By: Claude ...` satırı, "Generated with Claude Code" ibaresi ya da başka bir Claude/Anthropic atfı yazma. Commit'lerin tek yazarı git config'deki kullanıcıdır.
- Bu dokümanla çelişen ya da belirsiz bir durumda tahmin etme, sor.

**Commit atfını kapatma (Faz 1'de kurulur).** Yukarıdaki kural tek başına yetmeyebilir; Claude Code atfı varsayılan olarak ekler. Bu yüzden iki katman daha kurulur.

1. Proje kökünde `.claude/settings.json`:

```json
{
  "attribution": {
    "commit": "",
    "pr": ""
  }
}
```

2. Garanti için `.git/hooks/commit-msg` kancası; hangi yoldan gelirse gelsin atıf satırlarını commit mesajından siler:

```sh
#!/bin/sh
sed -i \
  -e '/^Co-[Aa]uthored-[Bb]y:.*[Cc]laude/d' \
  -e '/noreply@anthropic\.com/d' \
  -e '/[Gg]enerated with.*Claude Code/d' \
  "$1"
```

## Geleceğe hazırlık

Müezzin modu, saat uygulaması ve yeni tesbih modelleri için MVP'de ek kod yazılmaz; yalnızca üç kural korunur: dini metinler tek yerde, sayma mantığı Android'den bağımsız, boncuk görünümü veri olarak.

| Gelecek özellik | Nasıl eklenir | MVP'de bunun için yapılan |
| --- | --- | --- |
| Müezzin modu | v2'de yapıldı (Faz 11–15, `dev` dalı): `feature/muezzin` paketi kullanıcıyı seçtiği vakitte adım adım götürür; her adımda yönlendirme, Arapça, okunuş ve meal görünür. Akışlar `MuezzinFlows`'ta, sıraları ve kaynakları `docs/muezzin-icerik-kaynaklari.md`'de. Tesbihat adımı Tesbih sayacına devredilir. Vakti kullanıcı seçer; otomatik namaz vakti yok. | Dini metinler `core/content`'te; ekranı açık tutma mantığı `core`'da |
| Wear OS saat uygulaması | `core/domain` ve `core/content` ayrı bir `:core` modülüne taşınır; yeni `:wear` modülü (Compose for Wear OS) aynı `CounterEngine`'i kullanır. Telefonla eşitleme ayrı bir iş. | `core/domain`'de Android import'u yok |
| Yeni tesbih modelleri | Modeller `BeadStyles` listesine eklenir. Uygulama ücretsiz kaldığı için satın alma yoktur; modeller reklamla alınır (ödüllü reklam, yalnız ibadet dışı ekranlarda). Ayrıntı modeller eklenirken netleşir. | Boncuk görünümü `BeadStyle` verisi |
| Hilt'e geçiş | Modül sayısı üçü geçince `AppContainer` Hilt modüllerine bölünür. | Tüm bağımlılıklar tek `AppContainer`'da |

## Yayın öncesi kontrol listesi

Bunlar kod dışı işlerdir ve senin yapman gerekir; hedef, Ramazan'dan önce sıralama toplamak için Jan 15, 2027 tarihinde yayında olmak.

- [x] Paket adı kesinleşti: `com.virata.hasbele` (Play'de sonradan değiştirilemez)
- [ ] Hazır zikir metinleri Diyanet kaynaklarından kontrol edildi
- [ ] Müezzin metinleri (özellikle elle yazılan Arapçalar) bir hoca ya da müftülükçe kontrol edildi (`docs/muezzin-icerik-kaynaklari.md`)
- [ ] Günlük ayet/hadis sadeleştirmeleri bir hocaya kontrol ettirildi
- [ ] Diyanet'in uzun meallerini (örn. Kur'an Yolu meali, İlmihal'deki dua anlamları) uygulamaya koymak istersen Dini Yayınlar Dairesi'nden yazılı izin alındı. Şu anki içerik izin gerektirmez: Arapça metinler ve resmî genelgeler telife konu değil, uzun mealler konmadı, yalnız kaynakları gösteriliyor. Diyanet'in adı yalnız kaynak olarak geçer, resmî uygulama izlenimi verilmez
- [ ] AdMob: gerçek ID'ler yalnız release derlemesinde; hassas kategoriler engellendi
- [ ] UMP onay formu AB bölgesi simülasyonuyla (debug geography) test edildi
- [ ] Play'de "Web sitesi" `https://furkanbariss.github.io`; oradaki app-ads.txt aynı AdMob hesabı için zaten yayında (Google Sites olmaz; bkz. `docs/google-sites-kurulum.md`)
- [ ] `docs/gizlilik-politikasi.md` herkese açık bir adreste (`furkanbariss.github.io/hasbele/privacy.html` ya da Google Sites) yayında (PDF olmaz); adres Play Console'a girildi. Metin değişirse uygulamadaki `privacy_policy_text` de değişir
- [ ] Data safety formu reklam SDK'sının topladığı verilere göre dolduruldu (`docs/play-data-safety.md`)
- [ ] Hedef kitle: çocuklara yönelik değil; içerik derecelendirme anketi tamamlandı
- [ ] Kapalı test: 13 Kasım 2023'ten sonra açılmış kişisel hesapta en az 12 kullanıcıyla 14 gün; çökme ve sayım kaybı kontrol edildi
- [ ] İmzalı AAB Android Studio'dan üretildi (Build > Generate Signed App Bundle); anahtar repoya girmedi
- [ ] Mağaza sayfası Türkçe ve İngilizce; açıklamada "tesbih", "zikirmatik", "tasbih", "dhikr" geçiyor; ekran görüntüleri hazır
