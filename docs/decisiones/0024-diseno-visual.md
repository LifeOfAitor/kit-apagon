# 0024. Diseño visual: una herramienta sobria y legible

Fecha: 2026-12-04, ampliada con el icono de la app el 2026-12-05. Estado: Aceptada.

## Contexto

Hasta ahora la app usaba el aspecto por defecto de Material 3: su letra, sus colores (solo el azul principal y el
rojo de error estaban fijados) y botones en forma de pastilla para todo. Al repasarla en el A51 se vieron estos
problemas:

- no tenía aspecto propio: la portada era una columna de pastillas grises iguales, sin iconos;
- todo era una pastilla con el texto centrado (temas, filtros, enlaces y acciones), así que no se distinguía lo que
  lleva a otra pantalla de lo que hace algo;
- el aviso del 112 ocupaba un cuarto de pantalla en cada tema de la guía y en Mensajes cerca, y el aviso de "la
  Wikipedia no es oficial" usaba el mismo rojo: si todo es rojo, nada lo es;
- los títulos eran finos y el texto de la guía, un bloque de puntos sin ritmo.

El propietario lo dejó claro el 2026-12-04: la app es una herramienta y no tiene que seguir las modas; basta con
que sea clara. Aprobó un prototipo de la portada y de la guía, con un solo cambio: el bloque del 112 con su botón,
solo en la portada; en el resto, un rectángulo pequeño con el aviso, como el de la Wikipedia.

## Alternativas consideradas

1. **Dejar el aspecto por defecto de Material 3.** Sin trabajo, pero con los problemas de arriba.
2. **Un diseño propio llamativo**, con ilustraciones y animaciones. Más trabajo, más peso y animaciones que el
   principio 7 desaconseja.
3. **Un tema sobrio sobre Material 3, con pocas reglas y colores con significado (elegida).**

## Decisión

1. **Colores con significado**, iguales en todos los móviles (sin colores dinámicos):
   - rojo solo para el 112 y lo urgente;
   - ámbar para los demás avisos, como "la Wikipedia no es una fuente oficial" o "la red está bloqueada";
   - azul para moverse por la app;
   - fondo negro puro en modo oscuro, que apaga los píxeles de las pantallas OLED y ahorra batería.
2. **Letra Atkinson Hyperlegible**, del Braille Institute, diseñada para distinguir las letras que se confunden y
   leerse bien con poca vista. Van dentro de la app sus dos pesos, normal y negrita (110 KB, licencia OFL 1.1). Los
   tamaños son los de Material; los títulos van en negrita. Su cero lleva una barra, a propósito.
3. **Lo que lleva a otra pantalla es una fila; lo que hace algo, un botón.** La fila es un bloque rectangular con
   icono, título, una línea que dice qué hay y una flecha. Los botones redondos quedan para las acciones.
4. **Iconos de Material Symbols** (Google, Apache-2.0), copiados solo los que se usan, como vectores de Android.
5. **El aviso del 112:**
   - en la portada, completo, con el botón para llamar;
   - en el resto de pantallas, un rectángulo pequeño con el mismo texto y sin botón. La llamada está a un paso
     atrás, en la portada. Esto sustituye al punto 6 de la decisión 0019, que pedía el botón en cada pantalla de la
     guía;
   - el texto no cambia: "Esta app no sustituye al 112 ni a los avisos oficiales. Si tu vida o la de otra persona
     corre peligro, llama al 112".
6. **La guía:**
   - cada recomendación con una marca de color y aire alrededor;
   - las fuentes de cada tema, plegadas al final bajo un botón que dice cuántas son ("Ver las 3 fuentes de este
     tema"). Siguen a un toque, con su atribución completa; la decisión 0019 las mostraba siempre.
7. **Sin animaciones nuevas** (principio 7).
8. **El icono de la app es un faro**, la luz que guía cuando todo se apaga. Es un dibujo propio: el faro en blanco
   con franjas, la linterna en blanco cálido y dos haces ámbar sobre azul noche. El propietario lo eligió el
   2026-12-05 entre tres propuestas propias (también un bloque de pisos con una sola ventana encendida y una K
   cuyo brazo es un rayo); antes había descartado los símbolos de siempre (un rayo, un rayo tachado y una
   linterna) por sosos. También se descartó la vela: la guía advierte del riesgo de incendio.
   - Es un icono adaptativo de Android 8, en vectores: no hacen falta imágenes por densidad de pantalla.
   - El faro cabe en el círculo central de 66 dp que muestra cualquier lanzador, sea cual sea su forma; solo los
     haces llegan a los bordes. Un test lo comprueba.
   - Desde Android 13 tiene su capa monocroma, con los haces semitransparentes para que no se fundan con el faro.
   - Los haces son ámbar sólido: con transparencia, sobre el azul se veían grises.
   - El icono de 512 px de las tiendas se hará al publicar la app.
9. **Por partes:** primero el tema, la portada, la guía y los avisos; después, pantalla a pantalla, el mapa,
   "Mis municipios", "Actualizaciones", la Wikipedia, Mensajes cerca y "Acerca de"; al final, el icono.

## Consecuencias

- La app tiene un aspecto propio y coherente, y se distingue de un vistazo qué es aviso, qué es urgente y qué lleva a
  otra pantalla.
- El APK crece unos 110 KB por la letra y unos pocos KB por los iconos.
- Desde la guía y desde Mensajes cerca ya no se llama directamente al 112: hay que volver a la portada. El aviso
  sigue visible en todas las pantallas.
- Las fuentes de cada tema de la guía quedan a un toque en vez de a la vista.
- El modo claro usa los mismos significados de color; hay que revisarlo en el móvil en cada parte.
- La app tiene un icono propio que no se confunde con los de linterna ni con los de las compañías eléctricas, y
  sigue los colores de la app sin usar el rojo, que queda para el 112.
