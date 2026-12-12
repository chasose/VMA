# DESIGN – Pitný režim, verzia 1

Návrh riešenia pre [SPEC.md](SPEC.md). Dokument je určený pre agenta, ktorý podľa neho appku naprogramuje, a pre človeka, ktorý výsledok kontroluje. Ak si DESIGN a SPEC v niečom odporujú, platí SPEC a rozpor treba opraviť v tomto dokumente.

## 1. Cieľ a rozsah

Android aplikácia s tromi obrazovkami (Dnes, História, Nastavenia), lokálnou databázou záznamov o pití, nastaveniami v DataStore a pripomienkami cez WorkManager. Rozsah sú presne funkcie zo SPEC: 1.1 až 1.5, 2.1 až 2.4, 3.1 a 4.1 až 4.3. Čo je mimo rozsahu, uvádza SPEC v časti „Mimo rozsahu“.

## 2. Rozhodnutia

| # | Rozhodnutie |
|---|---|
| D1 | Jedna aktivita (`MainActivity`) a navigácia medzi tromi obrazovkami cez spodnú lištu (Navigation Compose). Tri rovnocenné obrazovky sú v spodnej lište dostupné na jedno klepnutie. |
| D2 | Záznamy o pití sú v Room, nastavenia (cieľ, pripomienky) v DataStore Preferences. Žiadny server, žiadne povolenie `INTERNET`. Manifest má `android:allowBackup="false"`, aby Android dáta nezálohoval do cloudu. Záznamy treba filtrovať podľa času, na to je databáza vhodnejšia ako súbor. Dve nastavenia by v databáze zbytočne potrebovali vlastnú tabuľku. |
| D3 | Všetka logika, ktorá počíta (súčty, percentá, história, časy pripomienok, formáty textov), je v balíku `domain` bez závislosti od Androidu a od Room, aby sa dala testovať obyčajnými JUnit testami. Doména pracuje s vlastnou triedou `Drink`, repozitár na ňu prevádza entitu `DrinkEntry`. |
| D4 | Čas sa nikde nečíta priamo zo systému. Všade sa používa `java.time.Clock` z `AppContainer`, testy ho nahradia vlastnými hodinami. Produkčné hodiny pri každom čítaní berú aktuálne časové pásmo telefónu (`ZoneId.systemDefault()`), nie pásmo zapamätané pri štarte. `Clock.systemDefaultZone()` preto nestačí. |
| D5 | Pripomienky plánuje WorkManager ako jednorazovú úlohu na najbližší čas pripomienky. Úloha po dobehnutí naplánuje ďalšiu. Presné budíky (`SCHEDULE_EXACT_ALARM`) sa nepoužívajú, lebo vyžadujú špeciálne povolenie. |
| D6 | Závislosti sa vytvárajú ručne v `AppContainer`, bez Hiltu a Koinu. Tried je málo a knižnica na vkladanie závislostí by pridala ďalšie generovanie kódu a ďalšie verzie. |
| D7 | Automatické testy bežia na JVM cez Robolectric, vrátane testov obrazoviek v Compose. Emulátor sa používa iba na ručnú kontrolu v časti 9.3. Agent tak vie spustiť všetky automatické testy bez emulátora. |
| D8 | Vibrácia je za rozhraním `Haptics`, aby test vedel overiť, koľkokrát appka zavibrovala. |
| D9 | WorkManager sa inicializuje na požiadanie: manifest odstráni `androidx.work.WorkManagerInitializer` (`tools:node="remove"`) a `PitnyRezimApp` implementuje `Configuration.Provider`. Testy vďaka tomu môžu pred prvým použitím zavolať `WorkManagerTestInitHelper.initializeTestWorkManager`. |
| D10 | Ikony sú vlastné vektorové súbory v `res/drawable`, bez knižnice ikon: `ic_water_drop` (Dnes a malá ikona notifikácie), `ic_history`, `ic_settings`, `ic_add` (aj akcia „+250 ml“ v pripomienke), `ic_remove`. |
| D11 | Graf v Histórii je poskladaný z obyčajných prvkov Compose (`Row` so stĺpcami z `Box`), nie z knižnice grafov ani z `Canvas`. Netreba novú knižnicu, každý stĺpec má vlastný popis pre čítačku obrazovky a test vie zmerať jeho výšku. |
| D12 | Tlačidlo „+250 ml“ v pripomienke posiela broadcast na `AddWaterReceiver` v procese appky, aktivita sa neotvára. Receiver použije `goAsync()` a zápis urobí na pozadí cez `QuickAdd` z `AppContainer`. |

## 3. Prostredie a verzie

Verzie sú pevné. Agent nesmie meniť verziu ani pridať knižnicu, ktorá tu nie je.

| Čo | Verzia |
|---|---|
| JDK | 25 (JetBrains Runtime z Android Studia 2026.2.3), kód sa prekladá pre Java 17 |
| Gradle (wrapper) | 9.6.0 |
| Android Gradle Plugin | 9.5.3 (Kotlin je zabudovaný v AGP, plugin `org.jetbrains.kotlin.android` sa nepoužíva) |
| Kotlin (`org.jetbrains.kotlin:kotlin-gradle-plugin` a plugin `org.jetbrains.kotlin.plugin.compose`) | 2.4.21 |
| KSP (`com.google.devtools.ksp`) | 2.3.14 |
| compileSdk, targetSdk, minSdk | 37.2, 36, 26. Knižnice z tohto zoznamu vyžadujú compileSdk aspoň 37.1. V Gradle: `compileSdk { version = release(37) { minorApiLevel = 2 } }`. |
| Compose BOM | 2026.11.01: `androidx.compose.ui:ui`, `androidx.compose.material3:material3`, testovacie `androidx.compose.ui:ui-test-junit4` a `debugImplementation androidx.compose.ui:ui-test-manifest` |
| androidx.core:core-ktx | 1.19.1 |
| androidx.activity:activity-compose | 1.13.0 |
| androidx.lifecycle (viewmodel-compose, runtime-compose) | 2.11.1 |
| androidx.navigation:navigation-compose | 2.10.2 |
| androidx.room (runtime, ktx, compiler) | 2.8.5 |
| androidx.datastore:datastore-preferences | 1.3.0 |
| androidx.work (work-runtime-ktx, work-testing) | 2.12.0 |
| junit:junit | 4.13.2 |
| org.robolectric:robolectric | 4.18.1 (testy bežia na SDK 36) |
| androidx.test:core, androidx.test.ext:junit | 1.7.0, 1.3.0 |
| kotlinx-coroutines-test | 1.11.0 |

Verzie sú v `gradle/libs.versions.toml`. Balík a `applicationId` sú `sk.vma.pitnyrezim`.

Kotlin je zabudovaný v AGP, ktoré má predvolene staršiu verziu. Na verziu 2.4.21 sa zdvihne tak, ako to opisuje dokumentácia AGP: koreňový `build.gradle.kts` má v bloku `buildscript` závislosť `classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")` a v bloku `plugins` plugin `org.jetbrains.kotlin.plugin.compose` verzie 2.4.21 s `apply false`. Modul `app` používa pluginy `com.android.application`, `org.jetbrains.kotlin.plugin.compose` a `com.google.devtools.ksp`. V `app/build.gradle.kts` je `testOptions.unitTests.isIncludeAndroidResources = true` a `buildFeatures { compose = true; buildConfig = true }`.

V koreni repozitára je `.gitattributes` s riadkami `gradlew text eol=lf` a `*.bat text eol=crlf`, aby `gradlew` fungoval v Git Bash aj po klonovaní na Windows.

## 4. Dátový model

### 4.1 Tabuľka `drink_entry` (Room)

| Stĺpec | Typ | Popis |
|---|---|---|
| `id` | Long, primárny kľúč, autoincrement | |
| `amountMl` | Int | 50 až 1 000 (tlačidlá dávajú 250 a 500) |
| `createdAt` | Long | Čas pridania v milisekundách od 1. 1. 1970 (UTC), z `Clock` |

Index na `createdAt`. Databáza sa volá `pitny_rezim.db`, verzia 1, bez exportu schémy. Vlastné množstvo (krok 9) schému nemení, iba rozširuje povolené hodnoty, preto netreba migráciu.

### 4.2 Nastavenia (DataStore, súbor `settings`)

| Kľúč | Typ | Predvolená hodnota |
|---|---|---|
| `daily_goal_ml` | Int | 2000 |
| `reminders_enabled` | Boolean | true |

Ak je súbor `settings` poškodený, DataStore ho nahradí predvolenými hodnotami (`ReplaceFileCorruptionHandler { emptyPreferences() }`). Poškodený súbor tak appku pri štarte nezhodí. Iné hodnoty, než aké povoľuje C1, do súboru nezapíše nikto okrem appky, preto sa pri čítaní nekontrolujú. DataStore vytvára iba `AppContainer.settingsDataStore`, produkcia aj `TestApp`.

## 5. Pravidlá

