# Licencias de terceros

Todo código, dato o recurso ajeno que use el proyecto aparece aquí antes de incorporarse.

## Código distribuido con la app

Estas librerías forman parte del APK que recibe el usuario. Al compilar, Licensee comprueba que todas tienen
una licencia permitida y genera la lista completa que muestra la app en Acerca de > Licencias de terceros
(decisión 0018); los avisos y las correcciones revisados a mano están en
`app/src/main/assets/acerca-de/avisos-de-terceros.json`.

| Componente | Versión | Licencia | Uso |
|---|---|---|---|
| Jetpack Compose (ui, material3, tooling-preview), mediante el BOM | 2026.11.01 | Apache-2.0 | Interfaz |
| AndroidX Activity Compose | 1.13.0 | Apache-2.0 | Punto de entrada de la interfaz |
| AndroidX Core KTX | 1.19.1 | Apache-2.0 | Utilidades de Android |
| AndroidX Lifecycle (Runtime Compose, ViewModel Compose y ViewModel Navigation 3) | 2.11.1 | Apache-2.0 | Ciclo de vida y estado de las pantallas |
| AndroidX Navigation 3 (runtime y ui) | 1.2.1 | Apache-2.0 | Navegación entre pantallas |
| MapLibre Native para Android, variante OpenGL ES (`android-sdk-opengl`) | 13.7.1 | BSD-2-Clause | Dibujo del mapa |
| MapLibre Java (geojson y turf), incluida por MapLibre | 6.0.1 | MIT | Geometrías del mapa. Sus metadatos publicados dicen Apache-2.0, pero el archivo LICENSE de su repositorio es MIT (comprobado el 2026-11-29) |
| MapLibre Gestures, incluida por MapLibre | 0.0.4 | BSD-2-Clause | Gestos sobre el mapa |
| OkHttp | 5.5.1 | Apache-2.0 | Descargar la lista de municipios y los paquetes (`core:package-download`, decisión 0017). Sustituye a la 4.12.0 que pide MapLibre, que solo usa clases y métodos que siguen igual en la 5.5.1 (comprobado el 2026-11-28); la app tiene la red desactivada para el mapa |
| Okio, incluida por OkHttp | 3.18.1 | Apache-2.0 | Lectura y escritura de datos dentro de OkHttp |
| AndroidX WorkManager (`work-runtime`) | 2.12.0 | Apache-2.0 | Descargar los paquetes en segundo plano (decisión 0017). Sin `work-analytics`, comprobado en el árbol de dependencias |
| AndroidX Room y SQLite, incluidas por WorkManager | 2.7.0 y 2.5.0 | Apache-2.0 | La base de datos interna de WorkManager con sus trabajos pendientes |
| AndroidX App Startup, Tracing y Concurrent Futures, incluidas por WorkManager | 1.2.0, 1.2.0 y 1.1.0 | Apache-2.0 | Arranque de WorkManager, marcas de rendimiento que solo se leen en el propio móvil con herramientas de desarrollo, y tareas asíncronas |
| Guava `listenablefuture`, incluida por WorkManager | 1.0 | Apache-2.0 | Una sola interfaz para tareas asíncronas |
| AndroidX DataStore (`datastore-preferences`) | 1.3.0 | Apache-2.0 | Recordar qué municipio muestra el mapa (decisión 0017) |
| Protocol Buffers lite reempaquetado por DataStore (`datastore-preferences-external-protobuf`) | 1.3.0 | BSD-3-Clause | El formato del archivo en que DataStore guarda las preferencias |
| Timber, incluida por MapLibre | 5.0.1 | Apache-2.0 | Registros internos de MapLibre |
| kotlinx.coroutines, incluida por AndroidX | 1.10.2 | Apache-2.0 | Tareas en segundo plano |
| kotlinx-serialization-json | 1.13.0 | Apache-2.0 | Leer el archivo de lugares de cada paquete |
| Biblioteca estándar de Kotlin | 2.4.21 | Apache-2.0 | Lenguaje |
| zstd-jni (`com.github.luben:zstd-jni`, su AAR para Android) | 1.5.7-28 | BSD-2-Clause | Descomprimir los artículos de la Wikipedia (`feature:wikipedia`, decisión 0022). Lleva una librería nativa de unos 0,5 MB por arquitectura, alineada a páginas de 16 KB (comprobado el 2026-12-03), que incluye la librería Zstandard de Meta (BSD-3-Clause); su aviso está aparte en Acerca de |
| Bouncy Castle (`bcprov-jdk18on`), solo su API ligera | 1.87 | MIT (Bouncy Castle Licence, que es el texto MIT con el titular "The Legion of the Bouncy Castle Inc.") | Firmas Ed25519 y claves X25519 de la malla (`core:mesh`, decisión 0021). Llegará al APK cuando la malla entre en la app; entonces se permitirá su dirección de licencia en Licensee y se corregirá a MIT en `avisos-de-terceros.json` |

