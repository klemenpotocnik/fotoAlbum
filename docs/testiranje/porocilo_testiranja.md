# Poročilo o testiranju projekta FotoAlbum

## Klemen Potočnik

### Opis testov

Teste izvajam z JUnit. Anotacija `@BeforeEach` pripravi začetne podatke, `@Test` pa označi posamezni preizkus. Testi enot kličejo servis neposredno in uporabljajo nadomestne repozitorije. Testi z `MockMvc` preverijo še HTTP zahteve in odgovore.

| Testni razred | Kaj preizkuša in zakaj |
| --- | --- |
| [PublicPhotoServiceTest](../../backend/src/test/java/fotoAlbum/fotoAlbum/service/PublicPhotoServiceTest.java) | Štirje unit testi preverjajo objavo lastne fotografije, umik brez izbrisa fotografije, `404` pri zahtevi za sliko po umiku in prazen seznam, kadar ni javnih objav. Tako preverim, da umik skrije fotografijo iz javne galerije in jo ohrani v zasebni zbirki. |
| [PublicPhotoTest](../../backend/src/test/java/fotoAlbum/fotoAlbum/service/PublicPhotoTest.java) | Štirje testi API-ja preverjajo objavo in umik, ponovitev zahteve za objavo, zavrnitev manjkajočega polja `published` in branje stanja objave. Preverjajo tudi javna polja v JSON-u, tip slikovne datoteke in `Cache-Control: no-store`. Tako zaznam dvojne zapise, razkritje dodatnih podatkov in dostop do slike po umiku. |
| [PhotoDetailsTest](../../backend/src/test/java/fotoAlbum/fotoAlbum/service/PhotoDetailsTest.java) | Pet unit testov in dva testa API-ja preverjajo urejanje naslova in opisa, robne presledke, največjo dovoljeno dolžino, prazne vrednosti in lastništvo. Pri zavrnitvi preverijo tudi, da se prejšnji podatki ohranijo in da odjemalec prejme ustrezno sporočilo. |

Pri javni galeriji je praktičen negativni scenarij, ko uporabnik odpre galerijo, lastnik pa objavo umakne, preden brskalnik zahteva sliko. Test preveri, da takšna zahteva vrne `404` in da servis datoteke sploh ne poskusi prebrati.

**9 od 15 testov je unit testov.** V `PhotoDetailsTest` so klici servisa v zunanjem razredu, oba testa s `MockMvc` pa sta v skupini `HttpApiTests`, označeni z `@Nested`. S tem se `MockMvc` pripravi samo za preverjanje HTTP zahtev.

### Analiza uspešnosti

Pri zagonu testi niso odkrili napak, ki bi zahtevale popravek aplikacijske kode.

Scenarije za javno objavo sem med pripravo testov prilagodil običajni uporabi aplikacije. Dodal sem primer prazne galerije in preverjanje zahteve za sliko po umiku objave.