Pravidlá sú číslované a testy sa na ne odvolávajú. „Deň“ znamená kalendárny deň v časovom pásme z `Clock`.

**Výpočty (V)**
- **V1** Deň začína o 00:00:00.000 a končí tesne pred 00:00 nasledujúceho dňa. Záznam patrí do dňa podľa `createdAt` prepočítaného do časového pásma hodín. Deň nemusí mať 24 hodín: 25. 10. 2026 má v `Europe/Bratislava` 25 hodín a pitie o 23:30 v ten deň patrí ešte do 25. 10.
- **V2** Súčet dňa je súčet `amountMl` všetkých záznamov toho dňa.
- **V3** Percento = súčet × 100 / cieľ, celočíselné delenie (zaokrúhlenie nadol). Môže byť nad 100.
- **V4** Ukazovateľ priebehu = súčet / cieľ, najviac 1,0.
- **V5** Cieľ je splnený, keď súčet ≥ cieľ.
- **V6** Vibrácia nastane iba pri pridaní vody, a to vtedy, keď súčet pred pridaním < cieľ a súčet po pridaní ≥ cieľ. Trvá 300 ms (`VibrationEffect.createOneShot(300, DEFAULT_AMPLITUDE)`). `TodayViewModel.add` vykonáva pridania postupne cez `Mutex` a súčet pred pridaním číta z databázy, takže ani rýchle dvojité klepnutie nezavibruje dvakrát.
- **V7** „Vrátiť posledný“ zmaže dnešný záznam s najväčším `createdAt`, pri zhode ten s väčším `id`. Bez dnešného záznamu je tlačidlo neaktívne. Rozhoduje čas, nie poradie vloženia: po zázname 500 ml o 9:00 a zázname 250 ml s časom 8:00 (hodiny v telefóne posunuté späť) sa zmaže 500 ml z 9:00.
- **V8** Pridať sa dá celé číslo od 50 do 1 000 ml (`HydrationRules.isValidAmount`). Tlačidlá dávajú 250 a 500 ml, pripomienka 250 ml. Iná hodnota v `DrinkRepository.add` vyhodí `IllegalArgumentException`. Príklady: 50, 330 a 1 000 sú platné, 0, 49, 1 001 a -250 nie.
- **V9** Obrazovky Dnes a História kontrolujú dátum a časové pásmo hodín každých 60 sekúnd a hneď po návrate do popredia. Keď sa zmení dátum alebo pásmo, súčty sa prepočítajú. `currentDateFlow` vydá dátum hneď pri začatí zberu a potom pri každej zmene dátumu alebo `clock.zone`. Pri zmene pásma môže vydať rovnaký dátum znova, čo ViewModel berie ako pokyn prepočítať. ViewModely zdieľajú stav cez `SharingStarted.WhileSubscribed()` (bez oneskorenia) a obrazovky ho zbierajú cez `collectAsStateWithLifecycle()`. Keď appka zmizne z obrazovky (aj pri zamknutí telefónu), zber hneď skončí a na pozadí nič netiká. Po návrate sa zber spustí znova a `currentDateFlow` hneď vydá aktuálny dátum, takže po odomknutí po polnoci je súčet hneď nový. Dátum sa počíta cez `clock.instant().atZone(clock.zone).toLocalDate()` alebo `LocalDate.now(clock)`, lebo `LocalDate.ofInstant` je až od API 34.
- **V10** Text z poľa „Množstvo v ml“ sa prevedie cez `HydrationRules.parseCustomAmount`: všetky medzery sa odstránia (aj medzi číslicami), potom smú ostať iba znaky `0` až `9` (nie `isDigit`, ten prijme aj číslice iných písiem), číslo sa prevedie cez `toIntOrNull` a musí spĺňať V8. Inak je výsledok `null`. Príklady: „330“ dáva 330, „ 50 “ dáva 50, „0330“ dáva 330, „1 000“ dáva 1 000. Prázdny text, „49“, „1001“, „abc“, „3,5“, „-100“ a „99999999999“ (pretečenie) dávajú `null`. Pri `null` je „Pridať“ neaktívne. Text „Zadaj číslo od 50 do 1 000.“ sa ukáže iba pri neprázdnom poli.

**Cieľ (C)**
- **C1** Cieľ je od 1 000 do 4 000 ml a je násobkom 250. Predvolený je 2 000 ml. Neplatné sú napríklad 750 (pod hranicou), 900 a 1 100 (nie sú násobkom 250) a 4 250 (nad hranicou).
- **C2** Mínus a plus menia cieľ o 250 ml. Mínus je neaktívne pri 1 000 ml, plus pri 4 000 ml. Každé klepnutie sa počíta: `SettingsViewModel` vykonáva zmeny cieľa postupne cez `Mutex` a novú hodnotu počíta z uloženej hodnoty, takže dve rýchle klepnutia na plus pri 2 000 ml dajú 2 500 ml.
- **C3** `SettingsRepository.setDailyGoalMl` s neplatnou hodnotou vyhodí `IllegalArgumentException`.

**História (H)**
- **H1** História má vždy 7 riadkov: dnes a 6 predošlých dní, najnovší prvý. Deň bez záznamu má súčet 0.
- **H2** Riadok má označenie „Splnené“, keď súčet dňa ≥ aktuálny cieľ.
- **H3** Názov riadku: dnešný deň „Dnes“, predošlý „Včera“, ostatné skratka dňa a dátum podľa F3.

**Graf (G)**
- **G1** Graf má 7 stĺpcov pre tie isté dni ako História (H1), ale najstarší je vľavo a dnes vpravo. Pod stĺpcom je skratka dňa podľa F5.
- **G2** Vrch grafu je väčšie z dvoch čísel: aktuálny cieľ a najväčší súčet dňa v grafe. Príklady: cieľ 2 000 a najväčší deň 1 500 dávajú 2 000, cieľ 2 000 a najväčší deň 3 000 dávajú 3 000.
- **G3** Výška výplne stĺpca je súčet dňa / vrch grafu, výška čiary cieľa je cieľ / vrch grafu, vždy 0 až 1. Príklady pri vrchu 2 000: 1 500 dáva 0,75 a 0 dáva 0. Pri vrchu 3 000: 3 000 dáva 1 a cieľ 2 000 dáva 0,667 (tolerancia 0,001).
- **G4** Kresliaca plocha grafu je 160 dp vysoká a má `testTag = "history_chart"`. Popisy dní sú pod ňou, mimo nej. Výplň stĺpca dňa so splneným cieľom (H2) má farbu `colorScheme.primary`, ostatné `colorScheme.primary` s priehľadnosťou 0,35. Čiara cieľa (`testTag = "chart_goal_line"`) je 2 dp hrubá, má farbu `colorScheme.onSurfaceVariant` a je nad stĺpcami. Jej horný okraj je vo výške cieľ / vrch × 160 dp nad spodkom plochy a čiara ide odtiaľ 2 dp nadol, takže pri cieli na vrchu je celá v ploche.
- **G5** Každý deň má v grafe stĺpec na celú výšku plochy (160 dp, `testTag = "chart_day"`) s popisom pre čítačku podľa F6. V ňom je pri spodku farebná výplň (`testTag = "chart_bar"`) s výškou podľa G3. Popis je na celom stĺpci, nie na výplni, lebo prvok s nulovou výškou čítačka vynechá. Výplň dňa s 0 ml má výšku 0 a v strome prvkov ostáva.

