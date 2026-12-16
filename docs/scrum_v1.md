# US-3: Zemljevid fotografij in časovnica potovanja

**Odgovorna člana:** Klemen Potočnik (`@klemenpotocnik`) in Ivan Kretov (`@ivankretov999-code`)

**Prioriteta:** srednja
**Ocena zahtevnosti:** 4 točke (relativna ocena)


## Uporabniška zgodba

Kot prijavljen uporabnik želim v svojem albumu pregledovati zemljevid z označenimi lokacijami fotografij in jih povezati v časovnico potovanja, da lahko svoje spomine pregledujem tudi geografsko.

## Sprejemni kriteriji

### AC-3-01: Prikaz lokacije fotografije

- **Given:** Moj album vsebuje fotografijo z veljavnimi GPS koordinatami.
- **When:** Odprem zavihek »Potovanje« in kliknem oznako na zemljevidu.
- **Then:** Ob oznaki se prikažeta sličica in naslov fotografije. Če fotografija nima naslova, se prikaže izvirno ime datoteke.

### AC-3-02: Izbira fotografije na časovnici in zemljevidu

- **Given:** V albumu je več fotografij z znanim časom posnetka, vsaj ena pa ima tudi GPS koordinate.
- **When:** Odprem zavihek »Potovanje« in izberem fotografijo z GPS koordinatami na časovnici ali kliknem njeno oznako na zemljevidu.
- **Then:** Fotografije so na časovnici razvrščene od najstarejšega do najnovejšega posnetka. Izbira na časovnici osredotoči zemljevid na ustrezno oznako, klik oznake pa označi pripadajoči vnos na časovnici.

### AC-3-03: Povezava lokacij po času

- **Given:** Vsaj dve fotografiji imata GPS koordinate in znan čas posnetka.
- **When:** Odprem zavihek »Potovanje«.
- **Then:** Zemljevid s črto poveže lokacije po vrstnem redu posnetkov.

### AC-3-04: Manjkajoči metapodatki

- **Given:** Album je prazen ali vsebuje fotografije, pri katerih manjka čas posnetka ali GPS.
- **When:** Odprem zavihek »Potovanje«.
- **Then:** Fotografija samo s časom se prikaže na časovnici, fotografija samo z GPS pa na zemljevidu. Če nobena fotografija nima GPS, se prikaže »V tem albumu ni fotografij z lokacijo«. Če nobena nima znanega časa posnetka, se prikaže »V tem albumu ni fotografij z datumom posnetka«.

### AC-3-05: Dostop do potovanja

- **Given:** Album vsebuje aktivne fotografije in fotografijo v košu.
- **When:** Lastnik ali drug prijavljen uporabnik zahteva podatke potovanja ali sliko prek zasebne poti.
- **Then:** Lastnik prejme podatke aktivnih fotografij. Zahteva drugega uporabnika vrne `404`. Fotografija v košu je izločena iz podatkov potovanja, zahteva za njeno sliko pa vrne `404`.

## Podrobnosti implementacije

- V PostgreSQL dodava neobvezni polji za zemljepisno širino in dolžino. Obstoječe branje EXIF v `PhotoService` razširiva tako, da se veljavni koordinati shranita ob nalaganju. Pri manjkajočih ali neveljavnih koordinatah se fotografija vseeno naloži in obe polji ostaneta prazni.
- Dodava `GET /api/albums/{albumId}/journey`. Za aktivne fotografije lastnega albuma vrne `id`, `displayName`, `dateTaken`, `latitude` in `longitude`. Manjkajoči čas in koordinati so `null`. Prikazno ime je naslov fotografije oziroma izvirno ime datoteke. Za predogled uporabiva obstoječo zaščiteno pot do slike.
- V Reactu dodava zavihek »Potovanje« z zemljevidom Leaflet in časovnico. Časovnico razvrstiva po času posnetka, pri enakem času pa po ID-ju fotografije. Črta na zemljevidu poveže samo lokacije fotografij, ki imajo tako čas kot koordinati.
- GPS se prebere pri novih nalaganjih. Stare fotografije s shranjenim časom posnetka so vključene v časovnico. Ponovno branje GPS iz že naloženih datotek je zunaj obsega tega sprinta.
- Klemen pripravi podatke in API. Ivan lahko začne z vzorčnim odgovorom in nato priklopi API. Po povezavi obeh delov Klemen izvede končni preizkus sprejemnih kriterijev.

## GitHub Issues in ocene zahtevnosti

**Glavni Issue:** [US-3: Zemljevid fotografij in časovnica potovanja](URL_US_3)

