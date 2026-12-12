# SPEC – Pitný režim, verzia 1

Čo aplikácia robí a podľa čoho sa pozná, že je hotová. Ako je postavená, opisuje [DESIGN.md](DESIGN.md). Ak si dokumenty v niečom odporujú, platí tento SPEC.

## Problém

Ľudia počas dňa zabúdajú piť a večer nevedia povedať, koľko vody v ten deň naozaj vypili.

## Používatelia a roly

Jedna rola: **používateľ**. Appku má na svojom telefóne, zapisuje vypitú vodu, nastavuje si cieľ a dostáva pripomienky. Nemá účet ani prihlásenie.

## Funkcie

Každá funkcia je jedna veta z pohľadu používateľa.

### 1. Dnes

- **1.1** Ako používateľ vidím dnešné množstvo vypitej vody, denný cieľ a percento splnenia.
- **1.2** Ako používateľ pridám vodu jedným klepnutím na tlačidlo +250 ml alebo +500 ml.
- **1.3** Ako používateľ vrátim posledný dnešný záznam, keď ho pridám omylom.
- **1.4** Ako používateľ zistím, že mám splnený denný cieľ, lebo telefón krátko zavibruje a appka to napíše.
- **1.5** Ako používateľ pridám vlastné množstvo od 50 do 1 000 ml, keď pijem z iného pohára.

### 2. Pripomienky

- **2.1** Ako používateľ dostanem cez deň pripomienku napiť sa, ak ešte nemám splnený cieľ.
- **2.2** Ako používateľ klepnem na pripomienku a otvorí sa obrazovka Dnes.
- **2.3** Ako používateľ si pripomienky vypnem alebo zapnem v Nastaveniach.
- **2.4** Ako používateľ pridám 250 ml priamo z pripomienky tlačidlom „+250 ml“, bez otvorenia appky.

### 3. Nastavenia

- **3.1** Ako používateľ si nastavím denný cieľ od 1 000 do 4 000 ml.

### 4. História

- **4.1** Ako používateľ vidím posledných 7 dní s množstvom vody a s tým, či bol cieľ splnený.
- **4.2** Ako používateľ mám po zatvorení appky aj po reštarte telefónu všetky záznamy a nastavenia v rovnakom stave ako predtým.
- **4.3** Ako používateľ vidím v Histórii stĺpcový graf posledných 7 dní s čiarou cieľa, aby bolo na prvý pohľad vidieť, ako sa mi darí.

## Akceptačné kritériá

Ak nie je napísané inak, cieľ je 2 000 ml a pripomienky sú zapnuté. Texty v úvodzovkách musia byť v appke presne takto.

**1.1 Dnešný stav**
- **1.1a** Pri prvom spustení obrazovka Dnes ukáže „0 ml“ a „z 2 000 ml (0 %)“.
- **1.1b** Dnes sú záznamy 250 ml a 500 ml. Obrazovka ukáže „750 ml“ a „z 2 000 ml (37 %)“.
- **1.1c** Záznam zo včera z 23:59 sa do dnešného súčtu nepočíta, záznam z dnešnej 00:00 sa počíta.
- **1.1d** Keď je appka otvorená cez polnoc, obrazovka Dnes ukáže „0 ml“ najneskôr 1 minútu po polnoci.

**1.2 Pridanie vody**
- **1.2a** Dnes je 750 ml. Po stlačení „+250 ml“ obrazovka ukáže „1 000 ml“ a „z 2 000 ml (50 %)“.
- **1.2b** Po stlačení „+500 ml“ pribudne presne jeden záznam s množstvom 500 ml a časom stlačenia.
- **1.2c** Dnes je 2 500 ml. Obrazovka ukáže „z 2 000 ml (125 %)“ a ukazovateľ priebehu je plný.

**1.3 Vrátenie záznamu**
- **1.3a** Dnes sú záznamy 250 ml z 8:00 a 500 ml z 9:00. Po stlačení „Vrátiť posledný“ ostane „250 ml“.
- **1.3b** Keď dnes nie je žiadny záznam, tlačidlo „Vrátiť posledný“ je neaktívne, aj keď existujú záznamy zo včera.