**Pripomienky (P)**
- **P1** Časy pripomienok sú 10:00, 12:00, 14:00, 16:00, 18:00 a 20:00 miestneho času.
- **P2** Najbližší čas je prvý čas z P1, ktorý je ostro po aktuálnom čase. Po 20:00 je to 10:00 nasledujúceho dňa. Príklady: 9:30 dáva 10:00, 10:00 dáva 12:00, 20:00 dáva 10:00 ďalší deň, 0:30 dáva 10:00 v ten istý deň.
- **P3** Oneskorenie úlohy sa počíta cez `ZonedDateTime` v časovom pásme hodín, aby bolo správne aj pri zmene letného času.
- **P4** Úloha má jedinečný názov `reminder`. Pri štarte appky a pri zapnutí prepínača sa plánuje s `ExistingWorkPolicy.KEEP`. Z bežiacej úlohy sa ďalšia plánuje s `ExistingWorkPolicy.APPEND_OR_REPLACE`, aby nezrušila samu seba. Bežiaca úloha ďalšiu naplánuje iba vtedy, ak v reťazci `reminder` ešte nečaká iná úloha (stav `ENQUEUED` alebo `BLOCKED`). Keď Android úlohu spustí znova po tom, ako už ďalšiu naplánovala, druhý reťazec nevznikne.
- **P5** Keď úloha dobehne: ak sú pripomienky vypnuté, neurobí nič a ďalšiu nenaplánuje. Inak notifikáciu zobrazí iba vtedy, keď dnešný súčet < cieľ a úloha beží najneskôr 60 minút po niektorom čase z P1 (napríklad 20:00 až 21:00), a potom vždy naplánuje ďalšiu. Beh odložený Androidom ďalej (napríklad z 20:00 na 0:40) nič nezobrazí, iba naplánuje ďalší čas. Cieľ sa vždy číta z nastavení.
- **P6** Vypnutie prepínača zruší úlohu `reminder` (`cancelUniqueWork`).
- **P7** Notifikácia má ID 1001 (nová nahradí starú), kanál `reminders` s názvom „Pripomienky pitia“ a predvolenou dôležitosťou, malú ikonu `ic_water_drop`, nadpis „Čas napiť sa“, text podľa F4, `setAutoCancel(true)` a po klepnutí otvorí `MainActivity` na obrazovke Dnes.
- **P8** Na Androide 13+ sa pri každom spustení `MainActivity` vypýta povolenie `POST_NOTIFICATIONS`, ak ho appka nemá. Spustenie znamená nové vytvorenie aktivity (`savedInstanceState == null`), nie jej obnovenie po otočení telefónu, aby otočenie nevyvolalo dialóg znova. Systém po dvoch odmietnutiach dialóg sám prestane ukazovať. SPEC 2.3b preto sľubuje iba otázku pri prvom spustení.
- **P9** Text upozornenia v Nastaveniach sa zobrazí, keď sú pripomienky zapnuté a `NotificationManagerCompat.areNotificationsEnabled()` vráti false. Kontroluje sa pri každom návrate na obrazovku (`ON_RESUME`).
- **P10** `ReminderNotifier.show` pred zobrazením overí `areNotificationsEnabled()` a na Androide 13+ aj povolenie `POST_NOTIFICATIONS` (`ContextCompat.checkSelfPermission`). Bez nich nič nezobrazí. Vďaka tomu lint nehlási `MissingPermission`. Testy notifikácií si povolenie udelia cez `ShadowApplication.grantPermissions`.
- **P11** Ak kontrola alebo zobrazenie notifikácie v `ReminderWorker.doWork` vyhodí výnimku, úloha zapíše varovanie do logu (`Log.w`), aj tak naplánuje ďalší čas (ak sú pripomienky zapnuté) a vráti `Result.success()`, aby sa reťazec pripomienok nezastavil.
- **P12** Pripomienka má akciu „+250 ml“ s ikonou `ic_add`. Akcia je `PendingIntent.getBroadcast` s `requestCode` 1, `FLAG_UPDATE_CURRENT` a `FLAG_IMMUTABLE` a s explicitným intentom na `AddWaterReceiver` s akciou `AddWaterReceiver.ACTION_ADD_250`. Receiver je v manifeste s `android:exported="false"`, takže ho iná appka nespustí.
- **P13** `AddWaterReceiver` pri akcii `ACTION_ADD_250` zavolá `goAsync()` a spustí `CoroutineScope(Dispatchers.IO).launch { try { container.quickAdd.addFromReminder() } catch (e: Exception) { Log.w("AddWaterReceiver", …) } finally { pending.finish() } }`. Iné akcie ignoruje a `goAsync()` pri nich nevolá. `QuickAdd.addFromReminder` pridá 250 ml s časom z hodín a potom zruší notifikáciu 1001 (`ReminderNotifier.cancel`). Nevibruje (SPEC, rozhodnuté otázky). Ak zápis vyhodí výnimku, notifikácia ostane, receiver zapíše varovanie a appka nespadne. Text akcie je existujúci reťazec `add_250`.

**Formáty (F)**
- **F1** Číslo sa píše s obyčajnou medzerou (U+0020) medzi tisíckami a pred jednotkou: `1 250 ml`, `0 ml`. Nepoužíva sa formátovanie podľa `Locale`, lebo slovenský formát vkladá nezalomiteľnú medzeru a texty by sa nezhodovali so SPEC.
- **F2** Riadok pod súčtom: `z {cieľ} ml ({percento} %)` s jednou obyčajnou medzerou medzi každou časťou, napríklad „z 2 000 ml (37 %)“.
- **F3** Dátum v histórii: skratka dňa (Po, Ut, St, Št, Pi, So, Ne), medzera, `d. M.`, napríklad „Po 7. 12.“. Deň ani mesiac sa nedopĺňajú nulou: 4. 1. 2027 je „Po 4. 1.“.
- **F4** Text pripomienky: `Dnes zatiaľ {súčet} z {cieľ} ml.`, napríklad „Dnes zatiaľ 500 z 2 000 ml.“. Obe čísla sa píšu podľa F1: „Dnes zatiaľ 1 500 z 2 000 ml.“.
- **F5** Popis pod stĺpcom grafu je iba skratka dňa z F3 (Po, Ut, St, Št, Pi, So, Ne), aj pre dnešok.
- **F6** Popis stĺpca pre čítačku: `{názov dňa podľa H3}: {súčet podľa F1}`, pri splnenom cieli ešte `, splnené`. Príklady: „Dnes: 750 ml“, „Ne 6. 12.: 2 000 ml, splnené“.

**Keď niečo nejde podľa plánu**

| Situácia | Čo appka urobí |
|---|---|
| Notifikácie sú zakázané alebo povolenie odmietnuté | Appka funguje ďalej, pripomienky sa nezobrazia (P10) a Nastavenia ukážu upozornenie (P9). |
| Rýchle dvojité klepnutie na „+250 ml“ | Vzniknú dva záznamy, každé klepnutie je jeden pohár. Vibrácia nastane najviac raz (V6). Omyl sa dá vrátiť (V7). |
| Používateľ zmení čas alebo časové pásmo v telefóne | Súčty sa prepočítajú podľa nového času do 60 sekúnd (V1, V9). Najbližšia už naplánovaná pripomienka sa môže posunúť, ďalšie sa plánujú podľa nového času (P2). |
| Systém ukončí appku počas behu pripomienky | WorkManager úlohu spustí znova. Notifikácia má stále ID 1001, takže sa nezdvojí (P7), a ďalší čas sa nenaplánuje druhýkrát (P4). |
| Android odloží pripomienku o hodiny (úsporný režim) | Neskorý beh nič nezobrazí a iba naplánuje ďalší čas, takže v noci nič nepríde (P5). |
| Appka sa prvýkrát spustí po 20:00 | Prvá pripomienka príde nasledujúci deň o 10:00 (P2). |
| Používateľ klepne na „+250 ml“ v pripomienke, keď je appka otvorená | Obrazovka Dnes sa obnoví sama, lebo záznamy číta z databázy ako `Flow`. Telefón nezavibruje ani pri splnení cieľa (P13). |
| Dvojité klepnutie na „+250 ml“ v pripomienke | Ak druhé klepnutie príde skôr, ako pripomienka zmizne, vzniknú dva záznamy. Omyl sa dá vrátiť v appke (V7). |
| Na „+250 ml“ v pripomienke sa klepne až po polnoci | 250 ml sa pridá k novému dňu, záznam má čas klepnutia (SPEC 2.4c). |
| V poli „Množstvo v ml“ je text, ktorý nie je platné číslo | „Pridať“ je neaktívne a pod poľom je upozornenie (V10). |
| Otočenie telefónu pri otvorenom okne „Iné množstvo“ | Okno ostane otvorené aj so zadaným textom (`rememberSaveable`). |

## 6. Rozhrania

Toto sú verejné signatúry. Agent ich nesmie meniť. Súkromné pomocné funkcie si môže pridať.

