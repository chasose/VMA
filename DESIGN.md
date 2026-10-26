# DESIGN – PAM Approve, verzia 1

Návrh riešenia podľa [SPEC.md](SPEC.md): dátový model, rozhranie dátovej vrstvy, obrazovky a štruktúra projektu. Zatiaľ bez kódu. Implementácia začne až po schválení tohto dokumentu.

Stav: **návrh na schválenie**

## 1. Architektúra

Jedna Android aplikácia s jedným modulom `app`. Vrstvy idú zhora nadol: obrazovka → ViewModel → repository → databáza.

```mermaid
flowchart TD
    UI[Obrazovky: zoznam, detail] --> VM[ViewModely]
    VM --> REPO[AccessRequestRepository]
    REPO --> DB[(Room databáza)]
    UI --> BIO[Systémový dialóg biometrie]
    WORKER[SimulateRequestWorker] -->|nová žiadosť po 10 s| REPO
    WORKER --> NOTIF[Notifikácia]
    NOTIF -->|klepnutie otvorí detail| UI
```

- **Jeden zdroj pravdy je databáza.** Obrazovky sledujú dáta ako `Flow`, takže žiadosť, ktorú vloží simulátor na pozadí, sa v zozname objaví sama.
- **Repository je rozhranie.** Pri napojení na midPoint sa vymení iba jeho implementácia za REST klienta, obrazovky ostanú rovnaké.
- **Bez knižnice na vkladanie závislostí.** Trieda `Application` vytvorí databázu a repository raz a ViewModely aj worker si ich vezmú odtiaľ.

## 2. Dátový model

Jedna entita `AccessRequest`, tabuľka `access_request`.

| Pole | Typ | Popis a príklad |
|---|---|---|
| `id` | Long, primárny kľúč, autoincrement | Slúži aj ako ID notifikácie. |
| `requesterName` | String | „Peter Kováč“ |
| `targetServer` | String | „db-prod-01“ |
| `protocol` | enum: `SSH`, `RDP` | Spôsob pripojenia na server cez Guacamole. |
| `reason` | String | „Oprava zaseknutej nočnej zálohy“ |
| `durationMinutes` | Int | Požadovaná dĺžka prístupu: 30, 60, 120 alebo 240. |
| `createdAt` | Long, epoch ms | Čas vytvorenia. |
| `status` | enum: `PENDING`, `APPROVED`, `REJECTED` | Stav žiadosti. |
| `decidedAt` | Long, epoch ms, nepovinné | Čas rozhodnutia, prázdne kým je žiadosť čakajúca. |

Všetky polia okrem `decidedAt` sú povinné. Room ukladá enumy automaticky ako text.

```mermaid
stateDiagram-v2
    [*] --> PENDING: simulátor alebo ukážkové dáta
    PENDING --> APPROVED: Schváliť + biometria
    PENDING --> REJECTED: Zamietnuť + biometria
    APPROVED --> [*]
    REJECTED --> [*]
```

**Ukážkové dáta.** Pri vytvorení databázy (callback `onCreate`) sa vložia 3 čakajúce žiadosti. Callback beží iba raz, takže pri ďalšom spustení sa nevytvoria znova (kritérium 3.2).

| Žiadateľ | Server | Protokol | Dĺžka | Dôvod | Vytvorená |
|---|---|---|---|---|---|
| Peter Kováč | db-prod-01 | SSH | 60 min | Oprava zaseknutej nočnej zálohy | pred 5 min |
| Jana Horváthová | win-ad-01 | RDP | 30 min | Reset hesla servisného účtu | pred 20 min |
| Martin Tóth | app-prod-03 | SSH | 120 min | Kontrola logov po nasadení | pred 1 h |

**Simulované žiadosti** vznikajú náhodnou kombináciou hodnôt z pevných zoznamov (6 mien, 6 serverov, 6 dôvodov, protokol, dĺžka) s aktuálnym časom a stavom `PENDING`.

## 3. Rozhranie dátovej vrstvy

Verzia 1 nemá serverové API. Rozhraním je `AccessRequestRepository`.

