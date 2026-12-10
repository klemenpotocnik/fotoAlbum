# Poročilo o testiranju projekta FotoAlbum

## Klemen Potočnik

### Opis testov

Teste izvajam z JUnit. Anotacija `@BeforeEach` pripravi začetne podatke, `@Test` pa označi posamezni preizkus. Testi enot kličejo servis neposredno in uporabljajo nadomestne repozitorije. Testi z `MockMvc` preverijo še HTTP zahteve in odgovore.

| Testni razred | Kaj preizkuša in zakaj |
| --- | --- |
| [PublicPhotoServiceTest](../backend/src/test/java/fotoAlbum/fotoAlbum/service/PublicPhotoServiceTest.java) | Štirje unit testi preverjajo objavo lastne fotografije, umik brez izbrisa fotografije, `404` pri zahtevi za sliko po umiku in prazen seznam, kadar ni javnih objav. Tako preverim, da umik skrije fotografijo iz javne galerije in jo ohrani v zasebni zbirki. |
| [PublicPhotoTest](../backend/src/test/java/fotoAlbum/fotoAlbum/service/PublicPhotoTest.java) | Štirje testi API-ja preverjajo objavo in umik, ponovitev zahteve za objavo, zavrnitev manjkajočega polja `published` in branje stanja objave. Preverjajo tudi javna polja v JSON-u, tip slikovne datoteke in `Cache-Control: no-store`. Tako zaznam dvojne zapise, razkritje dodatnih podatkov in dostop do slike po umiku. |
| [PhotoDetailsTest](../backend/src/test/java/fotoAlbum/fotoAlbum/service/PhotoDetailsTest.java) | Pet unit testov in dva testa API-ja preverjajo urejanje naslova in opisa, robne presledke, največjo dovoljeno dolžino, prazne vrednosti in lastništvo. Pri zavrnitvi preverijo tudi, da se prejšnji podatki ohranijo in da odjemalec prejme ustrezno sporočilo. |

Pri javni galeriji je praktičen negativni scenarij, ko uporabnik odpre galerijo, lastnik pa objavo umakne, preden brskalnik zahteva sliko. Test preveri, da takšna zahteva vrne `404` in da servis datoteke sploh ne poskusi prebrati.

**9 od 15 testov je unit testov.** V `PhotoDetailsTest` so klici servisa v zunanjem razredu, oba testa s `MockMvc` pa sta v skupini `HttpApiTests`, označeni z `@Nested`. S tem se `MockMvc` pripravi samo za preverjanje HTTP zahtev.

### Analiza uspešnosti

Pri zagonu testi niso odkrili napak, ki bi zahtevale popravek aplikacijske kode.

Scenarije za javno objavo sem med pripravo testov prilagodil običajni uporabi aplikacije. Dodal sem primer prazne galerije in preverjanje zahteve za sliko po umiku objave.


## Ivan Kretov

### Opis testov

Za koš je dodan razred [PhotoTrashServiceTest](../backend/src/test/java/fotoAlbum/fotoAlbum/service/PhotoTrashServiceTest.java) s štirimi unit testi. Ti neposredno kličejo `PhotoTrashService` ter uporabljajo Mockito nadomestne objekte za repozitorije in prijavljenega uporabnika. Ne zaženejo Spring aplikacije, strežnika, baze ali obdelave datotek. S tem je poslovna logika koša ločena od testov HTTP in integracijskih testov iz prejšnje vaje.

| Test | Scenarij | Kaj preverja in zakaj |
| --- | --- | --- |
| `ownerCanRestorePhotoWithoutLosingDetailsOrRepublishingIt` | Pozitiven | Obnova lastne fotografije odstrani `deletedAt`, nastavi lasten ciljni album, ohrani naslov, opis in priljubljenost ter shrani spremembo. Preveri tudi, da se javna objava ne ustvari ponovno. |
| `expiredPhotoCannotBeRestoredOrSaved` | Negativen | Fotografija je v košu 31 dni. Servis sproži izjemo s statusom `410 Gone` in pravilnim sporočilom. Čas izbrisa in album ostaneta nespremenjena, zapis pa se ne shrani. Tako se preveri, da poteklega roka ni mogoče obiti. |
| `foreignAlbumIsRejectedWithoutChangingThePhoto` | Negativen | Repozitorij pri iskanju ciljnega albuma za prijavljenega lastnika vrne prazen rezultat. Servis vrne `404`, ne spremeni fotografije in je ne shrani. To varuje pred obnovitvijo v tuj oziroma nedostopen album. |
| `trashListIncludesPhotoWhoseAlbumWasDeletedAndCalculatesExpiry` | Pozitiven, poseben pogoj | Fotografija nima več povezanega albuma. Servis jo pravilno pretvori v odgovor z neobveznima podatkoma albuma in izračuna rok `deletedAt + 30 dni`. Preveri tudi ID lastnika in časovno mejo, poslano repozitoriju. Samo filtriranje v SQL preverjajo integracijski testi. |