| GitHub Issue | Odgovorni član | Predlog ocene | Rezultat in preverjanje |
| --- | --- | ---: | --- |
| [US-3-T1: Branje in shranjevanje GPS koordinat fotografij](URL_US_3_T1) | Klemen Potočnik | 5 SP | Dodati migracijo in razširiti branje EXIF. Preveriti nalaganje slik z veljavnimi, manjkajočimi in neveljavnimi koordinatami. `AC-3-04` |
| [US-3-T2: API za podatke zemljevida in časovnice](URL_US_3_T2) | Klemen Potočnik | 3 SP | Dodati zahtevo za podatke potovanja. S testi preveriti odgovor za lastnika, zavrnitev dostopa do tujega albuma in izločitev fotografij v košu. `AC-3-05` |
| [US-3-T3: Zemljevid z oznakami in predogledom fotografij](URL_US_3_T3) | Ivan Kretov | 5 SP | Dodati zavihek »Potovanje«, zemljevid in oznake. Preveriti, da klik oznake odpre predogled fotografije. `AC-3-01` |
| [US-3-T4: Časovnica potovanja in povezava lokacij](URL_US_3_T4) | Ivan Kretov | 3 SP | Dodati kronološki seznam in črto med lokacijami. Preveriti vrstni red ter izbiro fotografije v obeh smereh. `AC-3-02`, `AC-3-03` |
| [US-3-T5: Prikaz potovanja pri manjkajočih podatkih](URL_US_3_T5) | Ivan Kretov | 2 SP | Preveriti prikaz praznega albuma in fotografij samo s časom ali samo z GPS. Ob neuspešni zahtevi prikazati sporočilo in omogočiti ponovni poskus. `AC-3-04` |
| [US-3-T6: Končno preverjanje zemljevida in časovnice](URL_US_3_T6) | Klemen Potočnik | 2 SP | Preveriti prikaz več lokacij, delne metapodatke, fotografijo v košu in dostop z drugim računom. Zapisati rezultate v Issue. `AC-3-01`–`AC-3-05` |


## Ročna ocena specifikacije po okviru EPIC

Izbrani dimenziji sta **Interpretable (I)** in **Compartmentalized (C)**. Po pregledu sva določila oceno in kratko utemeljitev

| Ocena | Pomen |
| ---: | --- |
| 1 | Sploh se ne strinjam |
| 2 | Ne strinjam se |
| 3 | Niti se strinjam niti se ne strinjam |
| 4 | Strinjam se |
| 5 | Popolnoma se strinjam |

| ID | Kriterij | Ocena (1–5) | Utemeljitev ali sklic |
| --- | --- | --- | --- |
| I1.1 | Standardizirana struktura dokumenta | 4 | Zgodba, kriteriji in podrobnosti implementacije sledijo vzorcu obstoječih zgodb v projektu. | | |
| I1.2 | Stabilne in enolične oznake zahtev | 5 | `US-3` in oznake `AC-3-01`–`AC-3-05` enolično določajo zgodbo in posamezne kriterije. Iste oznake so uporabljene pri podnalogah. | | |
| I1.3 | Jasno določena in dosledno uporabljena predloga | 3 | Vseh pet kriterijev uporablja zapis Given/When/Then. Dokument še nima sklica na predlogo ali pravila za uporabo te strukture. | | |
| I2.1 | Enotno izrazje in opredelitve pojmov | 4 | Izrazi za zemljevid, časovnico in čas posnetka so dosledni. Definicijo veljavnih GPS koordinat bi bilo smiselno zapisati pri branju EXIF. | | |
| I2.2 | Enoten zapis in označevanje | 5 | Vsi kriteriji in naloge sledijo istima vzorcema `AC-3-xx` in `US-3-Tx`. Zapis Given/When/Then je enoten. | | |
| I2.3 | Usklajenost in sledljivost med dokumenti in Issues | 3 | Tabela poveže podnaloge s kriteriji. | | |
| I2.4 | Dosledna organizacija vsebine | 5 | Vsi kriteriji imajo enake tri dele. Vsaka vrstica tabele nalog vsebuje odgovornega člana, oceno, rezultat in sklic na kriterij. | | |
| I3.1 | Pregledna struktura dokumenta | 5 | Naslovi omogočajo hiter prehod od zgodbe do kriterijev, izvedbe, ocen in spremljanja sprinta. | | |
| I3.2 | Kontekst in navigacija med dokumenti | 3 | Zgodba pojasni kontekst funkcionalnosti. Navigacija do Issues in Scrum table bo uporabna po vnosu dejanskih povezav. | | |
| I3.3 | Podpora razumevanju specifikacije | 4 | Kriteriji opisujejo običajno uporabo, manjkajoče metapodatke in zavrnjen dostop. Primer odgovora API bi olajšal razumevanje podatkovnih primerov. | | |
| C1.1 | Opis vedenja izdelka | 5 | Vseh pet kriterijev določa dejanje uporabnika ali zahtevo in opazni rezultat, od prikaza oznake do odgovora `404`. | | |
| C1.2 | Razmejitev zahtev izdelka in organizacije dela | 5 | Vedenje aplikacije je opisano v sprejemnih kriterijih, razdelitev dela in spremljanje sprinta pa sta v svojih razdelkih. | | |
| C1.3 | Sledljiv prehod iz zahtev v implementacijo | 4 | Tabela poveže zahteve s podnalogami in koraki preverjanja. | | |
| C2.1 | Tehnični kontekst in podlage za implementacijo | 4 | Določeni so PostgreSQL, branje EXIF, pot API ter React in Leaflet. Oblika in časovni pas vrednosti `dateTaken` še nista izrecno določena. | | |
| C2.2 | Načrt implementacije in organizacija nalog | 5 | Šest nalog ima lastnika, predlog ocene in preverljiv rezultat. Opisana sta vzporedno delo in končni preizkus. | | |
| C2.3 | Sledljivost med zahtevami in implementacijo | 4 | Vsaka podnaloga se sklicuje na kriterije, končni preizkus pa zajema vseh pet. | | |
| C2.4 | Podatkovni model in načrt sprememb | 4 | Določeni so neobvezni koordinati, vrednost `null` v API-ju in obnašanje starih fotografij. | | |