| Operácia | Vstup | Správanie |
|---|---|---|
| `observePending` | – | Čakajúce žiadosti, najnovšie hore (podľa `createdAt`). |
| `observeHistory` | – | Vybavené žiadosti, najnovšie rozhodnuté hore (podľa `decidedAt`). |
| `observeById` | `id` | Jedna žiadosť pre detail, prázdne ak neexistuje. |
| `decide` | `id`, `APPROVED` alebo `REJECTED` | Nastaví stav a `decidedAt`, ale iba ak je žiadosť ešte `PENDING`. Vráti, či sa niečo zmenilo, takže dvojité klepnutie nič nepokazí. |
| `insert` | nová žiadosť | Uloží žiadosť a vráti jej `id`. Používa ho simulátor a ukážkové dáta. |

## 4. Obrazovky a navigácia

Navigation Compose s dvoma obrazovkami.

| Cesta | Obrazovka | Obsah | Funkcie |
|---|---|---|---|
| `requests` | Zoznam | Horná lišta „PAM Approve“, záložky **Čakajúce** a **História**, tlačidlo **Simulovať žiadosť** (iba na záložke Čakajúce), text pri prázdnom zozname. | 1.1, 2.3, 3.1 |
| `requests/{id}` | Detail | Šípka späť, štítok stavu, polia žiadosti. Pri čakajúcej žiadosti tlačidlá **Zamietnuť** a **Schváliť**, pri vybavenej výsledok a čas rozhodnutia. | 1.2, 1.3, 1.4, 2.2 |

```
+--------------------------------+     +--------------------------------+
| PAM Approve                    |     | <  Žiadosť o prístup           |
| [ Čakajúce (3) ]  [ História ] |     |                                |
+--------------------------------+     |  [ Čaká na rozhodnutie ]       |
| Peter Kováč              14:27 |     |                                |
| db-prod-01 · SSH · 60 min      |     |  Žiadateľ   Peter Kováč        |
+--------------------------------+     |  Server     db-prod-01         |
| Jana Horváthová          14:12 |     |  Protokol   SSH                |
| win-ad-01 · RDP · 30 min       |     |  Dĺžka      60 min             |
+--------------------------------+     |  Vytvorená  14:27              |
| Martin Tóth              13:32 |     |                                |
| app-prod-03 · SSH · 2 h        |     |  Dôvod                         |
+--------------------------------+     |  Oprava zaseknutej nočnej      |
|                                |     |  zálohy                        |
|          [ + Simulovať žiadosť]|     |                                |
+--------------------------------+     |  [ Zamietnuť ]    [ Schváliť ] |
                                       +--------------------------------+
```

Formáty:

- Čas: dnes iba „14:27“, inak „24. 10. 14:27“.
- Dĺžka: do 60 minút „30 min“ a „60 min“, inak v hodinách „2 h“ a „4 h“.
- Stav: „Čaká na rozhodnutie“, „Schválená“, „Zamietnutá“.

**Otvorenie z notifikácie.** Detail má deep link `pamapprove://requests/{id}`. Notifikácia ho otvorí cez `TaskStackBuilder`, takže pod detailom je zoznam a tlačidlo späť vedie naň (kritérium 2.2).

## 5. Tok rozhodnutia

Schválenie aj zamietnutie idú rovnakým tokom, líšia sa iba výsledným stavom.

1. Používateľ klepne na **Schváliť** alebo **Zamietnuť**.
2. Aplikácia overí, či má telefón nastavenú silnú biometriu (`BIOMETRIC_STRONG`). Ak nie, zobrazí hlásenie „Na telefóne nie je nastavený odtlačok prsta ani tvár“ a skončí.
3. Zobrazí systémový dialóg `BiometricPrompt` s titulkom „Schváliť žiadosť“ alebo „Zamietnuť žiadosť“, podtitulkom „<žiadateľ> → <server>“ a tlačidlom „Zrušiť“.
4. Po úspešnom overení zavolá `decide` a zruší notifikáciu tejto žiadosti. Detail sa sám prekreslí na nový stav.
5. Pri zrušení alebo chybe sa nemení nič. Nerozpoznaný prst rieši systém sám a dovolí skúsiť znova.

`BiometricPrompt` potrebuje `FragmentActivity`, preto z nej dedí `MainActivity`.

Rozhodnutie sa vo verzii 1 nikam neodosiela, takže sa nepodpisuje. Pri napojení na server ho podpíše kľúč z Android Keystore, ktorý odomkne práve biometria.