```kotlin
// domain (čistý Kotlin, bez importov z android.* a androidx.*)
data class Drink(val amountMl: Int, val createdAt: Long)                          // createdAt v ms od 1. 1. 1970 UTC

object HydrationRules {
    const val DEFAULT_GOAL_ML = 2000
    const val MIN_GOAL_ML = 1000
    const val MAX_GOAL_ML = 4000
    const val GOAL_STEP_ML = 250
    val AMOUNTS_ML: List<Int> = listOf(250, 500)                                   // tlačidlá na obrazovke Dnes
    const val MIN_AMOUNT_ML = 50
    const val MAX_AMOUNT_ML = 1000
    fun isValidAmount(amountMl: Int): Boolean                                      // V8
    fun parseCustomAmount(text: String): Int?                                      // V10
    fun dayStartMillis(day: LocalDate, zone: ZoneId): Long                          // V1
    fun totalFor(drinks: List<Drink>, day: LocalDate, zone: ZoneId): Int           // V2
    fun percent(totalMl: Int, goalMl: Int): Int                                    // V3
    fun progress(totalMl: Int, goalMl: Int): Float                                 // V4
    fun goalJustReached(beforeMl: Int, afterMl: Int, goalMl: Int): Boolean         // V6
    fun isValidGoal(goalMl: Int): Boolean                                          // C1
    fun stepGoal(goalMl: Int, steps: Int): Int                                     // C2, výsledok orezaný na 1000..4000
}

object Formatters {
    fun number(value: Int): String                         // F1: 1250 -> "1 250"
    fun ml(value: Int): String                             // F1: 1250 -> "1 250 ml"
    fun goalLine(totalMl: Int, goalMl: Int): String        // F2
    fun dayLabel(day: LocalDate, today: LocalDate): String // H3, F3
    fun reminderText(totalMl: Int, goalMl: Int): String    // F4
    fun shortDayName(day: LocalDate): String               // F5: "Po"
    fun chartDescription(day: LocalDate, today: LocalDate, totalMl: Int, goalMet: Boolean): String // F6
}

data class DaySummary(val day: LocalDate, val totalMl: Int, val goalMet: Boolean)

object HistoryBuilder {
    fun lastSevenDays(drinks: List<Drink>, today: LocalDate, zone: ZoneId, goalMl: Int): List<DaySummary> // H1, H2
}

object HistoryChart {
    fun scaleMaxMl(days: List<DaySummary>, goalMl: Int): Int                       // G2
    fun fraction(valueMl: Int, scaleMaxMl: Int): Float                             // G3, výsledok 0..1
}

object ReminderSchedule {
    val SLOTS: List<LocalTime>                                                     // P1
    fun nextSlotAfter(now: LocalDateTime): LocalDateTime                           // P2
    fun shouldNotify(enabled: Boolean, todayTotalMl: Int, goalMl: Int): Boolean    // P5
    fun isOnTime(now: LocalDateTime): Boolean   // P5: najviac 60 min po niektorom čase z P1 (10:00 až 11:00 áno, 11:01 nie, 0:40 nie)
}

// data
@Entity(tableName = "drink_entry", indices = [Index("createdAt")])
data class DrinkEntry(@PrimaryKey(autoGenerate = true) val id: Long = 0, val amountMl: Int, val createdAt: Long)

@Dao interface DrinkEntryDao {
    @Insert suspend fun insert(entry: DrinkEntry): Long
    @Query("SELECT * FROM drink_entry WHERE createdAt >= :fromMs ORDER BY createdAt DESC, id DESC")
    fun observeFrom(fromMs: Long): Flow<List<DrinkEntry>>
    @Query("SELECT * FROM drink_entry WHERE createdAt >= :fromMs AND createdAt < :toMs ORDER BY createdAt DESC, id DESC LIMIT 1")
    suspend fun latestBetween(fromMs: Long, toMs: Long): DrinkEntry?
    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM drink_entry WHERE createdAt >= :fromMs AND createdAt < :toMs")
    suspend fun sumBetween(fromMs: Long, toMs: Long): Int
    @Delete suspend fun delete(entry: DrinkEntry)
}

@Database(entities = [DrinkEntry::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() { abstract fun drinkEntryDao(): DrinkEntryDao }

class DrinkRepository(dao: DrinkEntryDao, clock: Clock) {
    fun observeFrom(fromDay: LocalDate): Flow<List<Drink>>   // DrinkEntry sa prevedie na Drink
    suspend fun add(amountMl: Int)                 // V8, createdAt = clock.millis()
    suspend fun undoLast(day: LocalDate): Boolean  // V7, false ak nebolo čo vrátiť
    suspend fun totalFor(day: LocalDate): Int      // V2
}

class SettingsRepository(dataStore: DataStore<Preferences>) {
    val dailyGoalMl: Flow<Int>
    val remindersEnabled: Flow<Boolean>
    suspend fun setDailyGoalMl(value: Int)         // C3
    suspend fun setRemindersEnabled(value: Boolean)
}

// vibrácia a pripomienky
interface Haptics { fun goalReached() }
class VibratorHaptics(context: Context) : Haptics  // V6

class ReminderNotifier(context: Context) {
    fun ensureChannel()
    fun show(totalMl: Int, goalMl: Int)            // P7, P10
    fun areNotificationsEnabled(): Boolean         // P9
    fun cancel()                                   // P13, zruší notifikáciu 1001
    companion object { const val CHANNEL_ID = "reminders"; const val NOTIFICATION_ID = 1001 }
}

class ReminderScheduler(workManager: WorkManager, clock: Clock) {
    fun scheduleNext(policy: ExistingWorkPolicy)   // P2, P3, P4
    fun cancel()                                   // P6
    companion object { const val WORK_NAME = "reminder" }
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) // P5

class QuickAdd(drinks: DrinkRepository, notifier: ReminderNotifier) {
    suspend fun addFromReminder()                  // P13
}

class AddWaterReceiver : BroadcastReceiver() {     // P12, P13
    companion object { const val ACTION_ADD_250 = "sk.vma.pitnyrezim.ADD_250" }
}

// aplikácia
class AppContainer(
    val clock: Clock,
    val database: AppDatabase,
    val dataStore: DataStore<Preferences>,
    val haptics: Haptics,
    val notifier: ReminderNotifier,
    val reminderScheduler: ReminderScheduler,
) {
    val drinkRepository: DrinkRepository
    val settingsRepository: SettingsRepository
    val quickAdd: QuickAdd                           // krok 10
    companion object {
        fun create(context: Context): AppContainer  // produkčné hodnoty
        fun settingsDataStore(scope: CoroutineScope, produceFile: () -> File): DataStore<Preferences>  // 4.2, s ochranou pred poškodeným súborom
    }
}

open class PitnyRezimApp : Application(), Configuration.Provider {
    lateinit var container: AppContainer
    protected open fun createContainer(): AppContainer   // AppContainer.create(this), testy ho prepíšu
    protected open fun scheduleRemindersOnStart()        // ak sú pripomienky zapnuté, scheduleNext(KEEP); TestApp ho prepíše na prázdny
    override val workManagerConfiguration: Configuration
}

fun currentDateFlow(clock: Clock, tickMillis: Long = 60_000): Flow<LocalDate>  // V9

// obrazovky
data class TodayUiState(val totalMl: Int, val goalMl: Int, val percent: Int, val progress: Float, val goalMet: Boolean, val canUndo: Boolean)
class TodayViewModel(drinks: DrinkRepository, settings: SettingsRepository, haptics: Haptics, clock: Clock) : ViewModel() {
    val state: StateFlow<TodayUiState>
    fun add(amountMl: Int)
    fun undo()
}

data class HistoryUiState(val days: List<DaySummary>, val goalMl: Int)
class HistoryViewModel(drinks: DrinkRepository, settings: SettingsRepository, clock: Clock) : ViewModel() {
    val state: StateFlow<HistoryUiState>           // dni aj cieľ z jedného výpočtu, aby graf a zoznam vždy sedeli
}

data class SettingsUiState(val goalMl: Int, val canDecrease: Boolean, val canIncrease: Boolean, val remindersEnabled: Boolean, val showNotificationsWarning: Boolean)
class SettingsViewModel(settings: SettingsRepository, drinks: DrinkRepository, scheduler: ReminderScheduler, notifier: ReminderNotifier, clock: Clock) : ViewModel() {
    val state: StateFlow<SettingsUiState>
    fun decreaseGoal()
    fun increaseGoal()
    fun setRemindersEnabled(enabled: Boolean)      // true: scheduleNext(KEEP), false: cancel()
    fun refreshNotificationsWarning()              // P9, volá sa pri ON_RESUME
    fun sendTestReminder()                         // iba v debug buildoch, notifier.show(dnešný súčet z drinks podľa clock, cieľ)
}

@Composable fun TodayScreen(viewModel: TodayViewModel)
@Composable fun HistoryScreen(viewModel: HistoryViewModel)
@Composable fun SettingsScreen(viewModel: SettingsViewModel)
@Composable fun CustomAmountDialog(onAdd: (Int) -> Unit, onDismiss: () -> Unit)   // V10
@Composable fun WeekChart(days: List<DaySummary>, goalMl: Int)                     // G1 až G5, dnes je days.first().day (H1)
```

`AppContainer` a `PitnyRezimApp` rastú po krokoch z časti 11: krok 3 zavedie `clock`, `database`, `dataStore` a oba repozitáre, krok 4 pridá `haptics`, krok 6 pridá `notifier`, `reminderScheduler` a `Configuration.Provider` (D9), krok 7 pridá `scheduleRemindersOnStart()`. Podobne `SettingsViewModel` má v kroku 5 iba parameter `settings` a parametre `drinks`, `scheduler`, `notifier` a `clock` dostane v kroku 7. Výsledok po kroku 7 musí presne zodpovedať signatúram vyššie, okrem toho, čo pridajú kroky 9 až 11. Krok 10 pridá `QuickAdd` a `quickAdd` v `AppContainer`. Krok 11 nahradí `HistoryViewModel.days` za `state`, existujúce testy, ktoré čítajú `days`, sa prepíšu na `state.value.days` bez zmeny toho, čo overujú.

ViewModely sa vytvárajú cez `viewModelFactory` z `AppContainer`. Po kroku 7 `PitnyRezimApp.onCreate` nastaví `container = createContainer()`, zavolá `notifier.ensureChannel()` a potom `scheduleRemindersOnStart()`. V testoch je `scheduleRemindersOnStart()` prázdne, aby štart appky nenaplánoval úlohu, ktorú test nečaká.

## 7. Obrazovky a texty

