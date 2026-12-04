# 0023. Solo la Wikipedia esencial: fuera los paquetes de Kiwix

Fecha: 2026-12-04. Estado: Aceptada.

## Contexto

La decisión 0022 puso la Wikipedia dentro de la app en dos partes: la Wikipedia esencial, que trae la app, y los
paquetes opcionales de Kiwix, que cada persona descarga (sus puntos 4, 5 y 6). Los paquetes llegaron a la app con
los PR #39, #40 y #41.

El 2026-12-04, mientras se medía en el A51 toda la Wikipedia en español sin imágenes (13,3 GB, unos 90 minutos de
descarga), el propietario decidió quedarse solo con la Wikipedia esencial: la guía y la esencial ya cubren lo que
hace falta en un apagón, y no cree que nadie vaya a esperar tanto a una descarga.

Además del tiempo de descarga, que solo es largo para los paquetes grandes (Medicina, de 171 MB, tarda uno o dos
minutos), pesan otros motivos:

- **Principio 9:** la esencial la elige y la revisa el proyecto; los paquetes de Kiwix son miles de artículos que
  nadie ha revisado, también en Medicina.
- **Principio 7:** el móvil de referencia suele tener 16 o 32 GB, y toda la Wikipedia no cabe en muchos.
- **Mantenimiento y fallos posibles:** el catálogo de Kiwix cada mes en el índice firmado, descargas de servidores
  y réplicas que el proyecto no controla, un servicio en primer plano que puede durar horas (Android 15 lo limita a
  seis horas al día), la tarjeta SD y su pantalla.
- **Una app más fácil de explicar:** guía oficial, Wikipedia esencial revisada, mapa y mensajes cerca.

## Alternativas consideradas

1. **Mantener los paquetes como están.** Ya funcionan y están probados, pero eso no justifica mantenerlos.
2. **Quedarse solo con los paquetes pequeños de temas, como Medicina.** Exige toda la maquinaria de Kiwix para
   pocos paquetes, y siguen sin revisar.
3. **Esconder la pantalla sin borrar el código.** Dejaría código muerto, que el proyecto no admite.
4. **Quitar los paquetes y, si hace falta más, ampliar la Wikipedia esencial (elegida).**

## Decisión

1. La app solo trae y lee la Wikipedia esencial. Quedan sin efecto los puntos 4 (paquetes opcionales), 5 (lista
   firmada de las colecciones) y 6 (descarga de paquetes) de la decisión 0022, y la parte del punto 9 sobre Kiwix.
2. Se mantiene el resto de la decisión 0022: el lector `core:zim`, la búsqueda por título, la esencial dentro del
   APK, su generación mensual y su actualización desde la pantalla "Actualizaciones".
3. Si se echa algo en falta, se amplía la lista de la Wikipedia esencial (`docs/wikipedia-esencial.md`), con el
   mismo criterio y la aprobación del propietario. Con unos 500 artículos rondaría los 10 MB; el límite de 20 MB
   del punto 3 de la decisión 0022 sigue en pie.
4. Se quita por partes, cada una con su PR:
   1. la app: la pantalla de paquetes, sus descargas y su almacenamiento, el selector "Leer otra Wikipedia", la
      documentación y la política de privacidad;
   2. el generador y la publicación mensual: dejan de poner las colecciones de Kiwix en el índice firmado. Hay que
      fijar el nuevo commit del generador en `kit-apagon-datos`.

## Consecuencias

- La app es más pequeña de mantener, no descarga nada de Kiwix y no depende de sus servidores.
- Quien quiera mucha más Wikipedia sin conexión tendrá que usar la app de Kiwix por su cuenta.
- Se pierde trabajo hecho y probado (PR #39 a #41); queda en el historial de Git por si un día se recupera.
- Se mantiene el lector de ZIM, que ya resuelve la parte difícil, por si la Wikipedia esencial crece.
- Dejan de tener sentido varias tareas pendientes: el índice de la A a la Z de los paquetes, el aviso de versiones
  nuevas de Kiwix y la medición de toda la Wikipedia en el A51. Las mediciones de la esencial y de Medicina quedan
  en `docs/mediciones.md`.
