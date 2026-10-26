# PAM Approve

Mobilná aplikácia pre Android na schvaľovanie žiadostí o privilegovaný prístup (Privileged Access Management).

Predmet: Vývoj mobilných aplikácií · Matej Glombík

Podrobnosti: [SPEC.md](SPEC.md) (čo appka robí) · [DESIGN.md](DESIGN.md) (ako bude postavená)

## Aký problém riešim

Žiadosť o privilegovaný prístup na server čaká, kým sa schvaľovateľ dostane k počítaču, hoci samotné rozhodnutie trvá pár sekúnd a dalo by sa urobiť v telefóne.

## Kto sú moji používatelia

- **Schvaľovateľ** – správca IT, vedúci tímu alebo bezpečnostný pracovník zodpovedný za konkrétne servery. Má aplikáciu v telefóne, dostáva do nej žiadosti a rozhoduje o nich. Je to jediný používateľ aplikácie.
- **Žiadateľ** – administrátor alebo vývojár, ktorý potrebuje dočasný prístup na server. Aplikáciu nepoužíva. V MVP jeho žiadosti nahrádza simulátor priamo v aplikácii.

## Ako chcem problém vyriešiť (MVP)

Aplikácia, ktorá:

1. zobrazí zoznam čakajúcich žiadostí (kto žiada, na aký server, na ako dlho a prečo),
2. v detaile žiadosti ponúkne tlačidlá **Schváliť** a **Zamietnuť**,
3. každé rozhodnutie potvrdí biometriou (odtlačok prsta alebo tvár),
4. pri novej žiadosti upozorní notifikáciou s vibráciou,
5. uchová históriu vybavených žiadostí.

Žiadosti sú uložené lokálne v telefóne. Nové žiadosti vytvára tlačidlo **Simulovať žiadosť**, ktoré v MVP nahrádza server.

## Čo v MVP nebude (non-goals) a prečo

| Nebude | Prečo |
|---|---|
| Napojenie na midPoint, Guacamole ani vlastný server | Backend je samostatný systém a predmet je o mobilnej časti. Dátová vrstva je za rozhraním, takže sa dá neskôr vymeniť bez zmeny obrazoviek. |
| Push notifikácie cez Firebase | Vyžadujú server a konfiguráciu účtu. Lokálna notifikácia ukáže na telefóne rovnaké správanie. |
| Prihlasovanie a viac účtov | Telefón patrí jednému schvaľovateľovi a biometria overí, že rozhoduje jeho majiteľ. |
| Vytváranie žiadostí žiadateľmi | To je úloha webového portálu PAM systému, nie mobilnej aplikácie schvaľovateľa. |
| Zmena alebo vrátenie rozhodnutia | Pridalo by ďalšie stavy. Odobratie už schváleného prístupu patrí do PAM systému, nie do telefónu. |
| Expirácia žiadostí, dôvod zamietnutia | Pridali by ďalšie stavy a obrazovky, ktoré na overenie nápadu nie sú potrebné. |
| Ukončovanie aktívnych relácií, GPS, párovanie cez QR kód | Užitočné rozšírenia, ktoré by však MVP zbytočne nafúkli. |
| iOS | Kotlin a Jetpack Compose sú pre Android, vývoj pre iOS by vyžadoval Mac a Xcode. |

## Aké technológie potrebujem

| Oblasť | Technológia |
|---|---|
| Jazyk | Kotlin |
| Používateľské rozhranie | Jetpack Compose, Material 3, Navigation Compose |
| Lokálne dáta | Room (SQLite) |
| Biometria | AndroidX Biometric (`BiometricPrompt`) |
| Notifikácie a vibrácia | `NotificationCompat`, notifikačný kanál s vibráciou |
| Oneskorená simulácia žiadosti | WorkManager |
| Nástroje | Android Studio, Android SDK, emulátor alebo telefón s Androidom 8.0+, Git a GitHub |
