# Kit Apagón: normas del proyecto

Aplicación móvil que funciona sin conexión para la próxima caída de la red eléctrica:
información local en caché, mensajería en malla por Bluetooth y guía sin conexión.
Es una herramienta de emergencia: la fiabilidad está por encima de la velocidad de desarrollo.

## Principios innegociables

1. **La app no puede fallar.** Todo el código de lógica tiene tests unitarios. Nada se integra sin tests en verde.
2. **Investigar antes de decidir.** Toda decisión técnica relevante se documenta en `docs/decisiones/`
   (un archivo por decisión: contexto, alternativas consideradas, decisión y consecuencias).
3. **Coste cero.** Solo herramientas, servicios y datos gratuitos. Cualquier gasto lo decide el propietario.
4. **Nada ilegal.** Antes de reutilizar código, datos o textos se comprueba su licencia y se anota en
   `docs/licencias-de-terceros.md`. Sin datos personales fuera del dispositivo.
5. **Poco a poco.** Incrementos pequeños, cada uno verificado antes de pasar al siguiente.
6. **Sin conexión primero.** Todo lo esencial funciona sin red una vez instalada la app y descargado
   el paquete local. La red solo se usa para descargar o actualizar ese paquete.
7. **Móviles modestos.** El dispositivo de referencia es un Android de gama baja con 2 GB de RAM y la
   batería al 50 %. Sin animaciones costosas y con un modo de ahorro real. Cualquier función que use
   radio (Bluetooth, GPS, Wi-Fi) justifica su consumo, y el consumo se mide, no se supone.
8. **Privacidad total.** Sin cuentas, sin rastreo y sin analítica ni informes de errores de terceros.
   Los datos personales (plan familiar, ficha médica, etc.) se quedan solo en el dispositivo.
   Lo esencial no depende de los servicios de Google Play.
9. **Información fiable y con fuente.** Cada contenido de seguridad (guías, listas de comprobación)
   cita su fuente oficial en `docs/FUENTES.md`, con fecha de revisión. La app nunca sustituye al 112
   ni a los avisos oficiales, y lo dice de forma visible.

## Código limpio

- Nombres descriptivos y completos. Sin abreviaturas crípticas (`messageRepository`, no `msgRepo`).
- Funciones pequeñas con una sola responsabilidad.
- Sin código muerto, sin código comentado, sin TODO sin issue asociada.
- Los comentarios explican el porqué, nunca el qué.
- Identificadores y comentarios del código en inglés; documentación y textos de la interfaz en español.
- Sin emojis en el código, en los commits ni en la documentación.

## Stack

- Kotlin nativo, Android primero. iOS en una fase posterior.
- Licencia GPL-3.0-or-later y repositorio público (decisión 0001).
- Android 8.0 (API 26) como mínimo (decisión 0002).
- Malla Bluetooth compatible con el protocolo de BitChat, solo la parte sin internet (decisión 0003).
  La primera versión es solo el chat público: apagada por defecto, con una identidad nueva en cada sesión
  y los mensajes solo en memoria; los mensajes privados quedan para después (decisión 0020).
- Mapas con MapLibre y PMTiles; cada usuario descarga el paquete de su municipio. Cobertura: toda
  España, sin impedir otros países (decisión 0004).
- Guía propia con fuentes oficiales; Kiwix más adelante (decisión 0005). Los textos están en `docs/guia/`,
  un archivo por tema, con la fuente de cada línea; los tests fallan si una línea no tiene fuente o si la
  fuente no está "Revisada" en `docs/FUENTES.md`. Antes de añadir o cambiar una línea se compara con el
  texto original de su fuente (decisión 0019).
  Única excepción: los consejos para ahorrar batería (`docs/consejos/bateria.md`), de sentido común y sin fuente
  oficial, en su propia pantalla y con un aviso que lo dice (decisión 0026).
- Wikipedia dentro de la app, sin otras apps (decisión 0022): un lector de ZIM propio en Kotlin puro
  (`core:zim`) con zstd-jni y búsqueda solo por título. La app trae dentro una Wikipedia esencial de unos
  cientos de artículos (`docs/wikipedia-esencial.md`, 4,3 MB), generada cada mes con mwoffliner y actualizable
  desde la pantalla "Actualizaciones". No hay paquetes de Kiwix: si hace falta más, crece la esencial
  (decisión 0023). Siempre marcada como fuente no oficial y separada de la guía. La que va en el APK la fija `app/wikipedia-esencial.properties`
  (dirección de su publicación permanente, tamaño y SHA-256): la compilación la descarga y rechaza otra.
