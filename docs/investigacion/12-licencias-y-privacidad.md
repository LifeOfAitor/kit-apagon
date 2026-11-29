# Investigación: licencias, avisos legales y privacidad en la app

Fecha: 2026-11-29. Estado: primera revisión.

## Pregunta

Antes de enseñar la app fuera del proyecto hay que cumplir tres cosas que siguen pendientes:

- mostrar dentro de la app las licencias de lo que se distribuye con ella, como exigen varias de esas
  licencias (`docs/licencias-de-terceros.md`, apartado "Pendiente antes de la primera publicación");
- mostrar los avisos legales de la propia app, que es GPL-3.0-or-later (decisión 0001);
- tener una política de privacidad.

El propietario ya decidió dónde va todo esto: una pantalla "Acerca de" accesible desde una esquina de la
pantalla de inicio, sin pantalla de ajustes por ahora, y con la política publicada también en el
repositorio. Quedaba por investigar cómo se construye la lista de licencias, qué avisos son obligatorios y
qué debe decir la política.

## 1. La lista de licencias

### Cuántas librerías hay

La versión final de la app lleva 152 artefactos de terceros, contando los que llegan dentro de otros:
149 con licencia Apache-2.0, 2 con BSD-2-Clause (MapLibre y sus gestos) y 1 con BSD-3-Clause (la copia de
Protocol Buffers que reempaqueta DataStore). Medido el 2026-11-29 con la herramienta Licensee sobre la
variante de publicación.

Mantener esa lista a mano ya falló una vez: Okio estuvo dentro de la app sin anotarse hasta la parte 3c-2.

### Herramientas probadas

Las dos se probaron en el proyecto, con Gradle 9.9.2 y el plugin de Android 9.5.3, sin integrar nada:

| | Licensee (Cash App) | AboutLibraries (Mike Penz) |
|---|---|---|
| Versión estable más reciente | 1.14.1, del 2025-10-09 | 15.3.0, del 2026-10-13 |
| Licencia | Apache-2.0 | Apache-2.0 |
| Funciona en el proyecto | Sí | Sí |
| Para la compilación si aparece una licencia no permitida | Sí: se le da la lista de licencias SPDX permitidas | No: solo genera la lista |
| Copia la lista a la app | Sí, como `asset` (`bundleAndroidAsset`) | Sí, como recurso `raw` |
| Incluye el texto completo de las licencias | No | No sin conexión: lo descarga de SPDX si se le permite usar la red |
| Usa la red al compilar | No consta | Solo si se activa; tiene un modo sin conexión |
| Aviso de Gradle | Usa una función que desaparecerá en Gradle 11 | El mismo aviso |
| Mantenimiento | Sin versiones nuevas desde octubre de 2025 | Activo |

Ninguna de las dos necesita una librería dentro de la app: basta con leer el JSON que generan.

### Los metadatos publicados pueden estar mal

Las dos herramientas leen la licencia que cada librería declara al publicarse, y las dos dieron el mismo
error: MapLibre Java (`android-sdk-geojson` y `android-sdk-turf`) declara Apache-2.0, pero el archivo
`LICENSE` de su repositorio es MIT ("Copyright (c) 2018 Mapbox"). El registro del proyecto ya lo tenía
bien. Cualquier lista automática necesita, por tanto, un archivo de correcciones revisado a mano.

### Lo que ninguna herramienta cubre

- Los recursos que no son librerías: los estilos del mapa (BSD-3-Clause), las fuentes Noto Sans (OFL-1.1),
  los iconos del mapa (MIT) y los de los lugares (CC0-1.0).
- Los avisos de copyright de cada componente BSD o MIT, que esas licencias obligan a reproducir y que los
  metadatos no traen.
- Los textos completos de las licencias.
- Las atribuciones de los datos: OpenStreetMap y Protomaps (ODbL 1.0, ya visible sobre el mapa) y el INE
  (CC BY 4.0, por los nombres de las provincias).

## 2. Avisos obligatorios

- **Apache-2.0:** entregar una copia de la licencia y, si el componente tiene archivo `NOTICE`, su
  contenido.
- **BSD-2-Clause y BSD-3-Clause:** reproducir el aviso de copyright, la lista de condiciones y la renuncia
  de garantía "en la documentación u otros materiales" que acompañan a la distribución binaria.
