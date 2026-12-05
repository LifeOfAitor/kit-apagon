# Investigación: la Wikipedia sin conexión dentro de la app

Fecha: 2026-12-02. Estado: primera revisión.

## Pregunta

La decisión 0005 dejó la Wikipedia para más adelante. El 2026-11-30 el propietario pidió que viva dentro de Kit
Apagón, sin depender de otras apps como la de Kiwix, aunque ocupe mucho: separada en temas que cada persona
descarga, como los mapas, y con la opción de descargarlo todo. Esta investigación responde:

- qué publica Kiwix en español y cuánto ocupa;
- cómo se leen esos archivos dentro de la app y cuánto pesa hacerlo;
- cómo se descargan y se comprueban;
- qué licencias, avisos y datos personales entran en juego.

## 1. Qué publica Kiwix en español

Kiwix convierte la Wikipedia en archivos ZIM: un solo archivo por colección, con los artículos, las imágenes y
sus índices. Publica cada colección en tres variantes:

- **maxi:** el artículo completo con imágenes;
- **nopic:** el artículo completo sin imágenes, mucho más pequeño;
- **mini:** solo la introducción de cada artículo.

Revisado el 2026-12-02 en `download.kiwix.org`, la versión más reciente de cada colección de la Wikipedia en
español:

| Colección | mini | nopic | maxi | Fecha |
|---|---|---|---|---|
| Toda la Wikipedia | 3,8 GB | 12 GB | 34 GB | octubre de 2026 |
| Lo más consultado (`top`) | 207 MB | 1,1 GB | 3,8 GB | octubre de 2026 |
| Medicina | - | 163 MB | 447 MB | octubre de 2026 |
| Historia | - | 187 MB | 656 MB | octubre de 2026 |
| Geografía | - | 60 MB | 301 MB | octubre de 2026 |
| Química | 13 MB | 38 MB | 128 MB | octubre de 2026 |
| Física | 23 MB | 88 MB | 330 MB | octubre de 2026 |
| Matemáticas | 21 MB | 100 MB | 319 MB | octubre de 2026 |
| Biología molecular y celular | - | 53 MB | 164 MB | octubre de 2026 |
| Cambio climático | 7,4 MB | 27 MB | 59 MB | octubre de 2026 |
| Informática | - | 98 MB | 216 MB | octubre de 2026 |
| Fútbol | - | 576 MB | 1,3 GB | octubre de 2026 |
| Cine | - | 520 MB | 908 MB | octubre de 2026 |
| Cómics | - | 89 MB | 135 MB | octubre de 2026 |
| Baloncesto | - | 77 MB | 188 MB | septiembre de 2026 |
| Venezuela | - | 66 MB | 189 MB | septiembre de 2026 |

Fuera de la Wikipedia, Kiwix también publica en español Wikiviajes (41 MB sin imágenes), Wikilibros (89 MB) y el
Wikcionario (625 MB). Quedan fuera de esta decisión, que es solo de la Wikipedia.

"Descargarlo todo" solo tiene sentido como el archivo de toda la Wikipedia: los temas son partes de ella, y
descargarlos uno a uno repetiría artículos. Sin imágenes son 12 GB, más de lo que tiene libre un móvil de gama
baja típico.

## 2. Cómo es un archivo ZIM

Comprobado leyendo la cabecera de `wikipedia_es_medicine_nopic_2026-10.zim` (sin descargarlo entero):

- formato ZIM 6.3, con 58 677 entradas en 513 bloques;
- los bloques van comprimidos con zstd;
- trae una lista de títulos ordenados (tipo `application/octet-stream+zimlisting`) y un índice de búsqueda de
  texto completo de Xapian (`application/octet-stream+xapian`);
- los artículos son HTML con su CSS y algo de JavaScript.

La especificación del formato es pública (openzim.org). Los archivos antiguos usaban compresión xz; los que
publica Kiwix hoy usan zstd.

## 3. Cómo leerlos dentro de la app

### A. La librería oficial de Kiwix, `org.kiwix:libkiwix`

Es la que usa la app de Kiwix para Android: un envoltorio de Java sobre libkiwix y libzim, escritas en C++.

- Última versión estable: 2.7.0, del 2026-10-21 (más de dos semanas, decisión 0010). Admite Android 7 en adelante.
- Licencias: GPL-3.0 el paquete, y libzim GPLv2 o posterior; las dos son compatibles con la GPL-3.0-or-later del
  proyecto.