**1.4 Splnený cieľ**
- **1.4a** Dnes je 1 750 ml. Po stlačení „+250 ml“ telefón raz zavibruje na 300 ms a zobrazí sa „Denný cieľ splnený“.
- **1.4b** Dnes je 2 000 ml. Po stlačení „+250 ml“ telefón nezavibruje, lebo cieľ už bol splnený.
- **1.4c** Dnes je 2 000 ml. Po vrátení záznamu 250 ml text „Denný cieľ splnený“ zmizne. Po ďalšom „+250 ml“ telefón znova zavibruje.

**1.5 Vlastné množstvo**
- **1.5a** Pod tlačidlami „+250 ml“ a „+500 ml“ je tlačidlo „Iné množstvo“. Otvorí okno s nadpisom „Iné množstvo“, poľom „Množstvo v ml“ a tlačidlami „Pridať“ a „Zrušiť“.
- **1.5b** Dnes je 750 ml. Po zadaní 330 a stlačení „Pridať“ sa okno zavrie a obrazovka ukáže „1 080 ml“ a „z 2 000 ml (54 %)“.
- **1.5c** Pridať sa dá iba celé číslo od 50 do 1 000. Pri prázdnom poli je „Pridať“ neaktívne. Pri hodnote 49, 1001 alebo „abc“ je „Pridať“ neaktívne a pod poľom je text „Zadaj číslo od 50 do 1 000.“
- **1.5d** „Zrušiť“ zavrie okno a nič nepridá.
- **1.5e** Vlastné množstvo je bežný záznam: dá sa vrátiť cez „Vrátiť posledný“ a platí preň 1.4. Dnes je 1 800 ml, po pridaní 200 ml telefón raz zavibruje a zobrazí sa „Denný cieľ splnený“.

**2.1 Pripomienka**
- **2.1a** Je 9:30 a dnes je 500 ml. O 10:00, najneskôr o 10:15, príde notifikácia s nadpisom „Čas napiť sa“ a textom „Dnes zatiaľ 500 z 2 000 ml.“
- **2.1b** Pripomienky chodia o 10:00, 12:00, 14:00, 16:00, 18:00 a 20:00. Po 20:00 je ďalšia nasledujúci deň o 10:00.
- **2.1c** Keď je dnešný cieľ splnený, v čase pripomienky žiadna notifikácia nepríde.
- **2.1d** Pripomienky chodia aj po zatvorení appky a po reštarte telefónu.
- **2.1e** Nová pripomienka nahradí predošlú, takže v lište je vždy najviac jedna.

**2.2 Otvorenie z pripomienky**
- **2.2a** Klepnutie na pripomienku otvorí appku na obrazovke Dnes a pripomienka z lišty zmizne.

**2.3 Zapnutie a vypnutie**
- **2.3a** Po vypnutí prepínača „Pripomienky“ nepríde žiadna pripomienka, kým ho používateľ znova nezapne.
- **2.3b** Na Androide 13 a novšom sa appka pri prvom spustení opýta na povolenie notifikácií.
- **2.3c** Keď sú notifikácie pre appku v systéme zakázané a pripomienky sú zapnuté, v Nastaveniach je text „Notifikácie sú v systéme zakázané, pripomienky nebudú chodiť.“

**2.4 Pridanie z pripomienky**
- **2.4a** Pripomienka má tlačidlo „+250 ml“. Dnes je 500 ml. Po klepnutí naň sa appka neotvorí, pripomienka z lišty zmizne a po otvorení appky je na obrazovke Dnes „750 ml“.
- **2.4b** Dnes je 1 750 ml. Po klepnutí na „+250 ml“ v pripomienke telefón nezavibruje. Po otvorení appky je na obrazovke Dnes „Denný cieľ splnený“.
- **2.4c** Záznam má čas klepnutia. Pripomienka z 20:00, na ktorú používateľ klepne o 0:10, pridá 250 ml k novému dňu.

**3.1 Denný cieľ**
- **3.1a** Pri prvom spustení je cieľ 2 000 ml.
- **3.1b** Tlačidlá mínus a plus menia cieľ po 250 ml. Pri 1 000 ml je mínus neaktívne, pri 4 000 ml je plus neaktívne.
- **3.1c** Zmena cieľa sa hneď prejaví na obrazovke Dnes aj v Histórii a telefón pri nej nezavibruje.

