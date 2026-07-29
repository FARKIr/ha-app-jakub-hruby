# HA Dash

Nativní Android aplikace (Kotlin + Jetpack Compose), která se připojí k Home Assistantu
přes **IP adresu a long-lived access token** a zobrazí **vlastní dashboard** – jen ty
entity, tlačítka a grafy, které si sám vybereš. Vzhled je celý konfigurovatelný přímo
v aplikaci: barvy, písmo, tvar karet, pozadí, mezery, ikony.

Aplikace je nadstavba nad Home Assistantem, ne jeho náhrada – všechno ovládání jde
přes oficiální REST a WebSocket API.

---

## Rychlý start

1. **Vytvoř si token v Home Assistantu**
   Profil (klik na své jméno vlevo dole) → záložka *Zabezpečení* → dole
   *Dlouhodobé přístupové tokeny* → **Vytvořit token**. Zkopíruj si ho, zobrazí se jen jednou.

2. **Otevři projekt v Android Studiu**
   `File → Open…` a vyber složku s tímto projektem. Android Studio (Ladybug / 2024.2.1
   nebo novější) si samo stáhne Gradle 8.9, Android Gradle Plugin 8.7.3 a SDK 35.

3. **Spusť na telefonu** (`Run ▶`) a v úvodní obrazovce vyber způsob připojení:

   **Místní síť**
   - IP adresa nebo doména – např. `192.168.1.10` nebo `ha.mojedomena.cz`
   - Port – standardně `8123`
   - HTTPS – zapni, pokud jede HA přes TLS

   **Nabu Casa Cloud** ([nabucasa.com](https://www.nabucasa.com/), [návod](https://www.nabucasa.com/config/remote/))
   - Stačí adresa typu `neco.ui.nabu.casa` – najdeš ji v HA v *Nastavení →
     Home Assistant Cloud → Vzdálený přístup*
   - Port ani HTTPS se nenastavují, cloud jede vždy přes `https` na portu 443

   Do obou variant patří token z kroku 1 (je stejný). Pod formulářem je vidět
   výsledná adresa, na kterou se aplikace připojí, a tlačítko *Otestovat* ověří
   spojení dřív, než se cokoli uloží.

### Jak se skládá adresa

| Co zadáš | Výsledek |
|---|---|
| `192.168.1.10`, port 8123 | `http://192.168.1.10:8123` |
| `10.0.0.5:8443` | `http://10.0.0.5:8443` (port v adrese má přednost) |
| `https://ha.domena.cz` | `https://ha.domena.cz` (standardní port 443) |
| `neco.ui.nabu.casa` v režimu Cloud | `https://neco.ui.nabu.casa` |

Adresa se dá vložit i jako celé URL včetně cesty (`https://neco.ui.nabu.casa/lovelace/0`),
schéma i cesta se odstraní.

4. **Postav si dashboard** – ikona tužky vpravo nahoře zapne režim úprav,
   pak *Přidat kartu*.

## Build z příkazové řádky

```bash
./gradlew assembleDebug      # APK v app/build/outputs/apk/debug/
./gradlew installDebug       # rovnou nainstaluje na připojený telefon
./gradlew assembleRelease    # release build (podepiš si vlastním klíčem)
```

Požadavky: JDK 17+ (Android Studio ho má vlastní), Android SDK 35, minSdk 26 (Android 8.0).

---

## Typy karet

| Karta | K čemu je |
|---|---|
| **Entita** | Ikona, název a stav – univerzální dlaždice, svisle i vodorovně |
| **Přepínač** | Zapnout/vypnout jedním klepnutím (světla, zásuvky, `input_boolean`) |
| **Tlačítko** | Zavolá libovolnou službu (`script.turn_on`, scény, vlastní JSON data) |
| **Světlo** | Jas, teplota bílé, barevné předvolby, obarvení karty podle světla |
| **Posuvník** | `number`, `input_number`, hlasitost, jas, pozice žaluzií |
| **Budík** | Oblouk / kruh / půlkruh / pruh, volitelné barevné zóny podle prahů |
| **Statistika** | Velká hodnota, trend za zvolené období a mini graf |
| **Graf** | Historie jedné i více entit – čára, plocha, sloupce, schody |
| **Přehled** | Kompaktní mřížka více entit najednou |
| **Termostat** | Cílová a aktuální teplota, přepínání režimů |
| **Žaluzie** | Nahoru / stop / dolů + posuvník pozice |
| **Přehrávač** | Obal alba, předchozí/přehrát/další, hlasitost |
| **Počasí** | Aktuální stav, teplota, vlhkost, vítr, tlak |
| **Kamera** | Snímek z kamery s nastavitelným obnovováním |
| **Text** | Vlastní poznámka |
| **Nadpis** | Rozdělení dashboardu na sekce |

Každá karta má navíc vlastní nadpis, šířku (1–4 sloupce), volitelnou vlastní barvu
a možnost přebít globální styl karet.

### Rozsahy se zadávají číslem

U budíku, posuvníku i grafu se minimum a maximum píše přímo jako číslo – žádný
posuvník s pevným stropem. Klidně 0 až 15 000 W nebo −273 až 100 °C. U grafu jde
navíc pevně nastavit spodní i horní hranici osy Y (prázdné = automaticky) a výšku
v dp. U budíku se stejným způsobem zadávají i hranice barevných zón.

### Ochrana proti nechtěnému spuštění

Karta přepínače ve výchozím stavu reaguje **jen na samotný spínač** – klepnutí
kamkoli jinam otevře detail entity. Při rolování tak nejde omylem zhasnout světlo
nebo vypnout kotel. Pokud ti vyhovuje původní chování, přepni v editoru
*Přepínat jen spínačem* zpět.

Přepínač i tlačítko se navíc dají zamknout:

| Zámek | Chování |
|---|---|
| Bez zámku | Reaguje hned |
| Potvrzení | Zeptá se dialogem |
| Podržení | Krátké klepnutí jen napoví, spustí až podržení prstu |
| PIN kód | Vyžádá si PIN nastavený v *Nastavení → Zabezpečení* |

Zamčená karta má u sebe ikonku zámku. Stejným PINem jde zamknout i režim úprav,
aby ti nikdo nepřeházel dashboard.

## Upozornění na hodnoty

V *Nastavení → Upozornění na hodnoty* si nastavíš hlídání libovolné entity:

- **Podmínky:** vyšší než, nižší než, mimo rozsah, rovná se textu, zapne se,
  vypne se, jakákoli změna, přestane odpovídat
- **Prodleva** mezi dvěma oznámeními (chrání před záplavou u kolísavých čidel)
- **Upozornění na návrat do normálu** a vlastní text oznámení

Upozornění chodí jako běžná Android oznámení. Aby dorazila i se zavřenou
aplikací, zapni *Hlídat i po zavření aplikace* – aplikace pak drží spojení
s HA přes službu na popředí (trvalé oznámení v liště, které jde skrýt
v nastavení kanálu „Hlídání na pozadí“).

Chování je navržené tak, aby neotravovalo: hlídání se při startu jen „naočkuje“
aktuálním stavem a upozorní až ve chvíli, kdy hodnota práh **překročí**, ne když
už za ním dávno je.

## Možnosti vzhledu

- **Motiv** – světlý / tmavý / podle systému, volitelně Material You podle tapety (Android 12+)
- **Barvy** – hlavní i doplňková barva s HSL výběrem a hex polem, 12 přednastavených palet,
  vlastní barva pozadí, karet i textu
- **Pozadí** – jednobarevné, přechod, *aurora*, *mesh* (jemné barevné záře) nebo
  **vlastní fotka z telefonu** s nastavitelným ztmavením a rozostřením
- **Karty** – 6 stylů (plná, vyvýšená, obrysová, sklo, přechod, minimal), zaoblení rohů,
  průhlednost, stín, tloušťka okraje, mezery, okraje obrazovky
- **Písmo** – 5 rodin, velikost 80–150 %, prostrkání, tučné a velká písmena u nadpisů
- **Ikony** – zapnutí/vypnutí, barevné podle stavu, 4 velikosti, vlastní výběr ikony na kartě
- **Grafy** – typ, vyhlazení, mřížka, body, legenda, popisky os, průhlednost výplně,
  tloušťka čáry, výška a vlastní barva každé křivky

Změny se projeví okamžitě – obrazovka *Vzhled* má nahoře živý náhled tří karet.

## Dashboardy

Můžeš mít víc stránek (např. *Domů*, *Světla*, *Energie*), každou s vlastním počtem
sloupců. Přepínají se záložkami nahoře. Celá konfigurace se dá v *Nastavení* zkopírovat
do schránky jako JSON, sdílet a zase načíst – hodí se pro přenos do jiného telefonu.

V režimu úprav má každá karta lištu: posunout zpět, upravit, **duplikovat**, smazat
(s potvrzením, které jde vypnout) a posunout vpřed.

## Další drobnosti

- **Nevypínat obrazovku** – pro tablet pověšený na zdi
- **Vibrační odezva** při potvrzené akci
- **Zámek režimu úprav** PINem
- Zpětná kompatibilita: dashboardy uložené starší verzí aplikace se načtou beze změny

---

## Jak to uvnitř funguje

```
data/
  model/      HaEntity, konfigurace dashboardu (sealed CardConfig), motiv
  net/        REST klient, WebSocket klient, sdílený JSON kodek
  ConfigStore  ukládání do DataStore (JSON)
  HaRepository jediný zdroj pravdy – entity, stav spojení, akce, historie
ui/
  theme/      generování Material 3 palety z jedné zvolené barvy (ColorMath)
  components/ CardShell, pozadí, grafy a budíky (Canvas), ovládací prvky nastavení
  cards/      jednotlivé karty
  screens/    setup, dashboard, editor karty, vzhled, nastavení
```

- **Živá data** tečou přes WebSocket (`subscribe_events` na `state_changed`), takže se
  stav mění okamžitě. Při výpadku se spojení obnovuje s exponenciálním backoffem.
- **Historie grafů** se tahá přes REST (`/api/history/period/…`) s minutovou cache,
  dlouhé řady se podvzorkují, aby vykreslení zůstalo plynulé.
- **Akce** (přepnutí, jas, teplota…) jdou přes `/api/services/…`; u přepínačů se stav
  lokálně nastaví okamžitě a WebSocket ho vzápětí potvrdí.
- **Token** je uložený v privátním úložišti aplikace a je vyloučený ze zálohování.

## Poznámky

- HTTP na lokální IP je povolené záměrně (`network_security_config.xml`) – jinak by
  Android spojení s `http://192.168.…` zablokoval.
- Historie funguje jen pro entity, které má Home Assistant v *recorderu*.
- Kamera a obal alba se načítají přes `entity_picture` podepsané samotným HA.