- Trae todo hecho: lectura, búsqueda por título con sugerencias y búsqueda de texto completo.
- **Peso:** el paquete ocupa 59 MB. Para arm64 lleva 53,4 MB de librerías nativas (libkiwix 28,3 MB, libzim
  18,4 MB y sus envoltorios). Kit Apagón ocupa hoy 15,7 MB en arm64 (`docs/mediciones.md`): la app pasaría a
  unos 69 MB, o a unos 31 MB de descarga y 69 MB instalada si las librerías se guardan comprimidas. Lo pagaría
  todo el que instala la app, use la Wikipedia o no.
- Es código nativo: un fallo en él cierra la app entera, y no se puede probar con los tests de Kotlin puro.

### B. Un lector propio en Kotlin y un descompresor zstd

Leer un ZIM solo necesita la cabecera, la lista de entradas ordenada por ruta, los bloques y la lista de
títulos. Lo único que no se puede escribir razonablemente a mano es el descompresor zstd:

- `com.github.luben:zstd-jni`, licencia BSD-2-Clause: 0,49 MB de librería nativa en arm64. Su última versión, la
  1.6.0-1, es del 2026-11-25: según la decisión 0010 habría que usar la anterior hasta que cumpla dos semanas.
- `aircompressor`, el descompresor de Java puro conocido, usa `sun.misc.Unsafe` y en sus versiones nuevas pide
  Java 22: no hay garantía de que funcione en Android 8.

Lo que da y lo que no:

- la app crece unos 0,5 MB;
- el lector va en un módulo de Kotlin puro y se prueba en el ordenador como el resto del núcleo;
- se puede buscar por título, con la lista de títulos ordenados del propio archivo;
- **no hay búsqueda de texto completo**: el índice de Xapian no se puede leer sin Xapian;
- el formato hay que mantenerlo: si Kiwix cambia algo, hay que seguirlo.

Los archivos de prueba de openzim (`zim-testing-suite`) no tienen licencia, así que no se pueden copiar al
repositorio. Los archivos de prueba se generarían con la herramienta oficial de escritura (python-libzim), que
es otra implementación del formato y por eso sirve para comprobar el lector, y se probaría además con un archivo
real de Kiwix en el móvil.

### Descartadas

- **Abrirla en la app de Kiwix:** el propietario lo descartó el 2026-11-30.
- **Generar nuestros propios paquetes desde los volcados de la Wikipedia:** repetiría el trabajo de Kiwix con
  varios GB al mes en GitHub Actions.

## 4. Cómo mostrarlos

Los artículos son HTML: se muestran en un WebView del sistema, que existe también en los Android sin servicios
de Google (principio 8). La app le sirve cada archivo desde el ZIM interceptando sus peticiones, y no le deja
salir a la red ni leer archivos del móvil. El WebView no tiene acceso a nada de la app.

## 5. Cómo descargarlos y comprobarlos

- Los servidores de Kiwix publican junto a cada archivo su huella SHA-256 y permiten reanudar descargas
  (`Accept-Ranges`), como los paquetes de mapas. Redirigen a réplicas en varios países.
- **Opción 1:** la app consulta el catálogo de Kiwix (OPDS) y descarga con la huella que da Kiwix.
- **Opción 2:** la publicación mensual (decisión 0014) añade al índice firmado la lista de colecciones que ofrece
  la app, con su dirección, su tamaño y su huella SHA-256 copiada de Kiwix. La app comprueba lo descargado con
  la firma de siempre y no depende del formato del catálogo de Kiwix. GitHub no admite archivos de más de 2 GB,
  así que los ZIM se siguen descargando de Kiwix: solo la lista va en nuestro índice.

La descarga usaría WorkManager como los mapas (decisión 0017): en segundo plano, reanudable, comprobando antes el
espacio libre y avisando del tamaño.

## 6. Licencias, avisos y privacidad

- **Licencia del contenido:** el texto de la Wikipedia es CC BY-SA 4.0. Hay que citar la Wikipedia y sus autores
  y la licencia en cada artículo, y registrar la colección en `docs/licencias-de-terceros.md`.
- **No es una fuente oficial** (principio 9): la app tiene que decirlo de forma visible y mantenerla separada de
  la guía, que sí lo es.
- **Privacidad:** al descargar, Kiwix y sus réplicas ven la dirección IP del móvil y qué archivo se pide. La
  política de privacidad tendría que decirlo, como ya dice lo de GitHub.

## 7. Un mínimo que tenga todo el mundo

El 2026-12-02 el propietario propuso que, como con los mapas, todo el mundo tenga sí o sí un mínimo de la
Wikipedia, y que el resto sean paquetes opcionales.

