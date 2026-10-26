# SPEC – PAM Approve, verzia 1

Špecifikácia požiadaviek. Popisuje, čo aplikácia robí, nie ako je naprogramovaná (to je v [DESIGN.md](DESIGN.md)).

## Problém

Žiadosť o privilegovaný prístup na server čaká, kým sa schvaľovateľ dostane k počítaču, hoci samotné rozhodnutie trvá pár sekúnd a dalo by sa urobiť v telefóne.

## Používatelia a roly

- **Schvaľovateľ** – jediná rola v aplikácii. Vidí čakajúce žiadosti a ich detail, schvaľuje a zamieta ich biometriou, dostáva notifikácie a pozerá históriu.

Žiadateľ aplikáciu nepoužíva. Jeho žiadosti vo verzii 1 nahrádza tlačidlo **Simulovať žiadosť**, ktoré slúži na predvádzanie.

## Funkcie

Každá funkcia je jedna veta z pohľadu používateľa.

### 1. Žiadosti

- **1.1** Ako schvaľovateľ vidím zoznam čakajúcich žiadostí s menom žiadateľa, serverom a časom vytvorenia, najnovšie hore.
- **1.2** Ako schvaľovateľ otvorím žiadosť a vidím jej detail: žiadateľa, server, protokol, požadovanú dĺžku prístupu, dôvod a čas vytvorenia.
- **1.3** Ako schvaľovateľ schválim žiadosť po overení odtlačkom prsta alebo tvárou.
- **1.4** Ako schvaľovateľ zamietnem žiadosť po overení odtlačkom prsta alebo tvárou.

### 2. Upozornenia

- **2.1** Ako schvaľovateľ dostanem notifikáciu s vibráciou, keď príde nová žiadosť, aj keď aplikácia nie je otvorená.
- **2.2** Ako schvaľovateľ klepnem na notifikáciu a otvorí sa detail danej žiadosti.
- **2.3** Ako schvaľovateľ si pri predvádzaní vytvorím tlačidlom **Simulovať žiadosť** novú náhodnú žiadosť, ktorá príde o 10 sekúnd.

### 3. História

- **3.1** Ako schvaľovateľ vidím históriu vybavených žiadostí s výsledkom a časom rozhodnutia, najnovšie hore.
- **3.2** Ako schvaľovateľ vidím po zatvorení a opätovnom otvorení aplikácie rovnaké žiadosti a históriu ako predtým.

## Kritériá prijatia

Hotový testovací plán. Funkcia je hotová, keď sú splnené všetky jej body.

**1.1 Zoznam čakajúcich žiadostí**
- [ ] Po prvom spustení sú v zozname 3 ukážkové čakajúce žiadosti.
- [ ] Každá položka ukazuje meno žiadateľa, server a čas vytvorenia.
- [ ] Žiadosti sú zoradené od najnovšej.
- [ ] Keď nie je žiadna čakajúca žiadosť, zobrazí sa text „Žiadne čakajúce žiadosti“.

**1.2 Detail žiadosti**
- [ ] Klepnutie na položku otvorí detail so všetkými poliami: žiadateľ, server, protokol, dĺžka prístupu, dôvod, čas vytvorenia.
- [ ] Detail čakajúcej žiadosti má tlačidlá Schváliť a Zamietnuť.
- [ ] Detail vybavenej žiadosti tlačidlá nemá a ukazuje výsledok a čas rozhodnutia.
- [ ] Tlačidlo späť vráti používateľa na zoznam.

**1.3 Schválenie**
- [ ] Stlačenie Schváliť zobrazí systémový dialóg biometrie.
- [ ] Po úspešnom overení detail ukáže stav „Schválená“ a čas rozhodnutia, tlačidlá zmiznú a žiadosť sa presunie zo zoznamu čakajúcich do histórie.
- [ ] Po zrušení dialógu alebo neúspešnom overení ostane žiadosť čakajúca.
- [ ] Ak telefón nemá nastavenú biometriu, aplikácia zobrazí hlásenie a žiadosť sa nezmení.

**1.4 Zamietnutie**
- [ ] Rovnaké body ako pri 1.3, len s tlačidlom Zamietnuť a výsledným stavom „Zamietnutá“.

