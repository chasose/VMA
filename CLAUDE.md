# Pitný režim

Android appka na sledovanie pitného režimu. Čo má robiť, je v [SPEC.md](SPEC.md), ako je postavená, je v [DESIGN.md](DESIGN.md). Pri rozpore platí SPEC.md.

## Prostredie

- Windows 11. Agent používa Git Bash (`./gradlew`), v PowerShelli sa píše `.\gradlew.bat`.
- JDK 25 z Android Studia: `JAVA_HOME=C:\Program Files\Android\Android Studio\jbr`.
- Android SDK: `ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk`. Cesta je aj v `local.properties` (`sdk.dir`), ktorý sa necommituje.
- Ak v repozitári ešte nie je `gradlew`, vytvorí sa raz: stiahnuť `https://services.gradle.org/distributions/gradle-9.6.0-bin.zip` do dočasného priečinka mimo repozitára a spustiť `gradle wrapper --gradle-version 9.6.0`.

## Príkazy

| Účel | Príkaz |
|---|---|
| Build | `./gradlew assembleDebug` |
| Všetky testy | `./gradlew testDebugUnitTest` |
| Jeden test | `./gradlew testDebugUnitTest --tests "sk.vma.pitnyrezim.domain.ReminderScheduleTest"` |
| Lint | `./gradlew lintDebug` |
| Inštalácia na emulátor | `./gradlew installDebug` (iba pri ručnej kontrole) |

## Ako sa pracuje

- Implementuje sa po krokoch z DESIGN.md, časť 11: `/implement DESIGN.md <číslo kroku>`. Jeden beh je jeden krok.
- Pred každým behom musí byť pracovný strom čistý, všetko commitnuté.
- Najprv test, potom kód: nový test sa spustí a musí zlyhať, až potom sa píše kód. Výstup tohto zlyhania patrí do reportu. Neplatí pre krok 1, kde build ešte neexistuje.
- Na konci kroku musia prejsť `./gradlew assembleDebug`, `./gradlew testDebugUnitTest` aj `./gradlew lintDebug` (bez chýb). Lint stráži API novšie ako minSdk 26, ktoré testy na JVM neodhalia. Testy sa nevypínajú ani nemažú.
- Ručnú kontrolu z DESIGN.md, časť 9.3, robí človek. Agent ju v reporte uvedie ako čakajúcu.

## Pravidlá

- Agent nemení PROJECT.md, SPEC.md ani DESIGN.md. Keď v nich nájde rozpor alebo niečo chýba, zastaví sa a napíše to do reportu.
- Verzie a knižnice sú iba tie z DESIGN.md, časť 3. Nič sa nepridáva ani neaktualizuje.
- Verejné signatúry z DESIGN.md, časť 6, sa nemenia. Ak sa krok nedá urobiť podľa dokumentu (napríklad verzia z časti 3 nejde zostaviť), agent sa zastaví a v reporte popíše, čo nejde a čo navrhuje. Opraví sa to v DESIGN.md a krok sa spustí znova.
- Čas sa číta iba z `Clock` v `AppContainer`, nikdy priamo cez `System.currentTimeMillis()` alebo `LocalDate.now()` bez hodín.
- Logika, ktorá počíta, patrí do balíka `domain` a nesmie importovať nič z `android.*` ani `androidx.*`.
- Pevné texty rozhrania sú v `res/values/strings.xml` presne podľa DESIGN.md, časť 7. Texty s číslami skladá `Formatters`.
- Appka nemá povolenie `INTERNET` a nič neposiela von.
- Do gitu nepatria `build/`, `.gradle/`, `.idea/` ani `local.properties`.
- Agent necommituje a nepushuje, to robí človek.