**4.1 História**
- **4.1a** História má presne 7 riadkov, dnes a 6 predošlých dní, najnovší hore. Prvé dva riadky sú „Dnes“ a „Včera“, ostatné majú tvar ako „Po 7. 12.“.
- **4.1b** Deň bez záznamu má „0 ml“.
- **4.1c** Deň, ktorého súčet je aspoň taký ako aktuálny cieľ, má označenie „Splnené“.

**4.2 Uloženie dát**
- **4.2a** Po zatvorení appky a po reštarte telefónu sú záznamy, cieľ aj nastavenie pripomienok rovnaké ako predtým.

**4.3 Graf**
- **4.3a** Nad zoznamom dní je graf so 7 stĺpcami, najstarší deň vľavo, dnes vpravo. Pod každým stĺpcom je skratka dňa (Po, Ut, St, Št, Pi, So, Ne).
- **4.3b** Výška stĺpca zodpovedá množstvu vody v ten deň, deň s 0 ml nemá stĺpec. Vodorovná čiara ukazuje aktuálny cieľ.
- **4.3c** Pri cieli 2 000 ml a najväčšom dni 1 500 ml je čiara cieľa na vrchu grafu a stĺpec 1 500 ml má tri štvrtiny výšky. Keď má niektorý deň 3 000 ml, jeho stĺpec siaha po vrch grafu a čiara cieľa je v dvoch tretinách výšky.
- **4.3d** Stĺpec dňa so splneným cieľom má tmavšiu farbu ako stĺpec dňa, v ktorom cieľ splnený nebol.
- **4.3e** Čítačka obrazovky pri každom stĺpci prečíta deň a množstvo, napríklad „Dnes: 750 ml“ alebo „Ne 6. 12.: 2 000 ml, splnené“.

## Obmedzenia

- Android 8.0 (API 26) a novší, telefón aj emulátor.
- Kotlin a Jetpack Compose.
- Jazyk rozhrania: slovenčina.
- Appka nepotrebuje internet ani účet, všetky dáta sú iba v telefóne.
- Čas a dátum sa riadia časovým pásmom telefónu.

## Mimo rozsahu (vo verzii 1 úmyselne nie)

- Iné nápoje ako voda (káva, čaj).
- Výpočet cieľa podľa váhy alebo športu.
- Účet, cloud, synchronizácia, export dát.
- História, graf a štatistiky dlhšie ako 7 dní.
- Widget na ploche, hodinky.
- iOS a iné jazyky ako slovenčina.

## Rozhodnuté otázky

| Otázka | Rozhodnutie |
|---|---|
| Kedy začína nový deň? | O 00:00 podľa času v telefóne. Deň je kalendárny deň od 00:00 do 23:59. |
| Ako sa zaokrúhľuje percento? | Nadol na celé číslo. 750 z 2 000 ml je 37 %. Percento môže byť nad 100. |
| Kedy chodia pripomienky? | V pevných časoch 10, 12, 14, 16, 18 a 20 hodín. Nie podľa času posledného pohára, aby boli predvídateľné. |
| Musí pripomienka prísť presne na minútu? | Nie. Android ich kvôli šetreniu batérie môže posunúť, oneskorenie do 15 minút je v poriadku. |
| S akým cieľom sa porovnáva história? | S aktuálnym cieľom. Cieľ sa k jednotlivým dňom neukladá. |
| Ktoré záznamy sa dajú vrátiť? | Iba dnešné, vždy ten najnovší. Opakovaným stláčaním sa vracajú ďalšie dnešné záznamy. |
| Kedy telefón zavibruje? | Iba keď pridanie vody posunie dnešný súčet z menej ako cieľ na cieľ alebo viac. Zmena cieľa ani vrátenie záznamu nevibrujú. |
| Aké množstvá sa dajú pridať? | Tlačidlami 250 ml a 500 ml, cez „Iné množstvo“ celé číslo od 50 do 1 000 ml, z pripomienky 250 ml. |
| Zavibruje telefón pri pridaní z pripomienky? | Nie. Android appkám na pozadí vibrácie väčšinou nedovolí. Potvrdením je, že pripomienka z lišty zmizne, a splnený cieľ ukáže appka po otvorení. |
| Podľa čoho sa určuje výška grafu? | Vrch grafu je väčšie z dvoch čísel: cieľ alebo najväčší súčet dňa v grafe. |

## Otvorené otázky

Žiadne.
