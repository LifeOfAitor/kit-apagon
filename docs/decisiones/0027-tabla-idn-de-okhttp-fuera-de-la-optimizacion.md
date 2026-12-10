# 0027. La tabla IDN de OkHttp, fuera de la optimización de R8

Fecha: 2026-12-10. Estado: Propuesta.

## Contexto

El 2026-12-10 se instaló en el Galaxy A51 la versión de publicación de `main` (R8 activado) en limpio. Al
elegir un municipio después de haber usado la Wikipedia, la app se cerraba siempre: un fallo nativo (SIGSEGV,
dirección 0x8) en un hilo de las corrutinas, justo cuando descargaba los detalles de la provincia. No había
excepción de Java ni informe del sistema: crDroid no llega a guardar el informe de los fallos nativos, porque
SELinux corta el programa que lo escribe.

Sin ese informe, la causa se acotó repitiendo el mismo recorrido con distintas compilaciones (abrir la app desde
cero, buscar en la Wikipedia, volver, abrir el mapa y elegir el municipio):

| Compilación | Cierres |
|---|---|
| Publicación de `main`, pasando antes por la Wikipedia (con o sin abrir un artículo) | 9 de 9 |
| Publicación de `main`, sin pasar por la Wikipedia | 0 de 3 |
| Depuración (sin R8) | 0 de 3 |
| Publicación sin R8 | 0 de 3 |
| R8 sin optimizar (`-dontoptimize`) | 0 de 3 |
| R8 optimizando, pero con todas las clases mantenidas | 0 de 3 |
| R8 optimizando solo OkHttp y Okio | 3 de 3 |
| R8 optimizando solo Okio | 0 de 3 |
| Publicación de `main` con la regla de esta decisión | 0 de 10 |

El mismo APK no falla en el emulador de Android 16 de Google.

R8 9.5 mete la tabla IDN de OkHttp (la que traduce los nombres de dominio con letras de otros alfabetos) dentro
del método que normaliza los nombres de servidor, `toCanonicalHost`. Ese método pasa de 679 a 1.837 unidades de
código, y el compilador JIT de Android lo compila mal en algunos móviles. Otros proyectos han visto lo mismo en
muchos móviles arm64 con Android 13 a 16, con Android de fábrica, y lo han evitado con la misma regla. Ninguno ha
encontrado el defecto exacto de Android:

- [opencode-android, pull request 262](https://github.com/anomalyco/opencode-android/pull/262)
- [OkHttp with enabled R8 optimization](https://oandras.hu/en/okhttp-with-enabled-r8-optimization/)

No se sabe por qué hace falta pasar antes por la Wikipedia. Lo más probable es que cambie el momento en que
Android compila ese método. Lo que importa es que el fallo no es del A51: le puede pasar a cualquiera que use la
app un rato antes de elegir su municipio, o al buscar actualizaciones.

## Alternativas consideradas

1. **No hacer nada**, por ser una ROM modificada. Descartada: otros lo han visto en móviles de fábrica, y la app
   no puede fallar.
2. **Quitar las optimizaciones de R8 en toda la app (`-dontoptimize`).** Evita el fallo, pero pierde tamaño y
   velocidad en toda la app, también en los móviles modestos que más los necesitan.
3. **Mantener sin optimizar todo OkHttp.** Más amplio de lo necesario.
4. **Cambiar OkHttp por `HttpURLConnection`.** Un cambio grande en un código de descarga ya probado (rangos,
   réplicas, reanudación), para evitar un fallo que una regla evita.
5. **Una regla que solo mantiene la tabla IDN en sus propios métodos, y una comprobación que avisa si deja de
   funcionar (elegida).**

## Decisión

1. **`app/proguard-rules.pro`** mantiene las clases de `okhttp3.internal.idn` con sus métodos y campos, aunque
   con nombres cortos. Así R8 no las mete dentro del código de los nombres de servidor.
2. **La tarea `checkOkHttpHostnameInlining`**, dentro de `verifyAll`, lee el archivo de mapeo que R8 escribe en
   la versión de publicación. Falla si algo de `okhttp3.internal.idn` aparece metido en
   `okhttp3.internal._HostnamesCommonKt`, o si esa clase deja de aparecer. Así, una actualización de OkHttp o de
   R8 no puede deshacer la regla sin que nadie se entere.
3. **Si la comprobación falla tras una actualización**, se vuelve a ver qué ha cambiado en OkHttp antes de
   ajustar la regla, y se repite la prueba en un móvil real.

## Consecuencias

- El código de la app crece unos 2 KB; el APK, nada que se note (18,8 MB).
- La regla evita el caso que se ha visto, no el defecto de Android. Otro método grande podría encontrarse con algo
  parecido. Si vuelve a aparecer un fallo nativo sin informe, el método de la tabla de arriba sirve para acotarlo:
  repetir el recorrido con compilaciones que mantienen sin optimizar partes del código.
- En el A51 con crDroid, los fallos nativos no dejan informe: solo la línea `Fatal signal` en el registro.