## Recursos distribuidos con la app

| Recurso | Origen | Licencia | Cómo se cumple |
|---|---|---|---|
| Estilos del mapa (`feature/map/src/main/assets/map/style/`) | Generados con `@protomaps/basemaps` 5.7.2 | BSD-3-Clause | El aviso de copyright aparece en Acerca de > Licencias de terceros, con el de la organización de las capas de Tilezen (MIT) |
| Fuentes Noto Sans Regular, Medium e Italic (solo tres rangos de caracteres) | `protomaps/basemaps-assets`, commit `028c18f` | SIL Open Font License 1.1 | El texto de la licencia va junto a las fuentes (`assets/map/fonts/OFL.txt`) |
| Iconos del mapa v4 | `protomaps/basemaps-assets`, derivados de `tangrams/icons` | MIT | El texto de la licencia va junto a los iconos (`assets/map/sprites/LICENSE-tangrams-icons.md`) |
| Iconos de los lugares (farmacia, hospital, agua potable, desfibrilador, policía y bomberos) | Maki de Mapbox, commit `28e2a36` | CC0-1.0 (dominio público) | No exige atribución; se cita igualmente. El icono de punto de encuentro es propio del proyecto. |
| Letra Atkinson Hyperlegible, Regular y Bold (`core/ui/src/main/res/font/`) | `google/fonts`, `ofl/atkinsonhyperlegible`, del repositorio `googlefonts/atkinson-hyperlegible` en el commit `1cb3116` | SIL Open Font License 1.1 | "Copyright 2020 Braille Institute of America, Inc." en "Acerca de". El texto de la OFL ya va en la app (`acerca-de/licencias/OFL-1.1.txt`) |
| Iconos de la interfaz (`core/ui/src/main/res/drawable/icon_*.xml`) | Material Symbols, estilo outlined, `google/material-design-icons`, commit `10ecc14` | Apache-2.0 | Citados en "Acerca de"; el texto de la licencia Apache-2.0 ya va en la app. El de la batería está modificado (hueco, para que sea de línea) y su archivo lo dice |
| Wikipedia esencial (`assets/wikipedia/esencial.zim`, decisión 0022) | Generada por la publicación mensual con mwoffliner y guardada en `wikipedia-esencial-AAAA-MM-DD` del repositorio de datos; el APK lleva la fijada en `app/wikipedia-esencial.properties` | CC BY-SA 4.0 | Cada artículo lleva el pie de mwoffliner con la Wikipedia, sus autores y la licencia. Acerca de > Fuentes de los datos cita la Wikipedia, sus autores y la licencia, y dice que no es una fuente oficial. Se distribuye sin cambios |

## Herramientas de compilación y pruebas

No se distribuyen con la app, así que su licencia no condiciona la del proyecto.

