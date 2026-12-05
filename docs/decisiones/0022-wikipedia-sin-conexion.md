# 0022. Wikipedia sin conexión dentro de la app

Fecha: 2026-12-02. Estado: Aceptada. Los paquetes opcionales de Kiwix (puntos 4, 5 y 6, y la parte del punto 9
sobre Kiwix) quedaron sin efecto el 2026-12-04 por la decisión 0023: la app solo trae la Wikipedia esencial.

## Contexto

La decisión 0005 dejó la Wikipedia para después de la guía propia. El 2026-11-30 el propietario pidió:

- que viva dentro de Kit Apagón, sin depender de la app de Kiwix ni de ninguna otra, aunque ocupe mucho;
- separada en temas que cada persona descarga, como los mapas;
- con la opción de descargarlo todo.

El 2026-12-02 añadió que todo el mundo tenga sí o sí un mínimo de la Wikipedia, y que el resto sean paquetes
opcionales.

El propietario aprobó esta decisión el 2026-12-02, también el uso del correo del proyecto como contacto ante la
Wikipedia. Ese mismo día, después de medir la Wikipedia esencial (4,3 MB, investigación 15), decidió que venga
dentro de la app en vez de descargarse con el municipio (punto 3). El 2026-12-03 aprobó guardar cada esencial
en una publicación permanente (punto 3), porque las versiones mensuales se borran a los dos meses.

La investigación 15 revisó lo que publica Kiwix en español, cómo leer sus archivos ZIM y cuánto pesa cada forma
de hacerlo. Los datos que deciden:

- los temas van de 27 MB a 1,1 GB sin imágenes, y toda la Wikipedia en español ocupa 12 GB sin imágenes;
- la librería oficial de Kiwix añade unos 53 MB a la app instalada, que hoy ocupa 15,7 MB;
- un lector propio solo necesita un descompresor zstd de 0,5 MB, pero no permite buscar en el texto de los
  artículos, solo en los títulos;
- el paquete más pequeño de Kiwix útil en una emergencia, Medicina sin imágenes, ocupa 163 MB: demasiado para
  dárselo a todos, y mucho más para meterlo en la app;
- la herramienta de Kiwix, mwoffliner, genera un archivo con una lista de artículos elegidos; unos cientos
  ocuparían, según la estimación de la investigación 15, entre 4 y 8 MB.

## Alternativas consideradas

1. **La librería oficial de Kiwix (`org.kiwix:libkiwix` 2.7.0).**
   - A favor: lectura, sugerencias y búsqueda de texto completo, ya probadas por la app de Kiwix.
   - En contra: la app pasaría de 15,7 MB a unos 69 MB instalada, y lo pagaría todo el que la instala, use la
     Wikipedia o no; es código nativo que no se prueba con los tests de Kotlin y, si falla, cierra la app entera.
2. **Un lector de ZIM propio en Kotlin puro con zstd-jni.**
   - A favor: la app crece unos 0,5 MB; el lector se prueba en el ordenador como el resto del núcleo y tiene los
     límites de memoria que decidamos.
   - En contra: solo busca por título; hay que mantener el formato si Kiwix lo cambia.
3. **Abrir la Wikipedia en la app de Kiwix.** Descartada por el propietario.
4. **Generar paquetes propios desde los volcados de la Wikipedia.** Repetiría el trabajo de Kiwix con varios GB
   al mes.

Para el mínimo que tiene todo el mundo:

- **meterlo en la app:** la app pasaría de 16 a unos 180 MB y solo se actualizaría con cada versión;
- **Medicina sin imágenes para todos:** 163 MB por móvil, sobre todo de artículos que en un apagón no hacen falta;
- **una "Wikipedia esencial" propia:** unos cientos de artículos elegidos, generada cada mes con mwoffliner; pide
  elegir y revisar los artículos y un paso más en la publicación.

Para saber qué ofrecer y comprobar las descargas:

- **consultar el catálogo de Kiwix desde la app**, que depende del formato de ese catálogo y de su huella;
- **o incluir la lista en el índice firmado de cada mes**, con la huella SHA-256 que publica Kiwix, y comprobar
  cada descarga con la firma de siempre.

## Decisión

1. **Lector propio** (alternativa 2), en un módulo de Kotlin puro, `core:zim`.
   - Lee el formato ZIM 6 que publica Kiwix: cabecera, entradas, redirecciones, bloques normales y extendidos,
     y la lista de títulos ordenados.
   - Descomprime con `zstd-jni` (BSD-2-Clause), en la última versión estable con dos semanas publicada
     (decisión 0010), registrada en `docs/licencias-de-terceros.md`.
   - Rechaza con un aviso claro, sin cerrarse, los archivos que no entiende o que superan los límites de memoria.
   - Se prueba con archivos generados por la herramienta oficial de escritura (python-libzim), con el script que
     los genera en el repositorio, y con un archivo real de Kiwix en el móvil.