| Obrazovka | Obsah |
|---|---|
| Dnes (štart) | Súčet podľa F1 veľkým písmom, pod ním riadok podľa F2, ukazovateľ priebehu (`testTag = "progress"`), tlačidlá „+250 ml“ a „+500 ml“, pod nimi tlačidlo „Iné množstvo“ (`OutlinedButton`), textové tlačidlo „Vrátiť posledný“. Pri splnenom cieli text „Denný cieľ splnený“. |
| Okno „Iné množstvo“ | `AlertDialog` s nadpisom „Iné množstvo“, pole „Množstvo v ml“ (`OutlinedTextField`, číselná klávesnica, jeden riadok, `testTag = "custom_amount_field"`), pod ním pri neplatnom texte pevný text „Zadaj číslo od 50 do 1 000.“ zo `strings.xml` (V10), tlačidlá „Pridať“ a „Zrušiť“. Otvorenie okna aj text poľa prežijú otočenie (`rememberSaveable`). |
| História | Navrchu graf `WeekChart` podľa G1 až G5 (tagy `history_chart`, `chart_day`, `chart_bar`, `chart_goal_line`). Pod ním 7 riadkov (`testTag = "history_row"`), v každom názov dňa (H3), súčet (F1) a pri splnenom cieli „Splnené“. |
| Nastavenia | „Denný cieľ“ s hodnotou (F1) medzi ikonami mínus (popis „Znížiť cieľ“) a plus (popis „Zvýšiť cieľ“). Prepínač „Pripomienky“ s popisom „Každé 2 hodiny od 10:00 do 20:00“. Podľa P9 text „Notifikácie sú v systéme zakázané, pripomienky nebudú chodiť.“ Iba v debug builde tlačidlo „Poslať pripomienku teraz“. |
| Pripomienka (notifikácia) | Nadpis „Čas napiť sa“, text podľa F4, akcia „+250 ml“ (P12). |

Koreňový prvok každej obrazovky má `testTag` `screen_today`, `screen_history` alebo `screen_settings`, podľa nich test spozná otvorenú obrazovku. Obsah všetkých troch obrazoviek sa dá posúvať (`verticalScroll`), aby bol celý dostupný aj na ležato a pri veľkom písme. `MainActivity` volá `enableEdgeToEdge()` a okraje rieši `Scaffold`, aby boli ikony v stavovom riadku čitateľné.

Spodná lišta má položky „Dnes“, „História“, „Nastavenia“. Pevné texty sú v `res/values/strings.xml`, texty s číslami skladá `Formatters`. Názov appky je „Pitný režim“.

## 8. Súbory a moduly

```
settings.gradle.kts, build.gradle.kts, gradle.properties, .gitattributes
gradle/libs.versions.toml, gradle/wrapper/*, gradlew, gradlew.bat
app/build.gradle.kts
app/src/main/AndroidManifest.xml          android:name=".PitnyRezimApp", povolenia VIBRATE a POST_NOTIFICATIONS, bez INTERNET, receiver `.reminder.AddWaterReceiver` s `exported="false"`
app/src/main/res/values/strings.xml, themes.xml
app/src/main/res/drawable/ic_water_drop.xml, ic_history.xml, ic_settings.xml, ic_add.xml, ic_remove.xml
app/src/main/java/sk/vma/pitnyrezim/
    PitnyRezimApp.kt, AppContainer.kt, MainActivity.kt
    domain/Drink.kt, HydrationRules.kt, Formatters.kt, HistoryBuilder.kt, ReminderSchedule.kt, HistoryChart.kt
    data/DrinkEntry.kt, DrinkEntryDao.kt, AppDatabase.kt, DrinkRepository.kt, SettingsRepository.kt
    haptics/Haptics.kt                    Haptics a VibratorHaptics
    reminder/ReminderNotifier.kt, ReminderScheduler.kt, ReminderWorker.kt, QuickAdd.kt, AddWaterReceiver.kt
    ui/AppNavigation.kt, ui/DateTicker.kt, ui/theme/Theme.kt
    ui/today/TodayScreen.kt, TodayViewModel.kt, CustomAmountDialog.kt
    ui/history/HistoryScreen.kt, HistoryViewModel.kt, WeekChart.kt
    ui/settings/SettingsScreen.kt, SettingsViewModel.kt
app/src/test/resources/robolectric.properties   sdk=36, application=sk.vma.pitnyrezim.testutil.TestApp
app/src/test/java/sk/vma/pitnyrezim/
    testutil/MutableClock.kt, FakeHaptics.kt, TestApp.kt
    (testy z časti 9.2)
```

`TestApp` dedí z `PitnyRezimApp` a v `createContainer()` najprv zavolá `WorkManagerTestInitHelper.initializeTestWorkManager`, potom vytvorí `AppContainer` s Room v pamäti, DataStore v dočasnom súbore, `MutableClock` v pásme `Europe/Bratislava` (štart 12. 12. 2026 9:30) a `FakeHaptics`. `scheduleRemindersOnStart()` prepíše na prázdnu funkciu. Test si hodiny a dáta nastaví cez `ApplicationProvider.getApplicationContext<TestApp>().container`.

## 9. Testy a overenie

### 9.1 Ako sa testuje

- Unit testy (JUnit 4) pre všetko v `domain`. Každý príklad uvedený v pravidlách časti 5 je povinný testovací prípad.
- Robolectric testy pre Room, DataStore, WorkManager, notifikácie a obrazovky v Compose (`createComposeRule`). Bežia bez emulátora príkazom z časti 10.
- Testy obrazoviek používajú skutočné ViewModely nad kontajnerom z `TestApp`, nie falošné dáta.
- Testy vibrácie kontrolujú `FakeHaptics` až po tom, ako `add` celé dobehne (počkajú na všetky úlohy vo `viewModelScope` alebo na nečinnosť dispečera), nie hneď, keď sa na obrazovke zmení súčet.
- Ručná kontrola na emulátore iba pre veci, ktoré Robolectric nedokáže (9.3).

### 9.2 Kritériá a testy

A = automatický test, R = ručná kontrola.