| Componente | Versión | Licencia | Uso |
|---|---|---|---|
| Gradle | 9.9.2 | Apache-2.0 | Sistema de compilación |
| Android Gradle Plugin | 9.5.3 | Apache-2.0 | Compilación Android |
| Kotlin Gradle Plugin y compilador de Compose | 2.4.21 | Apache-2.0 | Compilación Kotlin |
| JUnit 4 | 4.13.2 | EPL-1.0 | Tests de Android |
| JUnit 5 (Jupiter), mediante el BOM | 6.1.3 | EPL-2.0 | Tests de los módulos de Kotlin puro |
| kotlin-test | 2.4.21 | Apache-2.0 | Tests |
| kotlinx-coroutines-test | 1.10.2 | Apache-2.0 | Tests de corrutinas |
| Turbine | 1.2.1 | Apache-2.0 | Tests de flujos de datos |
| Kotest (solo `kotest-property`) | 6.2.7 | Apache-2.0 | Pruebas basadas en propiedades del formato de los paquetes, de su descarga y del generador |
| zstd-jni (`com.github.luben:zstd-jni`), su versión para ordenador | 1.5.7-28 | BSD-2-Clause | Descomprimir los archivos ZIM en los tests y en `tools:package-generator`, que comprueba con el lector de la app la Wikipedia esencial de cada mes (decisión 0022). La versión para Android está en la primera tabla |
| python-libzim | 4.1.0 | GPL-3.0-or-later | Generar el archivo ZIM de prueba de `core:zim` (`core/zim/fixtures/generate_fixtures.py`), con contenido propio bajo CC0-1.0 |
| MockWebServer 3 | 5.5.1 | Apache-2.0 | Servidor de prueba para la descarga de los paquetes (`core:package-download`) |
| AndroidX WorkManager Testing | 2.12.0 | Apache-2.0 | Tests del trabajo de descarga en segundo plano |
| Robolectric | 4.18.1 | MIT | Tests de Android sin emulador |
| AndroidX Test (core, ext-junit) y Compose UI Test | 1.7.0, 1.3.0 y BOM | Apache-2.0 | Tests |
| Kover | 0.9.11 | Apache-2.0 | Cobertura de tests |
| ktlint | 1.8.0 | MIT | Formato del código |
| Licensee (`app.cash.licensee`) | 1.14.1 | Apache-2.0 | Comprobar las licencias de las librerías al compilar y generar la lista de Acerca de (decisión 0018) |
| Textos de las licencias de SPDX (`spdx/license-list-data`) | consultados el 2026-11-29 | CC0-1.0 | Los textos de Apache-2.0, MIT, BSD, CC0 y OFL que lleva la app en `assets/acerca-de/licencias/` |
| detekt | 1.23.8 | Apache-2.0 | Reglas de código limpio |
| `@protomaps/basemaps` (Node) | 5.7.2 | BSD-3-Clause | Generar los estilos del mapa (`tools/map-style`) |
| pmtiles (línea de comandos) | 1.31.2 | BSD-3-Clause | Recortar el mapa de cada paquete (`tools/package-generator`, scripts y flujo mensual del repositorio de datos, con su huella SHA-256 fijada) |
| OpenSSL | 3.5.9 | Apache-2.0 | Clave temporal y comprobación independiente de la firma en `scripts/build-region-packages.sh` |
| osmium-tool | 1.19.1 en local; 1.16.0, el paquete de Ubuntu 24.04, en el flujo mensual | GPL-3.0 | Recortar y filtrar los extractos de OpenStreetMap para el generador de paquetes |
| GitHub CLI (`gh`) | la instalada en el ejecutor de GitHub | MIT | Crear, subir y borrar las publicaciones del repositorio de datos (`scripts/publish-monthly-packages.sh`) |
| mwoffliner, en su contenedor oficial (`ghcr.io/openzim/mwoffliner`) | 2.1.1, fijada por su huella | GPL-3.0 | Generar cada mes la Wikipedia esencial en el flujo mensual (`scripts/lib/wikipedia.sh`, decisión 0022). Solo se distribuye el archivo que genera, no el programa |
| Docker | el instalado en el ejecutor de GitHub | Apache-2.0 | Ejecutar el contenedor de mwoffliner |
| actions/checkout | 7.0.1 | MIT | Integración continua en GitHub |
| actions/setup-java | 6.3.0 | MIT | Integración continua en GitHub |
| actions/upload-artifact | 7.0.2 | MIT | Integración continua en GitHub |
| actions/cache (restore y save) | 6.1.0 | MIT | Caché de las dependencias descargadas en la integración continua |
| gradle/actions (solo wrapper-validation) | 6.4.1 | MIT | Comprobar que el lanzador de Gradle es el oficial |

## Datos