- Un paquete por municipio (código INE, margen de 3 km, zoom máximo 14), generado cada mes en GitHub
  Actions, con índice firmado y huellas SHA-256 que permiten usar réplicas (decisión 0006). Límites y
  códigos de OpenStreetMap, firma ECDSA P-256 (Ed25519 no existe de serie en Android 8) y publicación
  desde el repositorio `kit-apagon-datos` (decisión 0013). Un tar sin comprimir por provincia y
  descargas parciales: el índice da la posición de cada archivo dentro del tar (decisión 0014). El
  índice va en dos niveles y con gzip: una lista firmada de nombres y un archivo por provincia; la app
  descarga con WorkManager y muestra la fecha de los datos (decisión 0017).
  El trabajo programado se ejecuta los días 2 a 8 y no hace nada si el mes ya está publicado
  (decisión 0015). Los municipios oficiales que no salen bien del extracto se piden a Overpass, como
  mucho 20 al mes (decisión 0016). La clave pública del índice está en `tools/package-generator/data/`;
  la privada nunca se guarda en un repositorio: solo en el secreto de `kit-apagon-datos` y en el gestor
  de contraseñas del propietario.
- Datos oficiales de los ayuntamientos en GeoJSON o CSV, publicados en su dominio oficial, validados
  automáticamente y guardados en una capa separada de OpenStreetMap (decisión 0007).
- Lugares del municipio en `places.json` dentro de cada paquete, leídos a memoria; Room solo para los
  datos que escribe la app. Generados por `tools:package-generator` a partir de OpenStreetMap
  (decisión 0011).
- Arquitectura en capas con módulos de Gradle; la lógica sin dependencias de Android va en módulos de
  Kotlin puro. Compose, MapLibre Native dentro de `AndroidView`, inyección manual, Room, DataStore,
  WorkManager, OkHttp, kotlinx.serialization y ACRA (decisión 0008).
- Solo versiones estables, fijadas en `gradle/libs.versions.toml`; nada en alfa o beta en el código que
  llega al usuario. Al añadir o actualizar una librería que llega al usuario, se elige la última
  versión estable con al menos dos semanas publicada (decisión 0010). Toda librería nueva se registra
  en `docs/licencias-de-terceros.md`.
- Los módulos de Kotlin puro también se ejecutan en Android 8: solo pueden usar APIs de Java
  disponibles en Android 8 (API 26). Por ejemplo, `InputStream.readNBytes` no está disponible.
- Calidad: JUnit 5 y kotlin.test en Kotlin puro, JUnit 4 con Robolectric donde Android lo exija,
  Turbine, Kotest para pruebas basadas en propiedades, objetos falsos antes que MockK, Kover, ktlint,
  Android Lint con avisos como errores y detekt 1.23.8 como herramienta independiente.
- Dispositivo de pruebas disponible: un Samsung Galaxy A51 con crDroid (Android 16, 4 GB de RAM). No es
  de gama baja ni cubre Android 8 a 11 (ver `docs/mediciones.md`). El emulador no sirve para probar
  Bluetooth: la lógica de la malla se prueba sin radio, y la radio, en el A51 contra móviles prestados con
  BitChat. La malla no se enseña sin haber funcionado antes entre dos móviles reales (decisión 0009).
- Castellano (idioma de reserva, `res/values`) y euskera (`res/values-eu`), con los idiomas de Android y sin selector
  propio (decisión 0029). Todo texto nuevo va en los dos idiomas, también los de `docs/guia/eu/`, `docs/consejos/eu/` y
  `docs/privacidad.eu.md`: los tests fallan si falta uno. Fechas, horarios y tamaños salen de `core:language`.
- Diseño: Rice en modo oscuro (Catppuccin Mocha sobre negro puro) y Diorama en modo claro (decisión 0030). Colores,
  radios, espacios y botones salen solo de `core:ui`; un test falla si una pantalla escribe un color suelto.
- El resto de decisiones, y las pendientes, están en `docs/decisiones/README.md`.

## Compilar y comprobar

- `JAVA_HOME` debe apuntar a un JDK 21; en este Mac, el de Android Studio:
  `/Applications/Android Studio.app/Contents/jbr/Contents/Home`.
- `./gradlew verifyAll` ejecuta todas las comprobaciones obligatorias. Un cambio no está terminado
  hasta que esta tarea pasa completa.
- Los tests de Robolectric se ejecutan en Android 8 (API 26) y en la versión objetivo.
- Los avisos del compilador de Kotlin y de Android Lint son errores. No se desactiva una regla para
  que pase un cambio: se corrige el código, o se justifica la excepción por escrito junto a la propia regla.

## Flujo de trabajo con Git y GitHub

- La rama `main` siempre compila y pasa los tests. Nunca se trabaja directamente sobre ella.
  Durante la fase de investigación, sin código, los commits de documentación fueron directamente a
  `main`. Esa excepción terminó con el esqueleto del proyecto (rama `feature/esqueleto-proyecto`).
- Cada cambio va en una rama propia (`feature/...`, `fix/...`, `docs/...`) y entra en `main` mediante pull request.
- Los commits siguen Conventional Commits en español: `feat: añadir mapa sin conexión`,
  `fix: ...`, `test: ...`, `docs: ...`, `refactor: ...`, `chore: ...`.
- Un commit hace una sola cosa. Mensajes en imperativo y sin emojis.
- La integración continua (GitHub Actions) compila, pasa el linter y ejecuta los tests en cada pull request.
- Las versiones se publican como dice la decisión 0028, con los pasos de `docs/publicar-una-version.md`. No se crea
  ninguna etiqueta `v*` ni se publica nada sin que el propietario lo pida.