| Kritérium | Pravidlo | Test | Typ |
|---|---|---|---|
| 1.1a | V2, V3, F1, F2 | `TodayScreenTest.firstLaunchShowsZero` | A |
| 1.1b | V2, V3 | `HydrationRulesTest.percentRoundsDown` (750, 2000 dáva 37), `TodayScreenTest.showsTodayTotal` | A |
| 1.1c | V1 | `HydrationRulesTest.dayBoundary` (23:59 včera nie, 00:00 dnes áno), `DrinkRepositoryTest.totalUsesClockZone` (záznam 12. 12. 00:00 v `Europe/Bratislava` patrí do 12. 12., záznam 11. 12. 23:59 nie) | A |
| 1.1d | V9 | `TodayViewModelTest.resetsAfterMidnight` (hodiny 23:59:30, posun o 60 s, súčet 0), `TodayViewModelTest.newSubscriberSeesCurrentDate` (hodiny posunuté za polnoc bez tiknutia, nový odberateľ hneď vidí súčet 0), `TodayViewModelTest.recomputesOnZoneChange` (rovnaký dátum, iné pásmo hodín, súčet podľa nového pásma), `HistoryViewModelTest.shiftsAfterMidnight` (po polnoci je nový deň „Dnes“ s 0 ml a predošlý deň je v druhom riadku) | A |
| 1.2a | V2 | `TodayScreenTest.add250UpdatesTotal` | A |
| 1.2b | V8 | `DrinkRepositoryTest.addStoresOneEntryWithClockTime` (+500 ml dáva jeden záznam 500 ml s časom z hodín), `DrinkRepositoryTest.addRejectsOtherAmounts` (0, 49, 1 001 a -250 vyhodia výnimku, 50, 330 a 1 000 sa uložia) | A |
| 1.2c | V3, V4 | `HydrationRulesTest.percentOver100AndProgressCapped`, `TodayScreenTest.progressFullOverGoal` | A |
| 1.3a | V7 | `DrinkRepositoryTest.undoRemovesNewestOfDay` | A |
| 1.3b | V7 | `TodayScreenTest.undoDisabledWithoutTodayEntries` | A |
| 1.4a | V5, V6 | `TodayScreenTest.reachingGoalVibratesOnceAndShowsText` (FakeHaptics = 1), ručne text na emulátore (9.3) | A, R |
| 1.4b | V6 | `HydrationRulesTest.goalJustReached`, `TodayViewModelTest.noVibrationWhenAlreadyMet`, `TodayViewModelTest.fastDoubleAddVibratesOnce` (dve `add(500)` naraz pri 1 500 ml, FakeHaptics = 1), `TodayViewModelTest.vibratesAtCustomGoal` (cieľ 3 000 ml: pri 2 000 ml nevibruje, pri 3 000 ml raz) | A |
| 1.4c | V5, V6 | `TodayViewModelTest.undoBelowGoalThenAddVibratesAgain` | A |
| 1.5a | – | `TodayScreenTest.customAmountDialogOpens` („Iné množstvo“ otvorí okno s nadpisom, poľom a tlačidlami „Pridať“ a „Zrušiť“; nadpis sa hľadá cez `hasText("Iné množstvo") and hasAnyAncestor(isDialog())`, lebo rovnaký text má aj tlačidlo) | A |
| 1.5b | V8, V10 | `HydrationRulesTest.parseCustomAmount` (všetky príklady z V10), `TodayScreenTest.customAmountAdds` (750 ml, zadané 330, „1 080 ml“ a „z 2 000 ml (54 %)“, okno je zavreté) | A |
| 1.5c | V8, V10 | `HydrationRulesTest.isValidAmount` (príklady z V8), `TodayScreenTest.customAmountInvalidDisablesAdd` (prázdne pole bez upozornenia, „49“, „1001“ a „abc“ s upozornením, „Pridať“ vždy neaktívne; platné „ 1 000 “ je bez upozornenia, „Pridať“ je aktívne a pridá 1 000 ml) | A |
| 1.5d | – | `TodayScreenTest.customAmountCancelAddsNothing` | A |
| 1.5e | V6, V7 | `TodayScreenTest.customAmountReachesGoalAndUndo` (1 800 ml, pridané 200, FakeHaptics = 1 a „Denný cieľ splnený“, po „Vrátiť posledný“ ostane 1 800 ml) | A |
| 2.1a | P2, P5, P7, P10, F4 | `ReminderSchedulerTest.schedulesNextSlotDelay` (9:30 dáva 30 min), `ReminderWorkerTest.postsReminderBelowGoal`, `ReminderWorkerTest.usesCurrentGoal` (cieľ 3 000 ml, vypité 2 500 ml, text „Dnes zatiaľ 2 500 z 3 000 ml.“), ručne skutočné doručenie | A, R |
| 2.1b | P1, P2 | `ReminderScheduleTest.nextSlotAfter` (príklady z P2) | A |
| 2.1c | P5 | `ReminderWorkerTest.noReminderWhenGoalMet` | A |
| 2.1d | D5 | Ručne: reštart emulátora a čakanie na najbližší čas | R |
| 2.1e | P7 | `ReminderWorkerTest.secondReminderReplacesFirst` (jedna notifikácia s ID 1001) | A |
| 2.2a | P7 | `ReminderWorkerTest.contentIntentOpensMainActivity` (cieľ `MainActivity`, príznaky `FLAG_ACTIVITY_NEW_TASK` a `FLAG_ACTIVITY_CLEAR_TOP`, `PendingIntent` s `FLAG_IMMUTABLE`), ručne klepnutie | A, R |
| 2.3a | P5, P6 | `SettingsScreenTest.switchOffCancelsWork`, `ReminderWorkerTest.disabledDoesNothing` | A |
| 2.3b | P8 | `MainActivityTest.asksForPermissionOnlyOnFreshStart` (bez povolenia: nové spustenie sa spýta, obnovenie po otočení nie), ručne na emulátore s Androidom 13+ | A, R |
| 2.3c | P9 | `SettingsScreenTest.warningWhenNotificationsDisabled`, `SettingsScreenTest.warningRefreshesOnResume` (notifikácie vypnuté v systéme počas otvorených Nastavení, po návrate do popredia sa upozornenie zobrazí, po zapnutí zmizne) | A |
| 2.4a | P12, P13 | `ReminderWorkerTest.reminderHasAdd250Action` (akcia „+250 ml“, `PendingIntent` na broadcast s `FLAG_IMMUTABLE`, cieľ `AddWaterReceiver`, akcia `ACTION_ADD_250`), `QuickAddTest.addsOneEntryAndCancelsReminder` (500 ml, po `addFromReminder` 750 ml, jeden nový záznam 250 ml s časom z hodín, notifikácia 1001 zmizla), `AddWaterReceiverTest.broadcastAddsWater` (pri 500 ml sa zobrazí pripomienka cez `notifier.show`, test zavolá `notification.actions[0].actionIntent.send()`, potom `shadowOf(getMainLooper()).idle()` a počká na `finish()`: inštanciu receivera nájde v `shadowOf(app).registeredReceivers` a čaká na `Shadow.extract<ShadowBroadcastPendingResult>(shadowOf(receiver).originalPendingResult).future.get(10, SECONDS)`; súčet je 750 ml a notifikácia 1001 zmizla. Intent na `AddWaterReceiver` s inou akciou: `wentAsync()` je false a súčet sa nezmení.), ručne klepnutie v lište | A, R |
| 2.4b | P13 | `AddWaterReceiverTest.reachingGoalDoesNotVibrate` (1 750 ml, po broadcaste z akcie pripomienky 2 000 ml a FakeHaptics = 0) | A |
| 2.4c | P13, V1 | `QuickAddTest.afterMidnightAddsToNewDay` (hodiny 13. 12. 0:10, súčet 13. 12. je 250 ml, súčet 12. 12. sa nezmení) | A |
| – | 4.2 | `SettingsRepositoryTest.corruptFileFallsBackToDefaults` (súbor s nezmyselným obsahom, `settingsDataStore` vráti 2 000 ml a zapnuté pripomienky) | A |
| 3.1a | C1 | `SettingsRepositoryTest.defaults` | A |
| 3.1b | C1, C2 | `HydrationRulesTest.stepGoalClamps`, `SettingsScreenTest.goalButtonsLimits`, `SettingsScreenTest.fastDoubleTapAddsTwoSteps` (dve klepnutia na plus pri 2 000 ml, uložené 2 500 ml) | A |
| 3.1c | C2, V6, H2 | `TodayScreenTest.goalChangeUpdatesWithoutVibration`, `HistoryScreenTest.goalChangeUpdatesSplnene` | A |
| 4.1a | H1, H3, F3 | `HistoryBuilderTest.sevenDaysNewestFirst`, `FormattersTest.dayLabel`, `HistoryScreenTest.showsSevenRows` (presne 7 riadkov v poradí „Dnes“, „Včera“, ..., „Ne 6. 12.“, súčet patrí správnemu riadku aj v 7. riadku), `HistoryScreenTest.lastRowReachableInLandscape` (na ležato 780 × 360 dp sa dá posunúť na 7. riadok) | A |
| 4.1b | H1 | `HistoryBuilderTest.emptyDayIsZero` | A |
| 4.1c | H2 | `HistoryBuilderTest.goalMetUsesCurrentGoal`, `HistoryScreenTest.showsSplnene` („Splnené“ je presne v riadkoch dní so splneným cieľom) | A |
| 4.2a | D2 | `DrinkRepositoryTest.dataSurvivesReopen` (súbor DB), `SettingsRepositoryTest.valuesSurviveReopen`, ručne reštart | A, R |
| 4.3a | G1, G5, F5 | `HistoryScreenTest.chartHasSevenBarsOldestFirst` (7 prvkov `chart_day` zoradených zľava doprava, popisy od najstaršieho dňa „Ne 6. 12.: …“ po „Dnes: …“, pod nimi skratky „Ne“ až „So“), `FormattersTest.shortDayName` | A |
| 4.3b, 4.3c | G2, G3, G4 | `HistoryChartTest.scaleMaxMl` a `HistoryChartTest.fraction` (príklady z G2 a G3), `HistoryScreenTest.chartBarHeightsFollowTotals` (plocha `history_chart` má 160 dp; cieľ 2 000 ml, dni 3 000 a 1 500 ml: výplň `chart_bar` dňa s 3 000 ml má 160 dp, s 1 500 ml 80 dp, s 0 ml 0 dp; horný okraj `chart_goal_line` je 53,3 dp pod vrchom plochy, teda v dvoch tretinách výšky od spodku; tolerancia 1 dp) | A |
| 4.3b, 4.3c | G3, G4, G5, H2 | `HistoryScreenTest.chartColumnsFullHeightBarsAtBottom` (každý `chart_day` má 160 dp aj pri dni s 0 ml a spodok každej výplne `chart_bar` je na spodku plochy `history_chart`; tolerancia 1 dp), `HistoryScreenTest.goalLineFollowsGoal` (dnes 1 500 ml, ostatné dni 0: pri cieli 2 000 ml je horný okraj čiary na vrchu plochy a výplň dneška má 120 dp; po zmene cieľa na 1 000 ml cez `SettingsRepository` má výplň 160 dp a horný okraj čiary je 53,3 dp pod vrchom plochy; tolerancia 1 dp) | A |
| 4.3d | G4, H2 | Ručne pohľad na graf (9.3), farbu Robolectric spoľahlivo neoverí | R |
| 4.3e | G5, F6 | `FormattersTest.chartDescription` (príklady z F6), `HistoryScreenTest.chartDescriptionsMarkGoalMet` (popisy prvkov `chart_day`: „, splnené“ je presne pri dňoch so splneným cieľom a po zmene cieľa sa popisy zmenia) | A |
| – | V7 | `DrinkRepositoryTest.undoTieBreaksById` (dva záznamy s rovnakým časom, zmaže sa ten s väčším `id`), `DrinkRepositoryTest.undoUsesCreatedAtNotInsertOrder` (príklad z V7) | A |
| – | C3 | `SettingsRepositoryTest.rejectsInvalidGoal` (750, 900, 1100 a 4250 vyhodia výnimku) | A |
| – | P3 | `ReminderSchedulerTest.delayAcrossDstChange` (25. 10. 2026 1:30 v `Europe/Bratislava` dáva 9 h 30 min, nie 8 h 30 min) | A |
| – | P4 | `ReminderWorkerTest.schedulesNextWithoutCancellingItself` (po dobehnutí čaká v poradí úloha `reminder` na ďalší čas), `ReminderSchedulerTest.keepDoesNotDuplicate`, `ReminderWorkerTest.rerunDoesNotDuplicateChain` (bežiaca úloha, za ktorou už čaká naplánovaná ďalšia v stave `BLOCKED`, nepridá ďalšiu; po behu je v reťazci presne jedna čakajúca úloha) | A |
| – | P5 | `ReminderScheduleTest.isOnTime` (9:59 nie, 10:00 áno, 11:00 áno, 11:01 nie, 20:59 áno, 0:40 nie), `ReminderWorkerTest.lateRunDoesNotNotify` (beh o 0:40 nič nezobrazí a naplánuje 10:00), `ReminderWorkerTest.runWithinHourAfterSlotNotifies` (beh o 20:59 zobrazí pripomienku) | A |
| – | P10 | `ReminderWorkerTest.noNotificationWhenDisabledInSystem` (notifikácie vypnuté v systéme, nič sa nezobrazí) | A |
| – | P11 | `ReminderWorkerTest.exceptionStillSchedulesNext` | A |
| – | P13 | `QuickAddTest.failureKeepsReminder` (`QuickAdd` nad `DrinkRepository` s falošným `DrinkEntryDao`, ktorého `insert` vyhodí výnimku: výnimka sa vyhodí a notifikácia 1001 ostane), `AddWaterReceiverTest.failureDoesNotCrash` (test nastaví `app.container` na nový `AppContainer` s hodinami, ktoré pri `instant()` aj `millis()` vyhodia výnimku, ostatné parametre zo starého kontajnera; po broadcaste počká na `finish()`, `ShadowLog` má pod tagom `AddWaterReceiver` varovanie a notifikácia 1001 ostala) | A |

