<p align="center">
  <img src="docs/imagenes/icono.svg" alt="Kit Apagónen ikonoa: bi argi-sorta anbar dituen itsasargi bat, gau-urdinaren gainean" width="112">
</p>

<h1 align="center">Kit Apagón</h1>

<p align="center">
  <a href="README.md">Castellano</a> · <strong>Euskara</strong>
</p>

<p align="center">
  <strong>Argirik eta sarerik ez dagoenerako.</strong><br>
  Konexiorik gabe dabilen Android aplikazioa: iturri ofizialak dituen gida, zure udalerriaren mapa,
  inguruko mugikorren arteko mezuak Bluetooth bidez eta oinarrizko Wikipedia bat.
</p>

<p align="center">
  <a href="https://github.com/LifeOfAitor/kit-apagon/actions/workflows/comprobaciones.yml"><img src="https://img.shields.io/github/actions/workflow/status/LifeOfAitor/kit-apagon/comprobaciones.yml?branch=main&style=for-the-badge&logo=githubactions&logoColor=white&label=egiaztapenak&labelColor=0B2E4F" alt="Egiaztapenen egoera main adarrean"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-F5BD52?style=for-the-badge&logo=android&logoColor=white&labelColor=0B2E4F" alt="Android 8.0 edo berriagoa">
  <img src="https://img.shields.io/badge/jarraipena-batere_ez-F5BD52?style=for-the-badge&labelColor=0B2E4F" alt="Jarraipenik gabe">
  <a href="LICENSE"><img src="https://img.shields.io/badge/lizentzia-GPL--3.0--or--later-F5BD52?style=for-the-badge&labelColor=0B2E4F" alt="GPL-3.0-or-later lizentzia"></a>
</p>

<p align="center">
  <a href="#zer-den">zer den</a> ·
  <a href="#pantaila-argazkiak">pantaila-argazkiak</a> ·
  <a href="#funtzioak">funtzioak</a> ·
  <a href="#instalatu">instalatu</a> ·
  <a href="#printzipioak">printzipioak</a> ·
  <a href="#egoera">egoera</a> ·
  <a href="#dokumentazioa">dokumentazioa</a> ·
  <a href="#lagundu">lagundu</a>
</p>

<p align="center">
  <img src="docs/imagenes/eu/mapa.gif" alt="Hondarribiko maparen ibilbidea: mapa leku erabilgarriekin irekitzen da, hurbildu eta mugitu egiten da, zerrendara pasatzen da, osasun-zentroak iragazten dira eta osasun-zentro baten fitxa irekitzen da, helbidearekin, ordutegiarekin eta deitzeko botoiarekin" width="300">
</p>

> [!NOTE]
> Kit Apagón etengabe garatzen ari da. Pantaila-argazkiak eta GIFa 2026ko abendukoak dira, Hondarribiko eta Irungo datuak
> adibide hartuta, eta baliteke `main` adarreko uneko bertsioarekin guztiz bat ez etortzea.

> [!IMPORTANT]
> Aplikazioak ez du 112 ordezten, ezta abisu ofizialak ere. Zure bizia edo beste norbaitena arriskuan badago, deitu
> 112ra.

---

## Zer den

Argia orduetan joaten denean, mugikorra estaldurarik eta Internetik gabe gera daiteke, hain zuzen ere jakin behar
denean zer egin, non dagoen osasun-zentroa edo nola dauden bizilagunak.

Kit Apagónek ordu horietarako funtsezkoena gordetzen du mugikorrean, behar izan baino lehen:

- **Zer egin**, erakunde ofizialen gomendioekin eta bakoitzaren iturriarekin.
- **Non dagoen** zure udalerrian **erabilgarri dena**: osasun-zentroak, farmaziak, desfibriladoreak, edateko uraren
  iturriak eta gehiago, sarerik gabe dabilen mapa batean.
- **Nola hitz egin inguruan duzunarekin**, Bluetooth bidez eta estaldurarik gabe.
- **Non kontsultatu**, larrialdi baterako aukeratutako gaztelaniazko Wikipediaren 200 artikulu ingururekin.

