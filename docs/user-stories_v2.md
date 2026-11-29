## Objava fotografij in ogled javne galerije

**Odgovorni član:** Klemen Potočnik ([**@klemenpotocnik**](https://github.com/klemenpotocnik))  
**Prioriteta:** srednja  
**Ocena zahtevnosti:** 3 točke (relativna ocena)  
**GitHub Issue:** [Objava fotografij in ogled javne galerije](https://github.com/klemenpotocnik/fotoAlbum/issues/9)

### Opis uporabniške zgodbe

Kot prijavljen uporabnik želim objaviti ali umakniti svoje fotografije ter si
ogledati objave drugih uporabnikov, da lahko odločam, katere fotografije delim
in odkrijem, kaj so objavili drugi.

### Sprejemni kriteriji

#### 1. Objava lastne fotografije

- **Given:** Prijavljen uporabnik ima odprte podrobnosti svoje neobjavljene fotografije.
- **When:** Klikne zeleni gumb »Objavi«.
- **Then:** Gumb se spremeni v rdeči »Umakni objavo«. Fotografijo v javni galeriji vidita lastnik in drugi prijavljeni uporabniki.

#### 2. Prikaz javne galerije

- **Given:** V galeriji sta vsaj dve objavljeni fotografiji.
- **When:** Prijavljen uporabnik v navigaciji izbere »Javne fotografije«.
- **Then:** Najnovejše objave so prikazane prve. Na kartici so od zgoraj navzdol ime avtorja, fotografija in naslov. Za ime se prikaže del avtorjeve e-pošte pred znakom `@`. Če naslov manjka, piše »Brez naslova«. Pri širini nad 600 px sta v vrstici dve kartici, pri 600 px ali manj pa ena.

#### 3. Ogled opisa

- **Given:** Prijavljen uporabnik ima odprto javno galerijo.
- **When:** Klikne fotografijo.
- **Then:** Pojavno okno prikaže samo opis in gumb »Zapri«. Če opis manjka, piše »Ni opisa«. Okno se zapre tudi s tipko `Esc`, fokus pa se vrne na fotografijo.

#### 4. Umik objave

- **Given:** Lastnik ima odprte podrobnosti svoje objavljene fotografije.
- **When:** Klikne rdeči gumb »Umakni objavo«.
- **Then:** Gumb se spremeni v zeleni »Objavi«. Po osvežitvi galerije fotografije ni več na seznamu, zahteva za njeno javno slikovno datoteko pa vrne `404`.

#### 5. Dostop brez prijave

- **Given:** Obiskovalec ni prijavljen.
- **When:** Neposredno odpre `/public` ali zahteva `GET /api/public/photos`.
- **Then:** Stran ga preusmeri na `/login`, povezava »Javne fotografije« v navigaciji ni prikazana, zahteva za seznam pa vrne `401`.

#### 6. Poskus objave tuje fotografije

- **Given:** Prijavljen uporabnik ni lastnik fotografije.
- **When:** Z veljavnim žetonom CSRF pošlje `PUT /api/photos/{id}/publication` s podatkom `{"published": true}` za tujo fotografijo.
- **Then:** Strežnik vrne `404` in stanje objave ostane enako.

### Podrobnosti implementacije

- Migracija `006_photo_posts.sql` doda tabelo `photo_posts`. Model `PhotoPost` hrani povezavo do fotografije in čas objave. Fotografija ima lahko največ eno objavo, izbris fotografije pa odstrani tudi objavo.
- `GET /api/photos/{id}/publication` vrne stanje objave. `PUT` na isti poti sprejme `published: true` za objavo oziroma `published: false` za umik. Obe zahtevi sta omejeni na lastnika.
- `GET /api/public/photos` prijavljenim uporabnikom vrne ID fotografije, ime avtorja, naslov in opis. `GET /api/public/photos/{id}/file` vrne samo datoteko trenutno objavljene fotografije in nastavi `Cache-Control: no-store`.
- React stran `/public` uporablja obstoječo zaščito prijavljenih poti. Kartice so razporejene s CSS Grid, opis se odpre v elementu `<dialog>`, za objavo in umik pa skrbi gumb v podrobnostih lastne fotografije.

---

## US-IVAN-02: Koš in obnova fotografij

**Odgovorni član:** Ivan Kretov ([@ivankretov999-code](https://github.com/ivankretov999-code))

**Prioriteta:** visoka

**Ocena zahtevnosti:** 5 točk (relativna ocena)

**GitHub Issue:** https://github.com/klemenpotocnik/fotoAlbum/issues/12

### Opis uporabniške zgodbe

Kot prijavljen uporabnik želim pomotoma izbrisane fotografije obnoviti iz koša v 30 dneh, da ne izgubim svojih fotografij.

### Sprejemni kriteriji

#### AC-KOS-01: Premik fotografije v koš

- **Given:** Uporabnik je prijavljen in ima svojo aktivno fotografijo.
- **When:** Potrdi njen izbris.
- **Then:** Fotografija dobi čas izbrisa in se prikaže v njegovem košu. Slikovna datoteka, naslov, opis in priljubljenost se ohranijo. V običajni galeriji, iskanju, datumskem filtru in priljubljenih fotografije ni več; običajna zahteva za sliko ali podrobnosti vrne `404`.

#### AC-KOS-02: Umik javne objave

- **Given:** Lastna fotografija je javno objavljena.
- **When:** Lastnik jo premakne v koš.
- **Then:** Objava se odstrani. Po ponovnem nalaganju javne galerije slike ni več; javna zahteva za datoteko vrne `404`. Fotografije v košu ni mogoče ponovno objaviti.

#### AC-KOS-03: Pregled koša in obnovitev

- **Given:** Lastna fotografija je v košu manj kot 30 dni in uporabnik ima lasten ciljni album.
- **When:** V navigaciji odpre Koš, izbere album in klikne Obnovi.
- **Then:** Koš prikaže sličico, naslov oziroma izvirno ime, čas izbrisa in rok obnove. Po uspešni obnovi fotografija izgine iz koša in je v izbranem albumu z ohranjenimi podatki in priljubljenostjo. Javna objava se ne obnovi.

#### AC-KOS-04: Izbris albuma

- **Given:** Lasten album vsebuje aktivne fotografije ali fotografije, ki so že v košu.
- **When:** Uporabnik izbriše album oziroma vse svoje albume.
- **Then:** Aktivne fotografije se premaknejo v koš; že izbrisanim se rok ne podaljša. Povezava na izbrisani album se odstrani, lastnik fotografije pa se ohrani. Obnova v drug lasten album je mogoča do izteka roka.

#### AC-KOS-05: Potek roka in samodejno čiščenje

- **Given:** Od izbrisa je minilo vsaj 30 dni.
- **When:** Uporabnik poskusi obnovo ali se izvede redno čiščenje.
- **Then:** Obnova vrne `410`, tudi če čiščenje še ni teklo. Fotografija ni več na seznamu koša. Čiščenje odstrani datoteko in zapis iz baze. Pred mejo 30 dni fotografije ne odstrani. Ob napaki brisanja datoteke zapis ostane za naslednji poskus.

#### AC-KOS-06: Lastništvo in prijava

- **Given:** Fotografija ali ciljni album pripadata drugemu uporabniku.
- **When:** Uporabnik zahteva sličico, izbris ali obnovitev.
- **Then:** Strežnik vrne `404`; podatki ostanejo nespremenjeni. Koš vsebuje samo lastne fotografije. Neprijavljena zahteva za koš vrne `401`, obnovitev brez veljavnega žetona CSRF pa `403`.

#### AC-KOS-07: Neveljaven cilj obnove

- **Given:** Uporabnik ima fotografijo v košu.
- **When:** Ne izbere albuma oziroma pošlje manjkajoč, negativen ali nenumeričen `albumId`.
- **Then:** Obrazec zahteva izbor albuma, neveljaven API vnos pa vrne `400`. Aktivna fotografija ne more biti obnovljena; tak poskus vrne `409`. Če uporabnik nima albumov, dobi povezavo za ustvarjanje albuma in gumb Obnovi je onemogočen.

#### AC-KOS-08: Napaka povezave in ponovitev

- **Given:** Uporabnik je izbral lasten album in fotografijo za obnovo.
- **When:** Zahteva ne uspe zaradi povezave ali napake strežnika.
- **Then:** Obrazec prikaže napako, ohrani fotografijo in izbiro ter omogoči ponovni poskus. Med izvajanjem zahteve ne omogoča dvojne obnove. Gumb Osveži koš ponovno pridobi stanje s strežnika.

### Podrobnosti implementacije

- `007_photo_trash.sql` doda `photos.deleted_at` in `owner_id`. Lastnika obstoječih fotografij prenese iz albuma in zatem zahteva neprazno lastništvo. `album_id` postane neobvezen zaradi obnove po brisanju albuma. Migracija se lahko ponovi.
- `PhotoTrashService` uporablja prijavljenega uporabnika iz `CurrentUser`; ID lastnika ne prihaja iz brskalnika. `moveToTrash` nastavi čas samo ob prvem izbrisu in odstrani objavo. `listTrash` vrne samo lastne fotografije, ki jim rok še ni potekel. `restore` preveri lastnika, stanje, rok in ciljni album.
- `PhotoRepository` iz običajnih poizvedb izključi `deletedAt != null`. Spremembe stanja fotografije uporabljajo zaklep vrstice, enako kot obstoječe objavljanje. `PublicPhotoService` zavrne objavo in branje izbrisanih slik.
- Brisanje fotografije še vedno uporablja `DELETE /api/photos/{id}`, množično brisanje slik pa `DELETE /api/albums/{id}/photos`. Brisanje albuma fotografije odklopi, vendar ohrani njihov zapis in datoteko.
- `PhotoTrashController` ponuja `GET /api/trash/photos`, `GET /api/trash/photos/{id}/file` ter `POST /api/trash/photos/{id}/restore` z JSON `{ "albumId": 3 }`. Uspešna obnova vrne `204`. Sličice so zasebne in imajo `Cache-Control: no-store`.
- `PhotoTrashCleanup.purgeExpired()` prvič teče 10 sekund po zagonu, nato privzeto vsako uro. Na posamezen tek obravnava največ 500 pretečenih fotografij. Za vsako prek `PhotoTrashService.purgeExpiredPhoto` odpre ločeno transakcijo, ponovno preveri stanje pod zaklepom ter odstrani datoteko in zapis. Ob napaki nadaljuje z drugimi in poskusi znova pri naslednjem teku. Interval določa `app.trash.cleanup-delay-ms`.
- React stran `Trash.jsx` je na zaščiteni poti `/trash`. Uporablja obstoječi `apiFetch`, ki pošilja sejni piškotek in žeton CSRF. Po obnovi odstrani kartico iz lokalnega stanja; po napaki ohrani izbiro.
- Testi `PhotoTrashTest` preverjajo storitev, API, rok in napake. `PhotoTrashDatabaseTest` zažene dejansko Spring aplikacijo s testno H2 bazo in preveri poizvedbe, lastništvo, izbris albuma, javne objave, čiščenje ter prijavo in CSRF. H2 je izključno testna odvisnost; aplikacija še vedno uporablja PostgreSQL.

### Preverjanje

- `npm run lint`: uspešno.
- `npm run build`: uspešno.
- Maven z JDK 25: 35 testov, brez napak; od tega 18 novih testov za koš in povezano delovanje.
- Dodatno sta bila preverjena migracija v PostgreSQL pogonu PGlite in prikaz React komponente z obnovo, napako povezave, manjkajočim albumom in praznim košem.
- Ročno preverjeno: premik fotografije v koš, obnova v album,
  umik javne objave ob izbrisu ter obnova fotografije po brisanju albuma.
  Vsi navedeni preizkusi so uspeli.