Riadky s pomlčkou sú pravidlá bez vlastného kritéria v SPEC, ktoré treba otestovať, lebo sa v nich ľahko urobí chyba.

### 9.3 Ručná kontrola na emulátore

Emulátor Pixel s API 36 alebo novším (vytvorí sa v Android Studiu cez Device Manager), appka sa nainštaluje cez `./gradlew installDebug`.

Ručnú kontrolu robí človek po kroku 7 (a znova po krokoch 8 a 11 pre posledné body). Agenti body nezaškrtávajú, v reporte ich uvedú ako čakajúce na človeka. Poradie je dôležité, pripomienky sa kontrolujú skôr, ako je cieľ splnený.

- [ ] Pred prvým spustením vypnúť v emulátore automatický čas a nastaviť 9:55. Appku nainštalovať a spustiť. Zobrazí sa dialóg povolenia notifikácií (2.3b). Povoliť.
- [ ] Stlačiť „+250 ml“ a appku dať na pozadie. Prepínač sa nemení, pripomienku naplánoval štart appky (P4). O 10:00, najneskôr do 10:15, príde „Čas napiť sa“ s textom „Dnes zatiaľ 250 z 2 000 ml.“ (2.1a).
- [ ] Klepnúť na notifikáciu. Otvorí sa Dnes a notifikácia zmizne (2.2a).
- [ ] Nastaviť čas na 11:55, reštartovať emulátor a appku neotvárať. Do 12:15 podľa hodín emulátora príde ďalšia pripomienka (2.1d). Potom appku otvoriť, ostalo 250 ml (4.2a).
- [ ] Pridať vodu po cieľ. Zobrazí sa „Denný cieľ splnený“ (1.4a). Vibráciu emulátor nevie prehrať, tú overuje automatický test cez `FakeHaptics`.
- [ ] Odinštalovať appku, nainštalovať znova a spustiť. Keď sa zobrazí dialóg povolenia, otočiť emulátor. Dialóg sa nezdvojí. Odmietnuť a znova otočiť, nový dialóg sa neukáže (P8). Potom v systémových nastaveniach vypnúť notifikácie appky a vrátiť sa do Nastavení. Zobrazí sa upozornenie „Notifikácie sú v systéme zakázané, pripomienky nebudú chodiť.“ (2.3c).
- [ ] Na obrazovke Dnes klepnúť na „Iné množstvo“, zadať 330 a otočiť emulátor: okno aj text ostanú. Stlačiť „Pridať“, súčet stúpne o 330 ml. Znova otvoriť okno a zadať 1001: „Pridať“ je neaktívne a pod poľom je upozornenie (1.5c).
- [ ] V systémových nastaveniach znova povoliť notifikácie appky. V Nastaveniach stlačiť „Poslať pripomienku teraz“ (debug build), appku dať na pozadie (Domov) a v lište klepnúť na „+250 ml“. Ostane plocha a pripomienka zmizne. Po otvorení appky je súčet o 250 ml vyšší (2.4a).
- [ ] Otvoriť Históriu. Graf má 7 stĺpcov, dnes vpravo, čiara cieľa je viditeľná a dnešný stĺpec je svetlý. Na obrazovke Dnes pridať vodu po cieľ a vrátiť sa do Histórie: dnešný stĺpec stmavne a pri „Dnes“ je „Splnené“ (4.3d).

### 9.4 Čo testy nedokazujú

- Robolectric beží na JDK počítača, nie na starom Androide. Volanie API novšieho ako minSdk 26 (napríklad `LocalDate.ofInstant`, ktoré je až od API 34) by testy neodhalili, stráži ho lint (`NewApi`). Preto lint beží po každom kroku.
- Robolectric overí, že notifikácia vznikla so správnym textom, ale nie to, kedy ju skutočný Android doručí. Režim šetrenia batérie ju môže posunúť (pozri SPEC, 15 minút).
- Test overí, že sa zavolala vibrácia, nie že telefón naozaj zavibroval.
- Testy bežia v rovnakom časovom pásme, ako má tento počítač (`Europe/Bratislava`). Kód, ktorý by omylom čítal pásmo systému namiesto pásma z hodín, by preto neodhalili. Ani prepojenie produkčných hodín v `AppContainer.create` nemá vlastný test, testy používajú hodiny z `TestApp`.
- Plánovanie pri štarte appky (P4) automatický test nepokrýva, lebo `TestApp` ho vypína. Overuje ho ručná kontrola 9.3, druhý bod.
- Niektorí výrobcovia (Xiaomi, Huawei) obmedzujú úlohy na pozadí viac ako čistý Android.
- Robolectric neoverí farby stĺpcov grafu ani to, že akcia „+250 ml“ v skutočnej lište neotvorí appku. Oboje overuje ručná kontrola 9.3.
- Testy Compose vidia aj prvky s nulovou veľkosťou, TalkBack nie. Preto je popis pre čítačku na celom stĺpci, nie na výplni (G5).

## 10. Príkazy

Spúšťajú sa z koreňa repozitára. V PowerShelli sa namiesto `./gradlew` píše `.\gradlew.bat`.

| Účel | Príkaz |
|---|---|
| Build | `./gradlew assembleDebug` |
| Všetky testy | `./gradlew testDebugUnitTest` |
| Jeden test | `./gradlew testDebugUnitTest --tests "sk.vma.pitnyrezim.domain.ReminderScheduleTest"` |
| Lint (krok 7) | `./gradlew lintDebug` |
| Inštalácia na emulátor (iba ručne) | `./gradlew installDebug` |

Agent po každom kroku spustí build aj všetky testy a oba musia prejsť.

## 11. Kroky implementácie

Každý krok je jeden beh `/implement DESIGN.md <číslo kroku>`. Pred behom musí byť všetko commitnuté. Krok robí iba svoju časť, predošlé kroky berie ako hotové a končí so zelenými testami.

V stĺpci „Hotovo, keď“ znamená „zelené“, že `./gradlew assembleDebug`, `./gradlew testDebugUnitTest` aj `./gradlew lintDebug` skončia úspešne (lint bez chýb, varovania nevadia) a medzi testami sú všetky testy uvedené v kroku. Kritériá v zátvorke sú tie, ktorých automatické testy z tabuľky 9.2 musí krok obsahovať. Stĺpec „Stav“ prepíše človek po úspešnom behu na „hotový“.

