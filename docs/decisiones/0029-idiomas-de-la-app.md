# 0029. Idiomas de la app: castellano y euskera

Fecha: 2026-12-18. Estado: Aceptada.

## Contexto

La app solo está en castellano. El propietario pidió el 2026-12-18 que esté al menos en castellano y en euskera,
siguiendo la guía oficial de Android para varios idiomas
(https://developer.android.com/training/basics/supporting-devices/languages).

Al revisarla se vio que:

- los 211 textos de la interfaz ya estaban en `strings.xml`, el archivo de textos traducibles de Android;
- dependían del castellano, en el código, los horarios de los lugares, las fechas y los tamaños;
- la guía, los consejos de batería y la política de privacidad son archivos de `docs/`, que Android no traduce solo;
- la Wikipedia esencial es una selección de artículos de la Wikipedia en español;
- los mapas publicados no traen nombres en euskera: las teselas de Protomaps tienen `name` y 42 traducciones, y
  `name:eu` no es una de ellas (comprobado en el paquete de Gipuzkoa).

## Alternativas consideradas

1. **Un selector de idioma propio dentro de la app.** Funciona en todas las versiones de Android, pero antes de
   Android 13 exige AppCompat, una dependencia nueva, o cambiar a mano la configuración de cada pantalla y cada
   notificación, que es frágil.
2. **Los idiomas de Android (elegida).** La app sigue el idioma del móvil y, desde Android 13, se puede elegir uno solo
   para ella en los ajustes del sistema. Sin dependencias y sin código propio que pueda fallar.
3. **Traducir en el momento con un servicio.** Necesita red y envía textos fuera del móvil: lo prohíben los
   principios 6 y 8.

## Decisión

1. **El castellano es el idioma de reserva** (`res/values`): lo ve quien tenga el móvil en cualquier idioma que la app
   no tenga. **El euskera va en `res/values-eu`.**
2. **La app declara sus dos idiomas** en `locales_config.xml`, para que Android 13 y posteriores ofrezcan el cambio en
   los ajustes de la app. Los textos que traen las librerías se limitan a esos dos idiomas: si no, con el móvil en
   francés y euskera, Android elegía el francés de una librería y la app salía en castellano. El visor de artículos de
   la Wikipedia (WebView, una pieza de Android) vuelve a añadir los suyos mientras la app está abierta; por eso la
   pantalla principal y las notificaciones fijan el primer idioma del móvil que la app tiene.
3. **Un solo sitio decide el idioma:** un recurso de texto con la etiqueta del idioma, `es` o `eu`. De él salen las
   fechas, los horarios y los documentos, así que nunca se mezclan con una interfaz en otro idioma.
4. **Fechas, horarios y tamaños, en un módulo de Kotlin puro** (`core:language`), con los nombres de los días y de los
   meses escritos en la app. No dependen de la versión de Android ni de sus datos de idioma, y los sufijos del
   euskera (2025eko, 2026ko) se prueban con tests.
5. **Los documentos en euskera van junto a los originales:** `docs/guia/eu/`, `docs/consejos/eu/` y
   `docs/privacidad.eu.md`. Un test falla si la guía en euskera no tiene los mismos temas, apartados, líneas, fuentes
   y cifras que la guía en castellano.
6. **La guía en euskera es una traducción propia de la guía en castellano**, que es la que se compara con las fuentes
   (decisión 0019). La pantalla lo dice. Como es información de seguridad, no se integra hasta que la revise una
   persona que domine el euskera.
7. **Un test falla si falta un texto** en uno de los dos idiomas, si sobra o si cambian sus huecos (`%1$s`).
8. **Se quedan en castellano, dicho en la pantalla:** los artículos y los temas de la Wikipedia esencial. Los títulos y
   los avisos de atribución de las fuentes de la guía, y las licencias, siguen en su idioma original.
9. **El mapa no cambia.** Enseña primero el nombre oficial de cada lugar (decisión 0010), que en el País Vasco y
   Navarra suele estar en euskera o en los dos idiomas. Mostrar `name:eu` exigiría generar teselas propias.

## Consecuencias

- Añadir otro idioma es añadir sus textos, sus documentos y sus reglas de fechas y horarios; los tests dicen qué falta.
- Cada cambio de texto hay que hacerlo en los dos idiomas: si no, la compilación falla.
- Antes de Android 13 no se puede tener la app en un idioma distinto del que tiene el móvil.
- Una persona con la app en euskera encuentra la Wikipedia en castellano. Una Wikipedia esencial en euskera sería otra
  decisión: hay que elegir los artículos y sumar su tamaño al APK.