| Datos | Licencia | Cómo se cumple |
|---|---|---|
| Teselas de Protomaps derivadas de OpenStreetMap, en los paquetes municipales | ODbL 1.0 (obra producida) | Atribución "© OpenStreetMap (ODbL) · Protomaps" siempre visible sobre el mapa. Los paquetes no van dentro del APK: se instalan aparte. |
| Relación de municipios del INE (`tools/package-generator/data/municipios-ine-2026.csv`), para decidir qué municipios tienen paquete y comprobar que no falta ninguno. A la app solo llega el nombre de cada provincia, dentro de la lista de municipios (decisión 0017) | CC BY 4.0 | El archivo y el informe de cada versión citan "Elaboración propia con datos extraídos del sitio web del INE: www.ine.es". Acerca de > Fuentes de los datos lleva la misma frase. |
| Lugares (`places.json`) extraídos de OpenStreetMap con los extractos de Geofabrik | ODbL 1.0 (base de datos derivada) | Misma atribución visible, y cada ficha indica que el dato viene de OpenStreetMap. El generador es público, así que cualquiera puede rehacer el archivo, como exige la licencia. |
| Artículos de la Wikipedia en español de la Wikipedia esencial (`wikipedia-esencial-AAAA-MM-DD.zim`, publicada cada mes en el repositorio de datos, decisión 0022) | CC BY-SA 4.0 | Cada artículo lleva el pie de mwoffliner con la Wikipedia, sus autores y la licencia, y las notas de cada publicación lo dicen. Se publica sin cambios. Los avisos dentro de la app llegarán con la pantalla de lectura |
| Capturas y GIF del README (`docs/imagenes/`, y los del README en euskera en `docs/imagenes/eu/`), hechos en el móvil de pruebas con el paquete de Hondarribia. No van dentro del APK | ODbL 1.0 (obra producida, por el mapa y los lugares) | La atribución "© OpenStreetMap (ODbL) · Protomaps" se ve en las capturas del mapa y en el GIF, y el README la repite, con el enlace a OpenStreetMap, debajo de todas las capturas. El resto de cada captura es la interfaz de la app: no se ve ningún artículo de la Wikipedia. |
| Colores de la paleta Catppuccin Mocha ([`catppuccin/palette`](https://github.com/catppuccin/palette) 1.8.0), en el modo oscuro de la app y del mapa (decisión 0030) | MIT | Solo se usan los valores de los colores, no su código ni sus archivos. Se cita su origen aquí y en el código del tema. |

## Protocolos implementados

| Protocolo | Licencia de la referencia | Cómo se usa |
|---|---|---|
| Formato de los paquetes de la malla de BitChat (`core:mesh`, decisiones 0003 y 0020) | Especificación (`WHITEPAPER.md`) y app de iOS: Unlicense (dominio público). App de Android: GPL-3.0 | Código propio escrito a partir de la especificación y del código de iOS, revisados en el commit `b763f1b`. Del código de Android solo se han consultado las diferencias con iOS (relleno y descompresión); no se ha copiado nada. Si algún día se copia, se citará aquí |

## Textos de la guía

La guía (`docs/guia/`, decisión 0019) son textos propios redactados a partir de fuentes oficiales: no
copia sus textos, sino los hechos y las recomendaciones, y cada línea cita su fuente. Las fuentes y sus
condiciones están en `docs/FUENTES.md`. La app muestra al final de cada tema sus fuentes, con la fecha y
la atribución que pide cada organismo, y dice que ninguno respalda la app.

| Fuente | Licencia o condiciones | Cómo se cumple |
|---|---|---|
| AESAN, Ministerio de Sanidad, Protección Civil y La Moncloa | Ley 37/2007: citar la fuente y la fecha, sin desnaturalizar ni sugerir respaldo | Organismo, título, fecha y enlace en cada tema; las frases "Origen de los datos" que piden Protección Civil y La Moncloa |
| Junta de Andalucía | CC BY 3.0 ES, con la frase "Información obtenida del Portal de la Junta de Andalucía" en un lugar visible | La frase va junto a la fuente en cada tema que la usa. Quien reutilice los textos de la guía tiene que mantenerla, como exige la licencia |
| Generalitat de Catalunya | Licencia abierta de uso de información de Cataluña | Fuente, fecha de consulta y "Texto traducido y adaptado" o "Texto adaptado" |
| Comisión Europea | CC BY 4.0 | "Obra de la Unión Europea, con licencia CC BY 4.0. Texto traducido y adaptado", con el título y el enlace |
| CDC de Estados Unidos | Dominio público en Estados Unidos, con condiciones: citar a los CDC, no sugerir respaldo, no cambiar el contenido sustancial y decir que el original está gratis en su web | Las cuatro cosas, en la nota junto a la fuente. Como fuera de Estados Unidos puede tener derechos de autor, solo se usan los hechos con redacción propia |

## Compatibilidad con la licencia del proyecto

El proyecto es GPL-3.0-or-later (decisión 0001). Son compatibles el código GPL-3, LGPL, Apache-2.0,
MIT, BSD y de dominio público. Antes de incorporar código GPL-2.0 hay que comprobar si es "or later":
el GPL-2.0 sin esa cláusula no se puede combinar con GPL-3. Las fuentes bajo la SIL Open Font License
se pueden distribuir con software de cualquier licencia, siempre que no se vendan por separado.
