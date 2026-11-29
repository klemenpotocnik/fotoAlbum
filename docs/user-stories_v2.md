## Objava fotografij in ogled javne galerije

**Odgovorni član:** Klemen Potočnik ([**@klemenpotocnik**](https://github.com/klemenpotocnik))  
**Prioriteta:** srednja  
**Ocena zahtevnosti:** 3 točke (relativna ocena)  
**GitHub Issue:** [Objava fotografij in ogled javne galerije]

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