- **MIT:** incluir el aviso de copyright y el de permiso en todas las copias.
- **OFL-1.1:** ya se cumple con el texto junto a las fuentes (`assets/map/fonts/OFL.txt`).
- **CC BY 4.0 (INE):** citar la fuente con la frase que ya usa el proyecto.
- **GPL-3.0 de la propia app:** la licencia define los "Appropriate Legal Notices" de una interfaz
  interactiva: una opción cómoda y bien visible que muestre un aviso de copyright, diga que no hay
  garantía, que se puede redistribuir bajo la GPL y cómo ver una copia de la licencia. La sección 5(d) lo
  exige a quien modifique la app si el original ya los muestra; mostrarlos es también la práctica que
  recomienda la propia GPL. Además, quien distribuye el binario debe dar acceso al código fuente: el
  enlace al repositorio público lo cubre.

## 3. Política de privacidad

### Qué exige la ley

- El artículo 13 del RGPD obliga a informar "cuando se obtengan de un interesado datos personales". La app
  no obtiene ninguno: todo lo que guarda (municipios elegidos, el municipio que se muestra) se queda en el
  móvil, y no hay servidor del proyecto. Lo único que sale del móvil es la petición de descarga, en la que
  GitHub ve la dirección IP; ese tratamiento lo hace GitHub en sus servidores.
- La LSSI-CE define los servicios de la sociedad de la información como los prestados "normalmente a
  título oneroso" o que "constituyan una actividad económica para el prestador". Una app gratuita, sin
  publicidad y sin actividad económica probablemente queda fuera de sus obligaciones de información. Es
  una lectura del texto, no una conclusión jurídica.

### Qué recomienda la AEPD

La nota técnica de la AEPD sobre apps (2019) pide, entre otras cosas:

- que la política esté en la propia app y en la tienda, a un máximo de dos pulsaciones;
- que identifique al responsable;
- que sea concreta, en castellano y en un lenguaje adecuado, sin cláusulas genéricas como "recopilamos
  sus datos para mejorar su experiencia";
- que explique cada permiso que pide la app, también los que añaden las librerías, para qué se usa,
  si actúa en segundo plano y cómo revocarlo.

### Qué exige Google Play

Google Play exige enlazar una política de privacidad en la ficha y dentro de la app "even if your app
doesn't access personal or sensitive user data", publicada en una página pública que no sea un PDF. No es
prioritario (decisión 0002 y principio 8), pero conviene escribirla ya de forma que sirva también allí.

### Permisos de la versión final

Leídos del APK de publicación con `aapt2` el 2026-11-29:

| Permiso | Lo añade | Para qué |
|---|---|---|
| `INTERNET` | Kit Apagón y MapLibre | Descargar la lista de municipios y los mapas |
| `ACCESS_NETWORK_STATE` | Kit Apagón y WorkManager | Esperar a tener conexión y saber si el móvil bloquea la red de la app |
| `FOREGROUND_SERVICE` y `FOREGROUND_SERVICE_DATA_SYNC` | Kit Apagón | La descarga con notificación hasta Android 11 |
| `WAKE_LOCK` | WorkManager | Que una descarga en segundo plano no se corte con la pantalla apagada |
| `RECEIVE_BOOT_COMPLETED` | WorkManager | Retomar las descargas pendientes tras reiniciar el móvil |
| `ACCESS_WIFI_STATE` | MapLibre | Nada que use la app: sirve a los mapas en línea, que están desactivados |

El último se puede quitar del manifiesto como ya se hizo con los permisos de ubicación de MapLibre
(decisión 0010), comprobando antes que el mapa sigue funcionando.

### Quién figura como responsable

Hablado con el propietario el 2026-11-29: figura él como autor del proyecto, con un correo propio del
proyecto en lugar del personal. Si un ayuntamiento distribuye la app oficialmente, la política se adaptará
con él.

## Fuentes

- https://github.com/cashapp/licensee y https://repo1.maven.org/maven2/app/cash/licensee/licensee-gradle-plugin/maven-metadata.xml
- https://github.com/mikepenz/AboutLibraries y https://repo1.maven.org/maven2/com/mikepenz/aboutlibraries-core/maven-metadata.xml
- https://github.com/maplibre/maplibre-java/blob/main/LICENSE
- https://www.gnu.org/licenses/gpl-3.0.html (sección 0, definición de "Appropriate Legal Notices", y
  sección 5(d))
- https://www.boe.es/buscar/doc.php?id=DOUE-L-2016-80807 (RGPD, artículos 4 y 13)
- https://www.boe.es/buscar/act.php?id=BOE-A-2002-13758 (LSSI-CE, anexo)
- https://www.aepd.es/guias/nota-tecnica-apps-moviles.pdf (AEPD, "El deber de informar y otras medidas de
  responsabilidad proactiva en apps para dispositivos móviles", 2019)
- https://support.google.com/googleplay/android-developer/answer/9859455
- Pruebas propias de Licensee 1.14.1 y AboutLibraries 15.3.0 en el proyecto, y lectura de los permisos del
  APK con `aapt2`, el 2026-11-29.
