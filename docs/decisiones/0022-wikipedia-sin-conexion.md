# 0022. Wikipedia sin conexión dentro de la app

Fecha: 2026-12-02. Estado: Propuesta.

## Contexto

La decisión 0005 dejó la Wikipedia para después de la guía propia. El 2026-11-30 el propietario pidió:

- que viva dentro de Kit Apagón, sin depender de la app de Kiwix ni de ninguna otra, aunque ocupe mucho;
- separada en temas que cada persona descarga, como los mapas;
- con la opción de descargarlo todo.

La investigación 15 revisó lo que publica Kiwix en español, cómo leer sus archivos ZIM y cuánto pesa cada forma
de hacerlo. Los datos que deciden:

- los temas van de 27 MB a 1,1 GB sin imágenes, y toda la Wikipedia en español ocupa 12 GB sin imágenes;
- la librería oficial de Kiwix añade unos 53 MB a la app instalada, que hoy ocupa 15,7 MB;
- un lector propio solo necesita un descompresor zstd de 0,5 MB, pero no permite buscar en el texto de los
  artículos, solo en los títulos.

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
3. **Qué se ofrece:**
   - todas las colecciones de la Wikipedia en español que publica Kiwix, con Medicina primero y después lo más
     consultado;
   - cada una sin imágenes (por defecto) o con imágenes;
   - "Toda la Wikipedia" como el archivo completo: sin imágenes (12 GB), con imágenes (34 GB) o solo las
     introducciones (3,8 GB);
   - antes de descargar se muestra el tamaño y el espacio libre, y no se empieza si no cabe.
4. **Lista firmada:** la publicación mensual añade al índice firmado las colecciones que ofrece la app, con su
   dirección en Kiwix, su tamaño, su fecha y su huella SHA-256. Los archivos se descargan de Kiwix y de sus
   réplicas, porque GitHub no admite archivos de más de 2 GB, y se comprueban con esa huella.
5. **Descarga** como los mapas (decisión 0017): WorkManager, en segundo plano, reanudable y cancelable. Se
   guardan en el almacenamiento propio de la app, también en la tarjeta SD si la hay, y se borran desde la app.
6. **Lectura** en un WebView sin acceso a la red, a los archivos del móvil ni a la app: solo recibe lo que la app
   le sirve desde el ZIM.
7. **Avisos y licencia:**
   - la pantalla de la Wikipedia y cada artículo dicen que no es una fuente oficial y que en una emergencia
     manda la guía y el 112 (principio 9);
   - cada artículo cita la Wikipedia, sus autores y la licencia CC BY-SA 4.0;
   - la Wikipedia queda separada de la guía, que sí tiene fuentes oficiales.
8. **Privacidad:** la política de privacidad dirá que, al descargar, Kiwix y sus réplicas ven la dirección IP
   del móvil y qué archivo se pide.
9. **Orden, cada paso en su propio PR:**
   1. el lector `core:zim` con sus tests;
   2. la lista en el índice firmado (repositorio de datos y app);
   3. elegir, descargar y borrar colecciones;
   4. la pantalla de lectura con la búsqueda y los avisos;
   5. medir en el A51 la memoria y la velocidad con Medicina y con toda la Wikipedia sin imágenes.

## Consecuencias

- Quien no use la Wikipedia no paga su peso: la app crece unos 0,5 MB.
- Se puede buscar un artículo por su título, pero no por palabras de su texto. Es la principal diferencia con la
  app de Kiwix, y se dirá en la pantalla.
- El proyecto mantiene su propio lector de ZIM y tiene que seguir los cambios del formato.
- Las descargas dependen de los servidores de Kiwix; la lista y su comprobación, del índice firmado de cada mes.
- Toda la Wikipedia en español no cabe en muchos móviles de gama baja: la app lo dice antes de empezar.