| Krok | Obsah | Hotovo, keď | Stav |
|---|---|---|---|
| 1 | Gradle wrapper 9.6.0, `libs.versions.toml` s verziami z časti 3, modul `app`, manifest, téma, ikony (D10), `strings.xml` so všetkými textami z časti 7, `MainActivity` a `AppNavigation` s tromi prázdnymi obrazovkami, `robolectric.properties` zatiaľ iba so `sdk=36`. Test `AppNavigationTest`: appka štartuje na „Dnes“ a klepnutie na „História“ otvorí Históriu. | Zelené (`AppNavigationTest`). | hotový |
| 2 | Balík `domain`: `Drink`, `HydrationRules`, `Formatters`, `HistoryBuilder`, `ReminderSchedule` a testy `HydrationRulesTest`, `FormattersTest`, `HistoryBuilderTest`, `ReminderScheduleTest`. | Zelené a testy obsahujú všetky príklady z V1 až V5, `goalJustReached` z V6, C1, C2, H1 až H3, P1, P2, `shouldNotify` z P5 a F1 až F4 (doménové časti 1.1b, 1.1c, 1.2c, 1.4b, 2.1b, 3.1b, 4.1a až 4.1c). | hotový |
| 3 | Balík `data` (entita, DAO, databáza, oba repozitáre, prevod `DrinkEntry` na `Drink`), `android:allowBackup="false"` v manifeste (D2), `AppContainer` a `PitnyRezimApp` v rozsahu kroku 3 (časť 6), `testutil` (`MutableClock`, `TestApp`) a riadok `application=` v `robolectric.properties`. Testy `DrinkRepositoryTest`, `SettingsRepositoryTest`. | Zelené (1.1c v `DrinkRepositoryTest`, 1.2b, 1.3a, 3.1a, 4.2a a riadky V7, C3). | hotový |
| 4 | Obrazovka Dnes: `TodayViewModel`, `TodayScreen` (koreň s `testTag` `screen_today`), `enableEdgeToEdge()` v `MainActivity` (časť 7), `currentDateFlow`, `Haptics`, `VibratorHaptics`, `FakeHaptics`, `haptics` v `AppContainer`, povolenie `VIBRATE`. Testy `TodayViewModelTest`, `TodayScreenTest`. | Zelené (1.1a, 1.1b, 1.1d, 1.2a, 1.2c, 1.3b, 1.4a až 1.4c, 3.1c na obrazovke Dnes). | hotový |
| 5 | História a cieľ v Nastaveniach: `HistoryViewModel`, `HistoryScreen`, `SettingsViewModel` a `SettingsScreen` (korene s `testTag` `screen_history` a `screen_settings`) bez pripomienok (prepínač iba ukladá hodnotu). Posúvanie obsahu podľa časti 7 (aj na obrazovke Dnes). Testy `HistoryScreenTest`, `HistoryViewModelTest`, `SettingsScreenTest.goalButtonsLimits`, `SettingsScreenTest.fastDoubleTapAddsTwoSteps`. | Zelené (1.1d v Histórii, 3.1b, 3.1c v Histórii, 4.1a, 4.1c). | hotový |
| 6 | Jadro pripomienok: `ReminderNotifier`, `ReminderScheduler`, `ReminderWorker`, `notifier` a `reminderScheduler` v `AppContainer`, inicializácia WorkManagera podľa D9 (aj v `TestApp`), povolenie `POST_NOTIFICATIONS`. Testy `ReminderWorkerTest`, `ReminderSchedulerTest`. | Zelené (2.1a, 2.1c, 2.1e, 2.2a, 2.3a v ReminderWorkerTest a riadky P3, P4, P5, P10, P11). | hotový |
| 7 | Zapojenie pripomienok: `scheduleRemindersOnStart()` v `PitnyRezimApp` a jeho prázdna verzia v `TestApp`, `Log.w` v P11 a silnejší `ReminderWorkerTest.rerunDoesNotDuplicateChain` (9.2), prepínač plánuje a ruší (P4, P6), žiadosť o povolenie (P8), upozornenie v Nastaveniach (P9), debug tlačidlo. Testy `SettingsScreenTest.switchOffCancelsWork`, `SettingsScreenTest.warningWhenNotificationsDisabled`. | Zelené (2.3a, 2.3c) a `./gradlew lintDebug` skončí bez chýb. Potom človek prejde ručnú kontrolu 9.3. | hotový, čaká ručná kontrola 9.3 |
| 8 | Vylepšenia po kontrole kroku 7: P8 iba pri novom spustení aktivity, ochrana pred poškodeným súborom nastavení cez `AppContainer.settingsDataStore` (použije ho `create` aj `TestApp`), test obnovenia upozornenia P9 pri návrate. Testy `MainActivityTest.asksForPermissionOnlyOnFreshStart`, `SettingsScreenTest.warningRefreshesOnResume`, `SettingsRepositoryTest.corruptFileFallsBackToDefaults`. | Zelené (2.3b, 2.3c a riadok 4.2). | hotový, čaká ručná kontrola 9.3 |
| 9 | Vlastné množstvo: `MIN_AMOUNT_ML`, `MAX_AMOUNT_ML`, `isValidAmount` a `parseCustomAmount` v `HydrationRules` (V8, V10), kontrola v `DrinkRepository.add` podľa nového V8, `CustomAmountDialog` a tlačidlo „Iné množstvo“ na obrazovke Dnes, nové texty v `strings.xml`. `DrinkRepositoryTest.addRejectsOtherAmounts` sa upraví na príklady z nového V8. Testy z riadkov 1.5a až 1.5e. | Zelené (1.2b, 1.5a až 1.5e). | hotový |
| 10 | Pridanie z pripomienky: akcia „+250 ml“ v `ReminderNotifier.show` (P12), `ReminderNotifier.cancel`, `QuickAdd` a `quickAdd` v `AppContainer`, `AddWaterReceiver` a jeho zápis v manifeste (P13). Text akcie je existujúci reťazec `add_250`. Testy z riadkov 2.4a až 2.4c a P13. Navyše doplniť do `TodayScreenTest.customAmountInvalidDisablesAdd` platnú hodnotu s medzerami (riadok 1.5c). | Zelené (2.4a až 2.4c, riadok P13). | hotový |
| 11 | Graf v Histórii: `HistoryChart` (G2, G3), `Formatters.shortDayName` a `chartDescription` (F5, F6), `HistoryUiState` a `HistoryViewModel.state` namiesto `days` (časť 6), `WeekChart` nad zoznamom dní (G1, G4, G5, D11). Testy z riadkov 4.3a, 4.3b, 4.3c a 4.3e. `HistoryViewModelTest` sa prepíše z `days` na `state` (zber cez `vm.state.collect {}`, čítanie cez `state.value.days`), čo overuje, ostáva. Existujúce testy Histórie ostanú zelené vrátane `lastRowReachableInLandscape`. | Zelené (4.3a až 4.3c, 4.3e). Potom človek prejde nové body ručnej kontroly 9.3. | hotový, čaká ručná kontrola 9.3 |
| 12 | Silnejšie testy grafu: `HistoryScreenTest.chartColumnsFullHeightBarsAtBottom` a `HistoryScreenTest.goalLineFollowsGoal` (druhý riadok 4.3b, 4.3c v 9.2). Iba testy, produkčný kód sa nemení. Keďže kód už je správny, namiesto zlyhania pred kódom treba ukázať, že každý nový test zlyhá na zámerne pokazenej kópii kódu: výška stĺpca bez 160 dp, výplň zarovnaná hore, cieľ v grafe vždy 2 000 ml, vrch grafu počítaný iba z najväčšieho dňa. | Zelené (4.3b, 4.3c). | otvorený |

## 12. Riziká

| # | Riziko | Čo s tým |
|---|---|---|
| R1 | Kombinácia verzií z časti 3 bola pôvodne overená iba podľa dokumentácie. Prvý build v kroku 1 ukázal, že Compose 1.13, core 1.19 a navigation 2.10 nejdú s compileSdk 36. | compileSdk sa zvýšil na 37.2, targetSdk a SDK pre testy ostali 36. Ak build zlyhá kvôli ďalšej verzii, agent sa zastaví a popíše to v reporte. Verzia sa opraví v tomto dokumente, nie potichu v kóde. |
| R2 | Android môže pripomienku posunúť, najmä v režime šetrenia batérie. | Prijaté v SPEC (do 15 minút). Presné budíky zámerne nepoužívame (D5). |
| R3 | Ak by bežiaca úloha plánovala ďalšiu s `REPLACE`, zrušila by sama seba. | Pravidlo P4 predpisuje `APPEND_OR_REPLACE` z bežiacej úlohy a `KEEP` inde. |
| R4 | DataStore smie mať pre jeden súbor iba jednu inštanciu. | V produkcii jedna inštancia v `AppContainer.create`, v testoch nový dočasný súbor pre každý test. |
| R5 | Pri zmene letného času by jednoduchý výpočet minút mohol posunúť pripomienku o hodinu. | P3: oneskorenie sa počíta cez `ZonedDateTime`. |
| R6 | Receiver má po `goAsync()` iba približne 10 sekúnd, potom ho Android ukončí. | Zápis jedného záznamu trvá milisekundy. Ak by zlyhal, pripomienka ostane v lište a pohár sa dá pridať v appke (P13). |