Aplikazioa instalatu eta zure udalerriaren paketea deskargatu ondoren, dena konexiorik gabe dabil.

Aplikazioa gaztelaniaz eta euskaraz dago, eta mugikorraren hizkuntzari jarraitzen dio. Android 13tik aurrera,
aplikazio honentzat bakarrik ere aukera daiteke hizkuntza, sistemaren ezarpenetan. Wikipediaren artikuluak gaztelaniaz
daude.

## Pantaila-argazkiak

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/imagenes/eu/portada.png" alt="Hasierako pantaila, 112ari buruzko abisuarekin, deitzeko botoiarekin eta funtzio bakoitzerako sarbidearekin" width="240"><br>
      <sub><b>Hasiera.</b> 112ari buruzko abisua, beti bistan.</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/imagenes/eu/guia-tema.png" alt="Gidaren Itzalaldian zehar gaia, gomendioekin eta haren hiru iturriak ikusteko botoiarekin" width="240"><br>
      <sub><b>Gida.</b> Gomendio bakoitza, bere iturri ofizialarekin.</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/imagenes/eu/mapa-ficha.png" alt="Mapa, osasun-zentro baten fitxarekin: helbidea, ordutegia eta deitzeko botoia" width="240"><br>
      <sub><b>Mapa.</b> Leku bakoitzaren fitxa, konexiorik gabe.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/imagenes/eu/lista.png" alt="Udalerriko lekuen zerrenda, motaren araberako iragazkiekin: osasun-zentroak eta desfibriladoreak" width="240"><br>
      <sub><b>Zerrenda.</b> Leku berak, motaren arabera iragazita.</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/imagenes/eu/elegir-municipio.png" alt="Irungo paketea deskargatu aurreko berrespena, haren tamainarekin eta GitHubek IP helbidea ikusiko duela dioen abisuarekin" width="240"><br>
      <sub><b>Deskarga.</b> Tamaina eta zerbitzariak ikusten duena, deskargatu aurretik.</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/imagenes/eu/actualizaciones.png" alt="Eguneraketen pantaila, udalerriko datuen eta oinarrizko Wikipediaren datarekin" width="240"><br>
      <sub><b>Eguneraketak.</b> Zuk eskatzen duzunean bakarrik.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/imagenes/eu/mensajes.png" alt="Inguruko mezuak pantaila piztu aurretik, jakin beharrekoarekin eta ezizenarekin" width="240"><br>
      <sub><b>Inguruko mezuak.</b> Bluetooth bidezko txata, lehenespenez itzalita.</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/imagenes/eu/wikipedia.png" alt="Oinarrizko Wikipediaren hasiera, bilatzailearekin eta gaiekin" width="240"><br>
      <sub><b>Oinarrizko Wikipedia.</b> Aplikazioaren barruan, beste aplikaziorik gabe.</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/imagenes/eu/bateria.png" alt="Bateria aurrezteko aholkuak, iturri ofizial batetik ez datozela dioen abisuarekin" width="240"><br>
      <sub><b>Bateria aurreztu.</b> Zentzuzko aholkuak, hala direla esanda.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/imagenes/eu/portada-claro.png" alt="Hasierako pantaila modu argian, paper koloreko hondoarekin eta 112ari buruzko abisua gorriz" width="240"><br>
      <sub><b>Modu argia.</b> Aplikazioak mugikorraren moduari jarraitzen dio.</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/imagenes/eu/guia-tema-claro.png" alt="Gidaren Itzalaldian zehar gaia, modu argian" width="240"><br>
      <sub><b>Gida, modu argian.</b> Eguzkitan hobeto irakurtzen da.</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/imagenes/eu/mapa-ficha-claro.png" alt="Mapa modu argian, osasun-zentro baten fitxarekin" width="240"><br>
      <sub><b>Mapa, modu argian.</b> Markatzaile berberekin.</sub>
    </td>
  </tr>
</table>

<p align="center">
  <sub>Pantaila-argazkietako eta GIFeko mapa eta lekuak: © <a href="https://www.openstreetmap.org/copyright">OpenStreetMap-eko kolaboratzaileak</a> (ODbL) · Protomaps.</sub>