- **Dentro de la app no cabe.** El paquete más pequeño de Kiwix con algo útil en una emergencia es Medicina sin
  imágenes, 163 MB: la app pasaría de 16 a unos 180 MB y solo se actualizaría con cada versión de la app.
- **Medicina sin imágenes para todos** son 163 MB por móvil, sobre todo de artículos que en un apagón no hacen
  falta.
- **Una "Wikipedia esencial" propia:** unos cientos de artículos elegidos y sin imágenes, descargados siempre con
  el municipio. Es lo que mejor encaja con la idea del propietario.

Cómo se haría, comprobado el 2026-12-02:

- **mwoffliner**, la herramienta de Kiwix que genera sus archivos (licencia GPL-3.0, versión 2.1.1 del
  2026-10-06), acepta una lista de artículos (`--pageList`) y el formato sin imágenes (`--format=nopic`). Kiwix
  recomienda su contenedor oficial, que ya trae Redis y Node, así que funciona en GitHub Actions sin instalar
  nada.
- **Exige un correo de contacto real** (`--adminEmail`), que va en cada petición para que la Wikipedia sepa
  quién descarga, como pide su norma de identificación de clientes. Sería el correo del proyecto,
  kitapagon.app@gmail.com.
- **A cada artículo le añade un pie en español** con el autor y la licencia: "Este artículo ha sido escrito por
  ... El texto está disponible bajo la licencia ...".
- **Tamaño estimado:** el paquete de Medicina sin imágenes tiene 56 839 artículos en 171 MB, unos 3 KB por
  artículo con sus índices. Los artículos que se elegirían son más largos que la media: entre 300 y 500 artículos
  rondarían de 4 a 8 MB. Hay que medirlo con el primer archivo generado.
- **Carga para la Wikipedia:** unos cientos de artículos al mes, una cantidad mínima.

Lo que cuesta:

- **Elegir los artículos** es trabajo editorial. La lista tiene que vivir en el repositorio, con un criterio
  escrito, y revisarse como los textos de la guía.
- **Generarla cada mes** añade un paso a la publicación. Si un mes falla, no debe impedir que se publiquen los
  mapas: se mantendría la del mes anterior.
- **Sigue sin ser una fuente oficial**, aunque la elijamos nosotros. La guía va primero.

## 8. Prueba con la lista aprobada

El 2026-12-02 se generó la Wikipedia esencial en el Mac del propietario, con el contenedor oficial
`ghcr.io/openzim/mwoffliner:2.1.1` (huella `sha256:22a3de6ad5bf5bb8f5f806d469fce7d1f4f7d5f04d02fe350641438c4b3745bb`)
y los 199 artículos de `docs/wikipedia-esencial.md`. Después se borraron la imagen y los archivos.

- **Resultado:** 4,3 MB en unos 3,5 minutos. Están los 199 artículos y unas 1250 redirecciones, como
  «Hipotension» hacia «Hipotensión», que ayudan a la búsqueda por título.
- **Opciones:**
  - `--format=nopic` (sin imágenes);
  - `--withoutZimFullTextIndex` (sin el índice de Xapian, que el lector no usa);
  - `--minifyHtml`;
  - `--customMainPage="Primeros auxilios"`;
  - título, descripción, idioma (`spa`) y editor (Kit Apagón) propios;
  - el correo del proyecto como contacto.
- **Lo que destapó:** sin `--customMainPage`, mwoffliner genera una portada con una miniatura de cada artículo,
  y metió un GIF animado de 19 MB; el archivo ocupó 26 MB. La opción `novid` no lo quita. Con un artículo como
  portada, desaparece.
- **Comprobaciones:**
  - cada artículo lleva el pie de licencia en español;
  - el lector `core:zim` abre el archivo, encuentra la portada y busca por título (por ejemplo, «monóx» encuentra
    «Monóxido de carbono»).

Con 4,3 MB, la esencial cabe dentro de la app. El propietario decidió ese mismo día que venga en el APK y se
actualice cada mes (decisión 0022).

## 9. La pantalla de lectura

Comprobado el 2026-12-03, antes de escribir la pantalla (paso 5 de la decisión 0022):

- **zstd-jni para Android (1.5.7-28):**
  - su AAR lleva la librería nativa para cada arquitectura: 487 KB en arm64-v8a y 370 KB en armeabi-v7a;
  - sus segmentos están alineados a 16 KB, como exige Android 15 a las librerías nativas;
  - no trae reglas para R8, y su código nativo busca sus clases por nombre: la app las conserva todas.