**2.1 Notifikácia**
- [ ] Na Androide 13 a novšom sa aplikácia pri prvom spustení opýta na povolenie notifikácií.
- [ ] Pri novej žiadosti sa zobrazí notifikácia „Nová žiadosť o prístup“ s textom „<žiadateľ> → <server>“ a telefón zavibruje.
- [ ] Notifikácia príde aj vtedy, keď je aplikácia na pozadí alebo zatvorená zo zoznamu posledných aplikácií.
- [ ] Ak sú notifikácie zakázané, nová žiadosť sa aj tak objaví v zozname.

**2.2 Otvorenie z notifikácie**
- [ ] Klepnutie na notifikáciu otvorí detail tej istej žiadosti a tlačidlo späť vedie na zoznam.
- [ ] Ak bola žiadosť medzitým vybavená, detail ukáže výsledok bez tlačidiel.
- [ ] Po rozhodnutí o žiadosti jej notifikácia zmizne.

**2.3 Simulácia**
- [ ] Na zozname čakajúcich žiadostí je tlačidlo Simulovať žiadosť.
- [ ] Po stlačení sa zobrazí hlásenie „Žiadosť príde o 10 s“ a o 10 sekúnd sa v zozname objaví nová žiadosť s náhodným žiadateľom, serverom a dôvodom.
- [ ] Tlačidlo sa dá stlačiť opakovane a každá žiadosť má vlastnú notifikáciu.

**3.1 História**
- [ ] Záložka História ukazuje vybavené žiadosti s výsledkom a časom rozhodnutia, najnovšie hore.
- [ ] Klepnutie na položku histórie otvorí jej detail bez tlačidiel.
- [ ] Keď je história prázdna, zobrazí sa text „Zatiaľ žiadne vybavené žiadosti“.

**3.2 Uchovanie dát**
- [ ] Po zatvorení a opätovnom spustení aplikácie sú čakajúce žiadosti aj história nezmenené.
- [ ] Ukážkové žiadosti sa pri ďalšom spustení nevytvoria znova.

## Obmedzenia

- Platforma: Android 8.0 (API 26) a novší, telefón aj emulátor.
- Technológie: Kotlin a Jetpack Compose.
- Jazyk rozhrania: slovenčina.
- Bez internetu: všetky dáta sú uložené lokálne v telefóne a aplikácia nepotrebuje sieť.
- Časy sa zobrazujú v miestnom časovom pásme telefónu.

## Mimo rozsahu (vo verzii 1 úmyselne nie)

- Napojenie na server, midPoint alebo Guacamole.
- Push notifikácie cez Firebase.
- Prihlasovanie, viac účtov, viac schvaľovateľov pre jednu žiadosť.
- Vytváranie žiadostí žiadateľmi.
- Zmena alebo vrátenie rozhodnutia.
- Expirácia žiadostí, dôvod zamietnutia.
- Ukončovanie aktívnych relácií, GPS, párovanie cez QR kód.
- iOS.

## Rozhodnuté otázky

| Otázka | Rozhodnutie |
|---|---|
| Vyžaduje biometriu aj zamietnutie? | Áno, rovnako ako schválenie. |
| Dá sa biometria nahradiť PIN kódom telefónu? | Nie. Bez nastavenej biometrie sa o žiadosti rozhodnúť nedá. |
| Dá sa rozhodnutie vrátiť? | Nie, rozhodnutie je konečné. |
| Odkiaľ prichádzajú žiadosti? | Z lokálneho simulátora. Pri prvom spustení sú v aplikácii 3 ukážkové žiadosti. |
| Prečo simulácia čaká 10 sekúnd? | Aby sa dalo odísť z aplikácie a ukázať, že notifikácia príde aj na pozadí. |
| Čo sa stane po rozhodnutí? | Používateľ ostane na detaile, ktorý ukáže výsledok. Späť vedie na zoznam. |

## Otvorené otázky

- Predpisuje vyučujúci technológiu, alebo je Kotlin s Jetpack Compose v poriadku?
- Stačí predvádzať na emulátore (biometria sa tam simuluje), alebo treba ukázať aplikáciu na fyzickom telefóne?