</p>

## Funtzioak

### Itzalaldi baterako gida

Sei gai: itzalaldia baino lehen, itzalaldian zehar, argia eta beroa arriskurik gabe, hozkailua eta izozkailua, noiz
deitu 112ra eta argia itzultzen denean. Lerro bakoitza berrikusitako iturri ofizial batetik dator, eta aplikazioak gai
bakoitzaren iturriak erakusten ditu. Gaztelaniazko testuak, iturriekin alderatzen direnak, [docs/guia](docs/guia/)
karpetan daude; euskarazko itzulpena, [docs/guia/eu](docs/guia/eu/) karpetan, eta iturriak,
[docs/FUENTES.md](docs/FUENTES.md) fitxategian.

### Konexiorik gabeko mapa

Pakete bat udalerri bakoitzeko, Espainia osorako, OpenStreetMap-etik ateratako mapa eta leku erabilgarriekin:
osasun-zentroak, farmaziak, desfibriladoreak, edateko uraren iturriak, elkarguneak, polizia eta suhiltzaileak. Leku
bakoitzak bere fitxa du, helbidearekin, ordutegiarekin eta telefonoarekin, ezagutzen direnean. Paketeak hilero sortzen
dira, sinatuta daude, eta aplikazioak beti erakusten du datuen data.

### Inguruko mezuak