### Anotacije in priprava

- `@BeforeEach` pred vsakim testom ustvari nove Mockito objekte, servis, fotografijo in album. Posamezni testi zato ne spreminjajo skupnega stanja.
- `@Test` označi štiri samostojne testne metode.

Z uporabljenima različnima anotacijama je izpolnjena zahteva naloge. Kratki komentarji v kodi pojasnjujejo namen preverjanja. `assertEquals`, `assertNull`, `assertSame` in `assertTrue` preverjajo rezultate, `assertThrows` napake, `verify`, `never` in `verifyNoInteractions` pa shranjevanje oziroma odsotnost nedovoljenih sprememb.

### Analiza uspešnosti

Preverjeno 9. 12. 2026 z JDK 25 in Maven Wrapper: novi `PhotoTrashServiceTest` ima **4 uspešne teste**. Celoten nabor vsebuje **43 testov, 0 neuspešnih, 0 napak in 0 preskočenih**; rezultat je `BUILD SUCCESS`. To vključuje tudi Klemenove štiri teste iz `PublicPhotoServiceTest`.

| Testni razred | Število testov | Napake / neuspehi |
| --- | ---: | ---: |
| `PublicPhotoServiceTest` | 4 | 0 |
| `PhotoTrashServiceTest` | 4 | 0 |
| `PublicPhotoTest` | 4 | 0 |
| `PhotoDetailsTest` skupaj z `HttpApiTests` | 7 | 0 |
| `PhotoSearchTest` | 6 | 0 |
| `PhotoTrashTest` | 13 | 0 |
| `PhotoTrashDatabaseTest` | 5 | 0 |
| **Skupaj** | **43** | **0** |

Novi testi preverjajo obstoječo izvedbo koša. Pri tem zagonu testi niso odkrili napake v aplikacijski kodi, zato je ni bilo treba spreminjati. Uspešen zagon potrjuje preverjene scenarije, ne pa odsotnosti vseh možnih napak. Obstoječa `PhotoTrashTest` in `PhotoTrashDatabaseTest` ostaneta vključena za dodatno preverjanje API-ja, datotek, pravic dostopa, podatkovne baze ter povezave z javnimi objavami. Štirje novi unit testi so ločeni od teh preverjanj in jih ne nadomeščajo.

## Odgovornost članov

| Član | Novi unit testi za to nalogo | Dodatni obstoječi testi |
| --- | --- | --- |
| Klemen Potočnik | 4 v `PublicPhotoServiceTest` | `PublicPhotoTest` ter `PhotoDetailsTest`, opisani v njegovem razdelku. |
| Ivan Kretov | 4 v `PhotoTrashServiceTest` | `PhotoTrashTest`, `PhotoTrashDatabaseTest` ter `PhotoSearchTest`. |

## Mesto datotek in zagon

Testne datoteke ostanejo v Mavenovi standardni mapi `backend/src/test/java/fotoAlbum/fotoAlbum/service`. Nova korenska mapa `testiranje` vsebuje to skupno poročilo; testi se ne premikajo iz Mavenove strukture. Obstoječa pot `docs/testiranje/porocilo_testiranja.md` vsebuje povezavo sem, da stare povezave ostanejo uporabne.

Z JDK 25 iz mape `backend` zaženi vse teste:

```powershell
.\mvnw.cmd test
```

Samo nova razreda unit testov obeh članov:

```powershell
.\mvnw.cmd "-Dtest=PublicPhotoServiceTest,PhotoTrashServiceTest" test
```

Podrobni rezultati nastanejo v `backend/target/surefire-reports`. Ta mapa je rezultat gradnje in se ne nalaga v Git. Za te teste ni treba zagnati PostgreSQL ali frontenda; integracijski testi uporabljajo testno H2 bazo.

### Dodatno preverjanje 10. 12. 2026

Pri skupnem zagonu je dvakrat padel test
`purgeRemovesOnlyExpiredRowsAndFiles`, pri ločenem zagonu pa je uspel.
Verjeten vzrok je bila razlika v natančnosti časa pri shranjevanju v bazo
na meji natanko 30 dni.

V testu smo uporabili `LocalDateTime.now().withNano(0)`, da odstranimo
nanosekunde in ohranimo preverjanje meje 30 dni. Aplikacijske kode
nismo spreminjali.

Po popravku je skupni zagon uspešno izvedel vseh 43 testov:
0 neuspešnih, 0 napak in 0 preskočenih (BUILD SUCCESS).
Popravek testa in ponovno preverjanje: Ivan Kretov.