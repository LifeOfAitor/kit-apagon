# 0026. Consejos de batería sin fuente oficial

Fecha: 2026-12-09. Estado: Aceptada.

## Contexto

El propietario pidió una opción con consejos para que la batería del móvil dure más en un apagón: cosas de
sentido común que mucha gente no sabe. El principio 9 y la decisión 0019 piden una fuente oficial revisada para
cada línea de la guía. La investigación 16 mostró que ninguna fuente del Estado ni de la Unión Europea da estos
consejos concretos (bajar el brillo, el modo de ahorro, apagar el Wi-Fi o la ubicación): solo piden tener el móvil
cargado y una batería externa y usarlo con responsabilidad.

El 2026-12-09 el propietario decidió que, solo para este tema, no hace falta una fuente oficial: son consejos de
sentido común.

## Alternativas consideradas

1. **Solo lo oficial**, dentro de la guía. Cumple la decisión 0019, pero deja fuera casi todo lo que se pidió.
2. **Las guías de ayuda de Google y Apple como fuente**, solo para el funcionamiento del móvil. Cubre parte de los
   consejos, con más trabajo de revisión, y sigue dejando fuera otros, como cargar desde el coche.
3. **Consejos de sentido común sin fuente, en una pantalla propia y marcados como tales (elegida).**

## Decisión

1. **Pantalla propia, "Ahorrar batería", desde la portada.** No es un tema de la guía: la guía sigue cumpliendo
   que cada línea tiene una fuente oficial revisada (decisión 0019), igual que la Wikipedia va aparte (decisión
   0022).
2. **Un aviso visible**, en ámbar como el de la Wikipedia: son consejos de sentido común reunidos por Kit Apagón y
   no vienen de una fuente oficial.
3. **El texto está en `docs/consejos/bateria.md`**, con el formato de la guía pero sin fuentes, y la app muestra
   esa misma copia. Un test comprueba que se lee bien.
4. **Nada que deje sin avisos.** El modo avión y apagar el móvil no se recomiendan para ahorrar, porque así no
   llegan los avisos ES-Alert ni las llamadas. La pantalla lo explica, y también cuándo sí compensa el modo avión:
   sin nada de cobertura durante mucho rato.
5. **Cada consejo debe ser cierto en los móviles de hoy.** Lo que dependa del móvil se dice con prudencia ("suele")
   y lo que la app ha medido se dice como se midió: Mensajes cerca busca en ráfagas y gasta poco.
6. **Excepción solo para la batería.** Cualquier otro consejo de seguridad sigue necesitando su fuente oficial.

## Consecuencias

- La app tiene un tipo de texto sin fuente oficial además de la Wikipedia. Su aviso y su pantalla propia lo
  separan de la guía.
- Los consejos se revisan a mano, como el resto de textos: no hay una fuente con la que compararlos.
- La investigación 16 queda como registro de por qué no se usaron fuentes oficiales.