Inguruko mugikorrekin Bluetooth bidez aritzeko txat publikoa,
[BitChat](https://github.com/permissionlesstech/bitchat) protokoloarekin bateragarria, Interneten beharrik ez duen
zatian. Lehenespenez itzalita dago, pizten den bakoitzean nortasun berri bat erabiltzen du, eta mezuak mugikorraren
memorian bakarrik daude.

### Oinarrizko Wikipedia

Gaztelaniazko Wikipediaren 200 artikulu inguru, irudirik gabe, lehen laguntzei, hotzari eta beroari, elektrizitaterik
gabe larriagotzen diren gaixotasunei eta larrialdi batean baliagarriak diren beste gai batzuei buruz. Aplikazioaren
barruan irakurtzen dira, irakurgailu propio batekin, eta izenburuaren arabera bilatzen dira. Beti iturri ez-ofizial gisa
markatuta agertzen da. Artikuluen zerrenda [docs/wikipedia-esencial.md](docs/wikipedia-esencial.md) fitxategian dago.

### Bateria aurreztu

Mugikorrak gehiago iraun dezan zentzuzko aholkuak, beren pantailan eta iturri ofizial batetik ez datozela dioen abisu
batekin.

### Eguneraketak

Aplikazioa ez da inoiz bere kabuz eguneratzen. "Eguneraketak" atalean zure udalerrien eta oinarrizko Wikipediaren datu
berriagoak bilatzen dituzu, nahi duzunean. Aplikazioak horretarako eta zure udalerriak deskargatzeko bakarrik erabiltzen
du Internet.

## Instalatu

**Oraindik ez dago bertsiorik argitaratuta.** Aplikazioa probatu nahi duenak konpila dezake dagoeneko,
[CONTRIBUTING.md](CONTRIBUTING.md) fitxategian azaltzen den bezala (gaztelaniaz). Lehenengoa ateratzen denean, honela
instalatuko da, Android 8.0 edo berriagoa duen mugikor batean:

1. [Bertsioen](https://github.com/LifeOfAitor/kit-apagon/releases) orrian, deskargatu APKa (aplikazioa instalatzen duen
   fitxategia):
   - `arm64-v8a`, gaur egungo ia mugikor guztietarako;
   - `armeabi-v7a`, 32 biteko zaharretarako, aurrekoa instalatzen ez bada.
2. Ireki fitxategia. Androidek baimena eskatuko du nabigatzailetik edo fitxategi-kudeatzailetik aplikazioak
   instalatzeko. Ondoren ken dezakezu.
3. Ireki aplikazioa konexioarekin eta deskargatu zure udalerria. Une horretatik aurrera, sarerik gabe dabil.

2027an zehar, Googlek urrats gehigarriak eskatzen hasiko da erregistratu gabeko garatzaileen aplikazioak instalatzeko.
Atal honek azalduko ditu, Kit Apagóni eragiten badiote.

### APKa benetakoa dela egiaztatu

Aukerakoa da, eta ordenagailu batean egiten da. Bertsio bakoitzak `SHA256SUMS` fitxategi bat izango du. Fitxategi hori
APKaren karpeta berean dagoela, agindu honek deskarga osorik dagoela egiaztatzen du Linuxen (macOSen, `sha256sum`
ordez `shasum -a 256` erabilita):

```bash
sha256sum --check --ignore-missing SHA256SUMS
```

Nork sinatu duen egiaztatzeko, Androiden tresnetako `apksigner` tresnak ziurtagiriaren SHA-256 aztarna erakusten du.
`app/certificado-de-firma.sha256` fitxategikoaren berdina izan behar du; fitxategi hori lehen bertsioa baino lehen
gehituko da biltegi honetan:

```bash
apksigner verify --print-certs kit-apagon-X.Y.Z-arm64-v8a.apk
```

## Printzipioak

- **Konexiorik gabe, lehenik.** Sareak datuak deskargatzeko edo eguneratzeko bakarrik balio du.
- **Erabateko pribatutasuna.** Konturik, publizitaterik, analitikarik eta jarraipenik gabe. Gordetzen duzuna zure
  mugikorrean geratzen da. Funtsezkoena ez dago Google Playren zerbitzuen mende. Xehetasunak,
  [pribatutasun-politikan](docs/privacidad.eu.md).
- **Mugikor xumeak.** Erreferentziako mugikorra gama baxuko Android bat da, 2 GB RAM dituena eta bateria erdian duena.
  Android 8.0tik aurrera dabil.
- **Iturridun informazioa.** Gidak lerro bakoitzaren iturri ofiziala aipatzen du, eta ofiziala ez dena abisatu egiten da.
- **Librea eta doakoa.** Kode irekia, GPL-3.0-or-later lizentziarekin, kosturik gabe eta datu irekiekin.

## Egoera

Garatzen ari da. Oraindik ez dago bertsiorik argitaratuta: oraingoz, kodetik konpilatzen da,
[CONTRIBUTING.md](CONTRIBUTING.md) fitxategian azaltzen den bezala. Aldaketa bakoitzak proba automatikoak gainditzen
ditu, eta benetako mugikorretan egindako probak [docs/mediciones.md](docs/mediciones.md) fitxategian idazten dira.

## Oinarri dituen datuak eta proiektuak

Kit Apagón datu eta proiektu irekiei esker existitzen da:
[OpenStreetMap](https://www.openstreetmap.org/copyright), lekuetarako eta maparako;
[Protomaps](https://protomaps.com) eta [MapLibre](https://maplibre.org), mapa marrazteko; gaztelaniazko
[Wikipedia](https://es.wikipedia.org); BitChat protokoloa, mezuetarako, eta [INEren](https://www.ine.es) udalerrien
zerrenda. Zerrenda osoa, lizentzia bakoitzarekin eta hura betetzeko moduarekin,
[docs/licencias-de-terceros.md](docs/licencias-de-terceros.md) fitxategian dago.

## Dokumentazioa

Pribatutasun-politika izan ezik, gaztelaniaz dago.

- [Proiektuaren arauak](CLAUDE.md)
- [Erabaki teknikoak](docs/decisiones/README.md)
- [Ikerketa](docs/investigacion/)
- [Segurtasun-edukien iturriak](docs/FUENTES.md)
- [Pribatutasun-politika](docs/privacidad.eu.md)
- [Hirugarrenen lizentziak](docs/licencias-de-terceros.md)
- [Benetako gailuetako neurketak](docs/mediciones.md)

## Lagundu

Nola konpilatu, egiaztatu eta aldaketak proposatu: [CONTRIBUTING.md](CONTRIBUTING.md) (gaztelaniaz).

## Lizentzia

GPL-3.0-or-later. Ikus [LICENSE](LICENSE) eta [0001 erabakia](docs/decisiones/0001-licencia-gpl-3.md).
