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

**Glavni Issue:** [US-3: Zemljevid fotografij in časovnica potovanja](https://github.com/klemenpotocnik/fotoAlbum/issues/15)

| GitHub Issue | Odgovorni član | Predlog ocene | Rezultat in preverjanje |
| --- | --- | ---: | --- |
| [US-3-T1: Branje in shranjevanje GPS koordinat fotografij](https://github.com/klemenpotocnik/fotoAlbum/issues/17) | Klemen Potočnik | 5 SP | Dodati migracijo in razširiti branje EXIF. Preveriti nalaganje slik z veljavnimi, manjkajočimi in neveljavnimi koordinatami. `AC-3-04` |
| [US-3-T2: API za podatke zemljevida in časovnice](https://github.com/klemenpotocnik/fotoAlbum/issues/18) | Klemen Potočnik | 3 SP | Dodati zahtevo za podatke potovanja. S testi preveriti odgovor za lastnika, zavrnitev dostopa do tujega albuma in izločitev fotografij v košu. `AC-3-05` |
| [US-3-T3: Zemljevid z oznakami in predogledom fotografij](https://github.com/klemenpotocnik/fotoAlbum/issues/19) | Ivan Kretov | 5 SP | Dodati zavihek »Potovanje«, zemljevid in oznake. Preveriti, da klik oznake odpre predogled fotografije. `AC-3-01` |
| [US-3-T4: Časovnica potovanja in povezava lokacij](https://github.com/klemenpotocnik/fotoAlbum/issues/20) | Ivan Kretov | 3 SP | Dodati kronološki seznam in črto med lokacijami. Preveriti vrstni red ter izbiro fotografije v obeh smereh. `AC-3-02`, `AC-3-03` |
| [US-3-T5: Prikaz potovanja pri manjkajočih podatkih](https://github.com/klemenpotocnik/fotoAlbum/issues/21) | Ivan Kretov | 2 SP | Preveriti prikaz praznega albuma in fotografij samo s časom ali samo z GPS. Ob neuspešni zahtevi prikazati sporočilo in omogočiti ponovni poskus. `AC-3-04` |
| [US-3-T6: Končno preverjanje zemljevida in časovnice](https://github.com/klemenpotocnik/fotoAlbum/issues/22) | Klemen Potočnik | 2 SP | Preveriti prikaz več lokacij, delne metapodatke, fotografijo v košu in dostop z drugim računom. Zapisati rezultate v Issue. `AC-3-01`–`AC-3-05` |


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
| I1.1 | Standardizirana struktura dokumenta | 4 | Zgodba, kriteriji in podrobnosti implementacije sledijo vzorcu obstoječih zgodb v projektu. |
| I1.2 | Stabilne in enolične oznake zahtev | 5 | `US-3` in oznake `AC-3-01`–`AC-3-05` enolično določajo zgodbo in posamezne kriterije. Iste oznake so uporabljene pri podnalogah. |
| I1.3 | Jasno določena in dosledno uporabljena predloga | 3 | Vseh pet kriterijev uporablja zapis Given/When/Then. Dokument še nima sklica na predlogo ali pravila za uporabo te strukture. |
| I2.1 | Enotno izrazje in opredelitve pojmov | 4 | Izrazi za zemljevid, časovnico in čas posnetka so dosledni. Definicijo veljavnih GPS koordinat bi bilo smiselno zapisati pri branju EXIF. |
| I2.2 | Enoten zapis in označevanje | 5 | Vsi kriteriji in naloge sledijo istima vzorcema `AC-3-xx` in `US-3-Tx`. Zapis Given/When/Then je enoten. |
| I2.3 | Usklajenost in sledljivost med dokumenti in Issues | 3 | Tabela poveže podnaloge s kriteriji. |
| I2.4 | Dosledna organizacija vsebine | 5 | Vsi kriteriji imajo enake tri dele. Vsaka vrstica tabele nalog vsebuje odgovornega člana, oceno, rezultat in sklic na kriterij. |
| I3.1 | Pregledna struktura dokumenta | 5 | Naslovi omogočajo hiter prehod od zgodbe do kriterijev, izvedbe, ocen in spremljanja sprinta. |
| I3.2 | Kontekst in navigacija med dokumenti | 3 | Zgodba pojasni kontekst funkcionalnosti. Navigacija do Issues in Scrum table bo uporabna po vnosu dejanskih povezav. |
| I3.3 | Podpora razumevanju specifikacije | 4 | Kriteriji opisujejo običajno uporabo, manjkajoče metapodatke in zavrnjen dostop. Primer odgovora API bi olajšal razumevanje podatkovnih primerov. |
| C1.1 | Opis vedenja izdelka | 5 | Vseh pet kriterijev določa dejanje uporabnika ali zahtevo in opazni rezultat, od prikaza oznake do odgovora `404`. |
| C1.2 | Razmejitev zahtev izdelka in organizacije dela | 5 | Vedenje aplikacije je opisano v sprejemnih kriterijih, razdelitev dela in spremljanje sprinta pa sta v svojih razdelkih. |
| C1.3 | Sledljiv prehod iz zahtev v implementacijo | 4 | Tabela poveže zahteve s podnalogami in koraki preverjanja. |
| C2.1 | Tehnični kontekst in podlage za implementacijo | 4 | Določeni so PostgreSQL, branje EXIF, pot API ter React in Leaflet. Oblika in časovni pas vrednosti `dateTaken` še nista izrecno določena. |
| C2.2 | Načrt implementacije in organizacija nalog | 5 | Šest nalog ima lastnika, predlog ocene in preverljiv rezultat. Opisana sta vzporedno delo in končni preizkus. |
| C2.3 | Sledljivost med zahtevami in implementacijo | 4 | Vsaka podnaloga se sklicuje na kriterije, končni preizkus pa zajema vseh pet. |
| C2.4 | Podatkovni model in načrt sprememb | 4 | Določeni so neobvezni koordinati, vrednost `null` v API-ju in obnašanje starih fotografij. |



## Scrum tabla in planning poker

[Scrum tabla skupine](https://github.com/users/klemenpotocnik/projects/1).
Naloge se med dejanskim delom premikajo iz Todo v In Progress in nato v Done.
Ob prvem pregledu 16. 12. je bil T1 In Progress. Pri ponovnem pregledu sta
Issues #17 in #18 zaprta, PR #23 in #24 pa združena v main. T3–T6 so še odprti.

Ocene 5, 3, 5, 3, 2 in 2 SP v zgornji tabeli so označene kot predlogi.
Naslednji zapis naj člana dopolnita po dejanskem planning pokerju; prazne celice
ne pomenijo, da je bil sestanek že opravljen. Prav tako naj Ivan ročno pregleda
obstoječi oceni EPIC I in C s Klemnom; ocene v tem prispevku niso bile spremenjene.

| Naloga | Ivanova začetna ocena | Klemenova začetna ocena | Dogovorjena ocena | Razlog za uskladitev |
| --- | --- | --- | --- | --- |
| T1 / #17 | | | | |
| T2 / #18 | | | | |
| T3 / #19 | | | | |
| T4 / #20 | | | | |
| T5 / #21 | | | | |
| T6 / #22 | | | | |

Datum planning pokerja: **dopolnita po izvedbi**.
SP pomeni relativno zahtevnost; ocena zgodbe 4 in seštevek predlogov nalog
nista isto merilo. Na sestanku naj člana pojasnita ali uskladita uporabljeno lestvico.

## Ivanov prispevek: T3, T4 in T5

- `AlbumDetails.jsx`: preklop med fotografijami in zavihkom Potovanje.
- `AlbumJourney.jsx`: nalaganje podatkov, prikaz napake s ponovitvijo, časovnica
  in skupna izbira fotografije. Zahteve starega pogleda se po zaprtju ne uporabijo.
- `JourneyMap.jsx`: Leaflet 1.9.4, oznake s sličico in prikaznim imenom, povezava
  datiranih lokacij in premik zemljevida ob izbiri na časovnici. Naslov se v popup
  vstavi kot besedilo, ne kot HTML. Podlaga je OpenStreetMap in potrebuje internet.
- `journeyService.js`: uporabi obstoječi `apiFetch` in dogovorjeni
  `GET /api/albums/{albumId}/journey`. Odgovor mora biti JSON seznam objektov.
- `journey.js`: razvrščanje po času in ID, preverjanje koordinat (vključno z 0,0),
  izločitev manjkajočih datumov iz časovnice in fotografij brez GPS iz poti.
- `AlbumJourney.css`: prikaz zemljevida in časovnice tudi na ozkem zaslonu.

Datum se pričakuje v obliki ISO 8601, kot obstoječi datum posnetka; frontend
si ob manjkajočem času ne izmisli datuma nalaganja. Časovnica ni odvisna od
iskanja v zavihku Fotografije. Predogled uporablja zasebni `/api/photos/{id}/file`.
Fotografije v košu mora izločiti backend, ki mora preveriti tudi lastništvo albuma.

Primer dogovorjenega odgovora (samo dokumentacija, ne produkcijski podatki):

```json
[
  {"id": 12, "displayName": "Maribor", "dateTaken": "2026-12-01T10:00:00", "latitude": 46.55, "longitude": 15.65},
  {"id": 13, "displayName": "morje.jpg", "dateTaken": "2026-12-02T10:00:00", "latitude": null, "longitude": null},
  {"id": 14, "displayName": "Brez datuma", "dateTaken": null, "latitude": 46.05, "longitude": 14.51}
]
```

### Izvedeno preverjanje in preostanek integracije

V razvojnem okolju so uspešno izvedeni `npm run lint`, `npm run build` in
`node --test tests/journey.test.mjs` iz mape frontend (5 uspešnih testov).
Testi pokrivajo ničelne in neveljavne koordinate, urejanje časa in ID,
nespreminjanje izvirnega seznama, filtriranje poti, prazen album in prikazno ime.
To so testi podatkovne logike, ne dokaz delovanja zemljevida v brskalniku.

Backend za GPS in journey je zdaj objavljen na main (199fab1, PR #23 in #24).
Vmesnik je povezan na isti seznam DTO in zaščiteno pot API. Končni ročni preizkus
v uporabnikovem brskalniku še ni potrjen.
Končni preizkus T6 ostane pri Klemnu; T3–T5 naj se označijo Done šele po pregledu
v brskalniku z delujočim API. Pričakovani primeri: več lokacij, enak čas, 0,0,
GPS brez datuma, datum brez GPS, prazen album, napaka zahteve in ponovni poskus,
klik v obeh smereh, fotografija v košu in tuj album.


### Posodobitev povezovanja 17. 12. 2026

Prispevek je usklajen z main `199fab1`. Klemenov backend vrača dogovorjeni seznam
`JourneyPhotoResponse`, koordinati sta `Double`, datum pa ISO zapis `LocalDateTime`.
Pred zagonom na obstoječi PostgreSQL bazi je treba z ustavljenim backendom izvesti
`backend/database/008_photo_gps.sql`. GPS se prebere pri novih nalaganjih;
za test koordinat uporabi novo fotografijo z EXIF GPS.

Dodatni preizkus dejanskih React komponent in Leaflet v simuliranem DOM z
nadomestnim odgovorom API je potrdil oznake, razvrščanje časovnice, izbiro v obeh
smereh, varno vstavljanje naslova kot besedila, prazni stanji, napako 503 in
ponovitev uspešne zahteve. Ta preizkus ne preverja prenosa kartografskih ploščic,
resničnih uporabniških sej ali prikaza v brskalniku in ne nadomesti T6.

Za zaključek sprinta morata člana izvesti oziroma potrditi planning poker, ročno
pregledati EPIC, preveriti prikaz v aplikaciji ter posodobiti dejanske statuse
nalog na tabli. Dokument ne potrjuje opravljenega sestanka brez vajinega zapisa.


### Rezultat testov zaledja 17. 12. 2026

Po povezavi je celoten Maven sklop izvedel **54 testov, 0 neuspešnih, 0 napak,
0 preskočenih — BUILD SUCCESS**. Vključena sta Klemenova `PhotoUploadMetadataTest`
(6 primerov) in `PhotoJourneyApiTest` (5 primerov).
V omejenem razvojnem okolju je bil Mockito pri zagonu podan kot javaagent,
ker samodejna priključitev agenta ni dovoljena. To je nastavitev zagona preverjanja,
ne sprememba projektne kode. Običajen lokalni ukaz ostaja `mvnw.cmd test`.

### Ročno preverjanje – Ivan Kretov, 17. 12. 2026

Preverjeni so prazen album, prikaz oznak in predogledov,
izbira fotografije med zemljevidom in časovnico v obeh smereh,
prikaz fotografij brez lokacije ter napaka ob nedosegljivem backendu.
Po ponovnem zagonu backenda so se podatki ponovno prikazali.

Z dodatno fotografijo s testnimi EXIF podatki je preverjena črta
med dvema lokacijama z znanim datumom. Fotografija brez veljavnega
datuma ni vključena v črto.