# Kit Apagónen pribatutasun-politika

2026ko abenduaren 11ko bertsioa.

## Nork argitaratzen duen aplikazioa

Kit Apagón aplikazio libre eta doako bat da, itzalaldi baterako prestatzeko. Kit Apagón proiektuaren egileek argitaratzen dute.

- Harremanetarako helbide elektronikoa: kitapagon.app@gmail.com
- Iturburu-kodea: https://github.com/LifeOfAitor/kit-apagon

## Laburbilduz

- Aplikazioak ez du konturik, publizitaterik, analitikarik edo jarraipenik.
- Aplikazioak ez dio inori datu pertsonalik bidaltzen: ez bere egileei, ez hirugarrenei.
- Inguruko mezuak pizten baduzu, han idazten duzuna eta zure ezizena Bluetooth bidez iristen dira inguruko mugikorretara, eta inguruko edonork irakur ditzake.
- Aplikazioak gordetzen duena zure mugikorrean geratzen da.
- Aplikazioak ez du 112 ordezten, ezta abisu ofizialak ere.

## Zer gordetzen duen aplikazioak zure mugikorrean

- Deskargatzen dituzun udalerrien mapak eta lekuak.
- Mapak zein udalerri erakusten duen.
- Inguruko mezuak piztuta dagoen ala ez.
- Oinarrizko Wikipedia berriena, Eguneraketak atalean eguneratzen baduzu. Deskargatzen duzun hurrengoak ordezten du, eta bere kabuz ezabatzen da aplikazioaren bertsio berri batek berdina edo berriagoa badakar.

Hori guztia ezabatu egiten da udalerri bat Nire udalerriak atalean ezabatzen duzunean, aplikazioaren datuak ezabatzen dituzunean edo aplikazioa desinstalatzen duzunean. Aplikazioak ez du segurtasun-kopiarik egiten hodeian.

Inguruko mezuak atalari buruz, piztuta dagoen ala ez bakarrik gordetzen da, aplikazioa itxi zelako itzali bazen aplikazioak abisatu ahal izateko. Ez dira gordetzen ez ezizena, ez gakoak, ez mezuak: memorian daude piztuta dagoen bitartean, eta ahaztu egiten dira itzaltzean edo aplikazioa ixtean.

## Zer ateratzen den zure mugikorretik

Zuk eskatzen duzunean bakarrik konektatzen da aplikazioa Internetera: udalerri bat aukeratzean, haren mapa deskargatzean, eguneraketak bilatzean eta haiek deskargatzean. Mapak, udalerrien zerrenda eta oinarrizko Wikipediaren eguneraketak GitHubetik deskargatzen dira, han argitaratzen baitira. GitHub, Inc. enpresaren zerbitzua da, eta Estatu Batuetan du egoitza.

Interneteko edozein deskargatan bezala, GitHubek zure mugikorraren IP helbidea eta eskatzen den fitxategia ikusten ditu. Aplikazioak ez du beste ezer bidaltzen: ez zure izena, ez zure kokapena, ez mugikorraren identifikatzailerik. GitHubek bere pribatutasun-adierazpenaren arabera tratatzen ditu datu horiek: https://docs.github.com/es/site-policy/privacy-policies/github-general-privacy-statement

Mapa eta Wikipedia ez dira Internetera konektatzen: dagoeneko dituzun fitxategiekin bakarrik dabiltza.

Deitu 112ra botoiak telefono-aplikazioa irekitzen du, zenbakia idatzita duela. Deia zuk egiten duzu; Kit Apagónek ez du deitzen, eta ez du deia ikusten.

## Inguruko mezuak

Inguruko mezuak itzalita dago zuk piztu arte. Piztuta dagoen bitartean, zure mugikorrak beste mugikor batzuk bilatzen ditu Bluetooth bidez, aurkitzen uzten du eta inguruan daudenekin konektatzen da, gehienez 8rekin aldi berean. Honako hau bidaltzen die, baita BitChat aplikazioa darabiltenei ere, eta haiek beste batzuei birbidaltzen diete:

- zure ezizena, zuk aukeratzen duzuna;
- piztuta dagoen bitartean zure mugikorra identifikatzen duten bi gako publiko; pizten duzun bakoitzean berriak sortzen dira, inork egun batetik bestera zure jarraipenik egin ez dezan;
- gako horietatik ateratako identifikatzaile labur bat, zure mugikorrak aurkitzen uzteko duen seinalean; hori ere aldatu egiten da pizten duzun bakoitzean;
- idazten dituzun mezuak;
- zure mugikorrak birbidaltzen dituen beste mugikor batzuen mezuak.