## 6. Notifikácie a simulácia

- **Kanál** „Žiadosti o prístup“ s vysokou dôležitosťou (notifikácia vyskočí na obrazovke) a zapnutou vibráciou. Vytvorí sa pri štarte aplikácie.
- **Povolenie notifikácií** si aplikácia na Androide 13 a novšom vypýta pri spustení, ak ho ešte nemá. Po dvoch odmietnutiach sa systém už nepýta. Bez povolenia aplikácia funguje ďalej, len bez notifikácií.
- **Simulácia.** Tlačidlo Simulovať naplánuje cez WorkManager jednorazovú úlohu s oneskorením 10 s a zobrazí hlásenie „Žiadosť príde o 10 s“. Úloha vygeneruje žiadosť, uloží ju a zobrazí notifikáciu. WorkManager je tu preto, že úloha dobehne aj po zatvorení aplikácie, obyčajná korutina by zanikla.
- **Notifikácia** má titulok „Nová žiadosť o prístup“ a text „<žiadateľ> → <server>“. Po klepnutí zmizne a otvorí detail. Jej ID je `id` žiadosti, takže každá žiadosť má vlastnú notifikáciu.
- Ukážkové dáta notifikáciu nevyvolajú.

Povolenia v manifeste: `USE_BIOMETRIC`, `POST_NOTIFICATIONS`, `VIBRATE`. `INTERNET` aplikácia nepotrebuje.

## 7. Štruktúra projektu

Balík `sk.vma.pamapprove`.

```
VMA/
├── PROJECT.md, SPEC.md, DESIGN.md, README.md
├── settings.gradle.kts, build.gradle.kts
├── gradle/libs.versions.toml          verzie knižníc na jednom mieste
└── app/src/
    ├── main/java/sk/vma/pamapprove/
    │   ├── PamApproveApp.kt           Application: databáza, repository, kanál notifikácií
    │   ├── MainActivity.kt            hostí navigáciu
    │   ├── data/                      entita, DAO, databáza, repository, ukážkové dáta, generátor
    │   ├── notifications/             zobrazenie notifikácie, úloha simulácie
    │   ├── security/                  biometria
    │   └── ui/                        navigácia, zoznam, detail, spoločné prvky, téma
    ├── test/                          unit testy
    └── androidTest/                   test databázy
```

Texty rozhrania sú v `res/values/strings.xml`, nie natvrdo v kóde.

## 8. Testovanie

- **Unit testy:** generátor žiadostí, formátovanie času a dĺžky.
- **Test databázy:** `decide` zmení iba čakajúcu žiadosť, zoznamy sú správne zoradené.
- **Ručne podľa kritérií v SPEC.md** na emulátore. Biometria sa v emulátore nastaví v Nastavenia → Zabezpečenie (PIN a odtlačok) a počas dialógu sa simuluje cez Extended controls → Fingerprint.

## 9. Plán implementácie

Po funkciách, nie všetko naraz. Po každom kroku sa overia kritériá zo SPEC.md a urobí sa commit.

| Krok | Obsah | Funkcie |
|---|---|---|
| 1 | Projekt v Gradle, téma, navigácia s dvoma prázdnymi obrazovkami, `.gitignore` | – |
| 2 | Databáza, repository, ukážkové dáta, záložka Čakajúce | 1.1, 3.2 |
| 3 | Detail žiadosti | 1.2 |
| 4 | Rozhodnutie zatiaľ bez biometrie, záložka História | 3.1 |
| 5 | Biometria pred rozhodnutím | 1.3, 1.4 |
| 6 | Simulácia, notifikácia, otvorenie z notifikácie | 2.1, 2.2, 2.3 |

## 10. Riziká

- **Tvár ako slabá biometria.** Na niektorých telefónoch je odomknutie tvárou zaradené ako slabá biometria a `BIOMETRIC_STRONG` ho nepovolí. Odtlačok prsta funguje všade a prechod na `BIOMETRIC_WEAK` je zmena jednej hodnoty.
- **Obmedzenia výrobcov.** Niektorí výrobcovia (Xiaomi, Huawei) brzdia úlohy na pozadí, takže notifikácia zo zatvorenej aplikácie môže prísť neskôr. Na predvádzanie je lepší emulátor alebo telefón Pixel.