- **Android 16 tiene su propia `com.github.luben.zstd.ZstdInputStream`.** Viene de la copia de commons-compress de
  AOSP, que la incluye como sustituta para no depender de zstd-jni: su constructor solo lanza
  `UnsupportedOperationException`. Robolectric la carga en lugar de la de la librería con Android 16, y no con
  Android 8. No se ha comprobado si un móvil real con Android 16 hace lo mismo con `ZstdInputStream`. Para no
  depender de eso, la app usa `ZstdInputStreamNoFinalizer`, que hace lo mismo y no tiene copia en Android.
- **Los artículos de mwoffliner 2.1.1 funcionan sin JavaScript:**
  - la página empieza con la clase `client-nojs` y trae estilos para ese caso;
  - tiene `viewport` para el móvil y no pliega las secciones;
  - su único JavaScript propio pagina las categorías.

  La vista los muestra con el JavaScript apagado.
- **La vista no sale del archivo:** cada petición pasa por la app, que solo sirve lo que hay en el ZIM. Las
  direcciones usan el dominio `wikipedia.invalid`, que ningún servidor puede tener. La vista tampoco tiene acceso a
  archivos, almacenamiento ni ubicación, y lleva desactivado Safe Browsing, que consultaría a Google cada dirección.
- **La esencial se lee dentro del APK:**
  - el APK la guarda sin comprimir;
  - `AssetManager.openFd` da el archivo del APK, la posición y el tamaño;
  - el lector la lee ahí mismo, sin copiarla al móvil.

  Robolectric también lo permite, así que se prueba en los tests de la app.

**Los paquetes de Kiwix, con el JavaScript apagado (2026-12-03):**

- sus artículos se leen bien, como los de la esencial;
- su portada no: la que genera mwoffliner tiene 100 enlaces a artículos, pero los coloca con JavaScript
  (`masonry.min.js`, `page_list_home.js`) y sin él sale en blanco. Comprobado con Cambio climático en el A51.

El propietario decidió mantener el JavaScript apagado, también en los paquetes, por seguridad. Los paquetes se
buscan por título y la pantalla no ofrece su portada. Un índice de la A a la Z para ellos queda pendiente.

**Prueba en el A51 (Android 16, 2026-12-03)**, con la versión de depuración:

- la librería nativa de zstd carga y la esencial abre, con su fecha y su portada;
- la búsqueda, los artículos y los enlaces entre ellos funcionan. El botón atrás vuelve al artículo anterior y
  después a la búsqueda, que conserva lo escrito;
- un enlace a otra web no se abre y la pantalla lo dice;
- los contadores de red de Android (`dumpsys netstats`, actualizados a la fuerza antes y después) no cambian
  mientras se leen varios artículos: la lectura no usa la red;
- mwoffliner deja recuadros vacíos donde iban las imágenes. Ocupan sitio y quedan para la revisión del diseño.

## Fuentes

- https://download.kiwix.org/zim/wikipedia/ (lista de archivos, revisada el 2026-12-02), y los archivos `.sha256`
  de cada colección.
- Cabecera de `https://download.kiwix.org/zim/wikipedia/wikipedia_es_medicine_nopic_2026-10.zim`, leída por
  partes el 2026-12-02.
- https://wiki.openzim.org/wiki/ZIM_file_format (especificación del formato).
- https://repo1.maven.org/maven2/org/kiwix/libkiwix/2.7.0/ (paquete, licencia y versión mínima de Android).
- https://github.com/kiwix/java-libkiwix y https://github.com/openzim/libzim (licencias).
- https://repo1.maven.org/maven2/com/github/luben/zstd-jni/1.6.0-1/ (paquete y licencia).
- https://github.com/airlift/aircompressor (requisitos).
- https://github.com/openzim/zim-testing-suite (sin licencia, revisado el 2026-12-02).
- https://github.com/openzim/mwoffliner (licencia, `README.md`, `docker/Dockerfile`, `res/templates/footer.html`
  y `translation/es.json`, revisados el 2026-12-02).
- https://repo1.maven.org/maven2/com/github/luben/zstd-jni/1.5.7-28/ (AAR, código fuente y licencia, revisados el
  2026-12-03) y https://github.com/facebook/zstd (licencia de Zstandard).
- https://android.googlesource.com/platform/external/apache-commons-compress/ (la `ZstdInputStream` sustituta,
  revisada el 2026-12-03).
- https://library.kiwix.org/catalog/v2/entries?lang=spa (número de artículos del paquete de Medicina).
- https://foundation.wikimedia.org/wiki/Policy:User-Agent_policy (identificación de los clientes con un contacto,
  revisada el 2026-12-02).