Hori guztia publikoa da: inguruan mugikor batekin dagoen edonork irakur dezake, eta edonork jar dezake edozein ezizen. Ez idatzi datu pertsonalik. Horietako ezer ez da Internetetik igarotzen, eta ez da Kit Apagónen egileengana iristen.

## Aplikazioak erabiltzen dituen baimenak

Baimen hauetako batek ere ez du zure kontaktuetarako, argazkietarako, mikrofonorako edo kamerarako sarbiderik ematen, eta aplikazioak ez du inoiz zure kokapena irakurtzen.

- Interneterako sarbidea: udalerrien zerrenda eta mapak deskargatzeko. Aplikazioak eta maparen liburutegiak, MapLibrek, eskatzen dute. Androidek ez du uzten aplikazioz aplikazio kentzen, baina sistema batzuek bai, hala nola LineageOS edo crDroid sistemek: aplikazioaren ezarpenetan, Datu mugikorrak eta Wi-Fia atalean.
- Sarearen egoera ikustea: deskargatu aurretik konexioa izan arte itxaroteko, eta mugikorrak aplikazioaren sarea blokeatuta badu zuri abisatzeko. Aplikazioak eta WorkManagerrek eskatzen dute; azken hori atzeko planoko deskargak egiten dituen Androiden liburutegia da.
- Datuak sinkronizatzeko aurreko planoko zerbitzua: Android 11 arte, mapa baten edo oinarrizko Wikipediaren atzeko planoko deskarga jakinarazpen batekin erakusten da, eta bertan behera uzteko aukera ematen dizu.
- Mugikorra aktibo mantentzea: WorkManagerrek eskatzen du, atzeko planoko deskarga bat eten ez dadin pantaila itzaltzean. Mapa bat edo oinarrizko Wikipedia deskargatzen den bitartean bakarrik aritzen da.
- Mugikorra piztean exekutatzea: WorkManagerrek eskatzen du, mugikorra itzali zenean egiteke zegoen deskarga bati berriro ekiteko. Deskargarik egiteke ez badago, ez du ezer egiten.
- Inguruko gailuak (Android 12tik aurrera): Inguruko mezuak atalak Bluetooth bidez bilatu, bere burua iragarri eta konektatu ahal izateko. Aplikazioak adierazten du ez duela erabiltzen non zauden jakiteko. Inguruko mezuak piztean eskatzen da.
- Bluetooth eta kokapena (Android 11 arte): bertsio horietan, Androidek kokapen-baimena eskatzen du Bluetooth bidez mugikorrak bilatzeko. Aplikazioak ez du kokapena irakurtzen. Inguruko mezuak piztean eskatzen da. Android 10 eta 11 bertsioetan, aplikazioak ez du kokapena "denbora guztian" eskatzen, eta, beraz, aplikazioa irekita dagoenean bakarrik bilatzen ditu inguruko mugikorrak.
- Konektatutako gailuaren aurreko planoko zerbitzua: Inguruko mezuak martxan mantentzen du pantaila itzalita dagoela, eta jakinarazpen bat erakusten du itzaltzeko. Piztuta dagoen bitartean bakarrik dabil.
- Jakinarazpenak erakustea (Android 13tik aurrera): jakinarazpen horretarako bakarrik. Ematen ez baduzu, Inguruko mezuak berdin dabil, eta aplikaziotik itzaltzen duzu.

Baimen horietako edozein ken dezakezu aplikazioaren ezarpenetan; Inguruko mezuak ez da ibiliko berriro eman arte.

Atzeko planoko deskargak udalerri bat aukeratzen duzunean, hura eguneratzeko eskatzen duzunean edo oinarrizko Wikipedia eguneratzeko eskatzen duzunean bakarrik hasten dira, eta aplikaziotik bertan behera utz ditzakezu.

## Zure eskubideak

Aplikazioak datu pertsonalik biltzen ez duenez, egileek ez dute zure daturik, kontsultatzeko, zuzentzeko edo ezabatzeko. Deskargatzean GitHubek ikusten dituen datuei buruz, GitHubengana jo dezakezu. Zure eskubideak errespetatzen ez direla uste baduzu, erreklamazioa aurkez dezakezu Datuak Babesteko Espainiako Agentzian: https://www.aepd.es

## Politika honen aldaketak

Aplikazioak datuekin egiten duena aldatzen badu, politika hau lehenago eguneratuko da, data berri batekin.