2. **Búsqueda por título**, sin búsqueda de texto completo. Si con el uso hace falta, se valorará aparte.
3. **Wikipedia esencial para todos:**
   - unos cientos de artículos útiles en un apagón o una emergencia, sin imágenes;
   - la lista vive en el repositorio con su criterio escrito (`docs/wikipedia-esencial.md`); la propone el
     proyecto, la aprueba el propietario y se revisa como los textos de la guía;
   - la genera cada mes la publicación (decisión 0014) con el contenedor oficial de mwoffliner, fijado por su
     huella, con el correo del proyecto, kitapagon.app@gmail.com, como contacto que pide la Wikipedia;
   - **viene dentro de la app:** al compilar una versión se descarga la esencial publicada, se comprueba con la
     huella SHA-256 fijada en el repositorio y se incluye en el APK; el archivo no se guarda en Git. Así funciona
     desde que se instala la app, también si se pasa de un móvil a otro sin internet;
   - cada esencial nueva se guarda además en una publicación permanente del repositorio de datos,
     `wikipedia-esencial-AAAA-MM-DD`, marcada como preliminar para que la app nunca la tome por la versión
     vigente. La app fija la dirección de una de ellas: las publicaciones mensuales se borran a los dos meses
     (decisión 0014), y sin esta copia una versión de la app ya no se podría volver a compilar. Ocupa unos 4 MB
     al mes;
   - la publicación mensual genera una nueva y la pone en el índice firmado. La app propone actualizarla junto
     con el municipio y nunca se actualiza sola (decisión 0017); usa siempre la más reciente que tenga, la
     descargada o la que trae dentro. Cómo lo hace (2026-12-04):
     - al pulsar "Buscar actualizaciones" en la pantalla "Actualizaciones" (decisión 0017), compara la fecha de la
       esencial del índice con la que dice el archivo que lee el móvil (el dato `Date` del ZIM); si la del índice
       es posterior, la ofrece con su fecha y su tamaño, y si no, dice que está al día;
     - se descarga como la actualización de un mapa: WorkManager, con cualquier conexión y reanudable, de las
       direcciones de los detalles del índice, comprobada con su huella SHA-256;
     - se guarda en el almacenamiento propio de la app, una sola a la vez; la que trae la app no se puede borrar;
     - si después una versión nueva de la app trae una esencial igual o más reciente, la descargada se borra;
   - si un mes no se puede generar, se mantiene la anterior y los mapas se publican igual;
   - con la lista aprobada ocupa 4,3 MB (prueba del 2026-12-02); si pasa de 20 MB, se revisa la lista.
4. **Paquetes opcionales:**
   - todas las colecciones de la Wikipedia en español que publica Kiwix, con Medicina primero y después lo más
     consultado;
   - cada una sin imágenes (por defecto) o con imágenes;
   - "Toda la Wikipedia" como el archivo completo: sin imágenes (12 GB), con imágenes (34 GB) o solo las
     introducciones (3,8 GB);
   - antes de descargar se muestra el tamaño y el espacio libre, y no se empieza si no cabe.
5. **Lista firmada:** la publicación mensual añade al índice firmado las colecciones que ofrece la app, con su
   dirección en Kiwix, su tamaño, su fecha y su huella SHA-256. Los archivos se descargan de Kiwix y de sus
   réplicas, porque GitHub no admite archivos de más de 2 GB, y se comprueban con esa huella.
6. **Descarga** como los mapas (decisión 0017): WorkManager, en segundo plano, reanudable y cancelable. Se
   guardan en el almacenamiento propio de la app, también en la tarjeta SD si la hay, y se borran desde la app.
   El 2026-12-03 el propietario decidió:
   - se descargan solo con Wi-Fi, salvo que se marque "Usar también datos móviles" antes de empezar;
   - si hay tarjeta SD, se elige al descargar entre la memoria del móvil y la tarjeta, con el espacio libre de
     cada una, y por defecto la que tenga más;
   - la descarga no empieza si, al terminar, no quedarían 200 MB libres para que el móvil siga funcionando.
7. **Lectura** en un WebView sin acceso a la red, a los archivos del móvil ni a la app: solo recibe lo que la app
   le sirve desde el ZIM.
8. **Avisos y licencia:**
   - la pantalla de la Wikipedia y cada artículo dicen que no es una fuente oficial y que en una emergencia
     manda la guía y el 112 (principio 9);
   - cada artículo cita la Wikipedia, sus autores y la licencia CC BY-SA 4.0 (los archivos de mwoffliner ya traen
     ese pie en español);
   - la Wikipedia queda separada de la guía, que sí tiene fuentes oficiales.
9. **Privacidad:** la política de privacidad dirá que, al descargar un paquete opcional, Kiwix y sus réplicas ven
   la dirección IP del móvil y qué archivo se pide. Las actualizaciones de la Wikipedia esencial se descargan de
   GitHub, como los mapas.
10. **Orden, cada paso en su propio PR:**
    1. el lector `core:zim` con sus tests;
    2. la lista de la Wikipedia esencial, para aprobarla;
    3. generarla en la publicación mensual y añadirla, con los paquetes opcionales, al índice firmado;
    4. incluirla en la app al compilar, proponer sus actualizaciones con las del municipio, y elegir, descargar y
       borrar los paquetes opcionales;
    5. la pantalla de lectura con la búsqueda y los avisos;
    6. medir en el A51 la memoria y la velocidad con la esencial, con Medicina y con toda la Wikipedia sin
       imágenes.

## Consecuencias

- Todo el mundo tiene la Wikipedia esencial desde que instala la app, también quien la recibe de otro móvil sin
  internet. La app crece unos 4,3 MB por ella y unos 0,5 MB por el lector; el resto solo lo paga quien lo
  descarga.
- Compilar una versión de la app necesita descargar la esencial publicada; la huella fijada en el repositorio
  dice qué versión lleva cada APK.
- El proyecto elige qué artículos son esenciales: es trabajo editorial que hay que revisar, y aun así la
  Wikipedia no es una fuente oficial.
- La publicación mensual depende también de mwoffliner y de la Wikipedia, aunque un fallo suyo no para los
  mapas.
- Se puede buscar un artículo por su título, pero no por palabras de su texto. Es la principal diferencia con la
  app de Kiwix, y se dirá en la pantalla.
- El proyecto mantiene su propio lector de ZIM y tiene que seguir los cambios del formato.
- Las descargas dependen de los servidores de Kiwix; la lista y su comprobación, del índice firmado de cada mes.
- Toda la Wikipedia en español no cabe en muchos móviles de gama baja: la app lo dice antes de empezar.
