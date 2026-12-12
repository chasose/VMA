# Pitný režim

Jednoduchá Android aplikácia, ktorá pomáha piť dosť vody počas dňa.

Predmet: Vývoj mobilných aplikácií, Matej Glombík

Ďalšie dokumenty: [SPEC.md](SPEC.md) (čo appka robí), [DESIGN.md](DESIGN.md) (ako bude postavená), [CLAUDE.md](CLAUDE.md) (pravidlá a príkazy pre agenta).

## Aký problém riešim

Ľudia počas dňa zabúdajú piť a večer nevedia povedať, koľko vody v ten deň naozaj vypili.

## Iniciatíva

Pomôcť používateľovi plniť denný cieľ pitia. Merateľný výsledok: po 4 týždňoch používania má používateľ v Histórii splnený cieľ aspoň 5 dní zo 7.

| Epic | Hlavná user story | Funkcie v SPEC |
|---|---|---|
| Zápis pitia | Ako používateľ chcem pridať pohár jedným klepnutím, aby zápis netrval dlhšie ako samotné napitie. | 1.1 až 1.5 |
| Pripomienky | Ako používateľ chcem, aby mi telefón cez deň pripomenul piť, aby mi pitie nevypadlo z hlavy ani pri práci. | 2.1 až 2.4 |
| Cieľ | Ako používateľ chcem nastaviť vlastný denný cieľ, aby zodpovedal tomu, koľko potrebujem. | 3.1 |
| História | Ako používateľ chcem vidieť posledný týždeň, aby bolo vidieť, či sa zlepšujem. | 4.1 až 4.3 |

## Kto sú moji používatelia

Študenti a ľudia, ktorí veľa času sedia pri počítači a chcú piť pravidelnejšie. Appku používa jeden človek na svojom telefóne, bez účtu a bez prihlasovania.

## Ako chcem problém vyriešiť (MVP)

Aplikácia s tromi obrazovkami:

1. **Dnes:** koľko vody je dnes vypitej, denný cieľ a percento splnenia. Tlačidlá +250 ml a +500 ml pridajú pohár jedným klepnutím, pre iný pohár je tlačidlo „Iné množstvo“ (50 až 1 000 ml). Pri omyle sa dá posledný záznam vrátiť. Keď sa cieľ splní, telefón krátko zavibruje.
2. **História:** stĺpcový graf posledných 7 dní s čiarou cieľa a pod ním zoznam dní s informáciou, či bol cieľ splnený.
3. **Nastavenia:** denný cieľ od 1 000 do 4 000 ml a zapnutie alebo vypnutie pripomienok.

Cez deň chodia pripomienky (notifikácie) o 10:00, 12:00, 14:00, 16:00, 18:00 a 20:00, ale iba vtedy, keď ešte nie je cieľ splnený. Pripomienka má tlačidlo „+250 ml“, ktoré pridá pohár bez otvorenia appky.

Merateľný cieľ: zapísať pohár vody je jedno klepnutie na obrazovke, ktorá sa otvorí ako prvá.

## Čo v MVP nebude (non-goals) a prečo

| Nebude | Prečo |
|---|---|
| Iné nápoje (káva, čaj) | Appka sleduje iba vodu, výber nápoja by zápis predĺžil. |
| Výpočet cieľa podľa váhy alebo športu | Odporúčania sa líšia, cieľ si každý nastaví sám. |
| Účet, cloud, synchronizácia medzi zariadeniami | Dáta patria jednému človeku na jednom telefóne, server by projekt zbytočne skomplikoval. |
| História, graf a štatistiky dlhšie ako 7 dní | Na kontrolu pitného režimu stačí posledný týždeň. |
| Widget, hodinky | Pekné rozšírenia, ale každé je samostatná časť systému Android navyše. |
| iOS | Appka je napísaná pre Android (Kotlin). |

## Funkcie telefónu, ktoré appka používa

| Funkcia | Na čo |
|---|---|
| Vibrácie | Krátka vibrácia pri splnení denného cieľa. |
| Notifikácie | Pripomienky pitia cez deň a tlačidlo „+250 ml“ priamo v pripomienke. |
| Úlohy na pozadí | Pripomienky chodia aj vtedy, keď appka nie je otvorená, aj po reštarte telefónu. |

Internet, GPS ani fotoaparát appka nepotrebuje.

## Aké technológie potrebujem

- Kotlin, Jetpack Compose a Material 3 na obrazovky
- Room (lokálna databáza) na záznamy o pití
- DataStore na nastavenia
- WorkManager a notifikácie na pripomienky
- Vibrácie telefónu pri splnení cieľa
- JUnit a Robolectric na automatické testy, ktoré bežia bez emulátora
- Android Studio, Android SDK, Git a GitHub

Presné verzie sú v [DESIGN.md](DESIGN.md).
