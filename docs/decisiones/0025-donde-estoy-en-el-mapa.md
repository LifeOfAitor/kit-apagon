# 0025. Dónde estoy en el mapa

Fecha: 2026-12-09. Estado: Propuesta.

## Contexto

El 2026-12-08 el propietario pidió poder verse en el mapa con la ubicación activada. La decisión 0011 dejó "Dónde
estoy" y "el más cercano" para una decisión propia, y la 0010 quitó los permisos de ubicación hasta que una función
los usara. Hoy la app solo declara la ubicación exacta hasta Android 11, porque Android la exige para buscar por
Bluetooth (decisión 0020), y nunca la lee.

En un apagón la ubicación tiene límites:

- **El GPS funciona sin red**, porque solo escucha a los satélites. Lo que necesita red es la ayuda que acelera la
  primera posición: el móvil descarga cada pocos días datos de las órbitas de los satélites. Si los tiene, encuentra
  la posición en segundos; si han caducado, puede tardar minutos al aire libre, y bajo techo quizá no la encuentre.
- **La ubicación por red** (antenas y Wi-Fi) la calcula un servicio externo, en la mayoría de móviles el de Google.
  Sin internet suele no responder, y en móviles sin los servicios de Google puede no existir.
- **El GPS gasta batería** mientras está encendido, y más mientras busca satélites. El principio 7 pide justificar y
  medir ese consumo.
- **Android 12 deja conceder solo la ubicación aproximada**, con un error de unos kilómetros: no sirve para verse
  en el mapa de un municipio.

## Alternativas consideradas

1. **El componente de ubicación de MapLibre con su motor.** Dibuja el punto y lo mueve solo, con el
   `LocationManager` de Android y sin servicios de Google. Pero anima el punto continuamente, que el principio 7
   desaconseja, y decide por su cuenta cuándo encender la radio.
2. **Ubicación continua mientras la app está abierta.** Cómodo, pero gasta batería aunque nadie mire el mapa.
3. **La ubicación solo cuando se pide y solo con el mapa delante (elegida).** La lee la propia app con el
   `LocationManager` de Android y la dibuja con una capa propia, como los lugares.

## Decisión

1. **Un botón "Dónde estoy" en el mapa.** Al tocarlo, la app pide el permiso la primera vez, busca la posición y
   centra el mapa en ella. Si se mueve el mapa, otro toque vuelve a centrarlo. Un botón "Apagar" deja de buscarla.
2. **Solo con el mapa delante.** La radio se enciende cuando se pide y se apaga al salir del mapa, al cambiar a la
   lista, al bloquear el móvil o al pasar a otra app. Al volver al mapa sigue encendida si no se había apagado.
   Por eso, mientras busca la primera posición, la pantalla no se apaga sola, como mucho dos minutos: muchos móviles
   la apagan a los 30 segundos, antes de que el GPS encuentre la posición, y la búsqueda se cortaría.
3. **GPS, y la red si existe.** La app pide posiciones al GPS y, si el móvil la tiene activada, a la ubicación por
   red, que puede dar una primera posición aproximada mientras el GPS busca. Se muestra siempre la más precisa de
   las recientes. Nada depende de los servicios de Google Play.
4. **Lo que dice la pantalla:**
   - mientras busca, cuántos satélites detecta el GPS y que al aire libre se encuentra antes;
   - si a los dos minutos no detecta ninguno, que bajo techo es normal y que, si al aire libre tampoco, puede que el
     GPS del móvil no funcione;
   - con la posición, su margen de error en metros, dibujado también como un círculo alrededor del punto;
   - si la posición queda fuera del mapa del municipio, que estás fuera de ese mapa;
   - si la ubicación del móvil está apagada, que hay que encenderla, con un botón a sus ajustes: la app no puede
     encenderla sola;
   - si se deniega el permiso o solo se concede la aproximada, por qué hace falta la exacta, con un botón a los
     ajustes de la app.
5. **Permisos:** la ubicación exacta y la aproximada en todas las versiones, porque Android 12 obliga a pedirlas
   juntas. Solo "mientras se usa la app": nunca en segundo plano.
6. **Privacidad:** la posición vive solo en memoria mientras el mapa la muestra. No se guarda en el móvil, no sale
   de él y no se recuerda al girarlo ni al cerrarse la app; solo se recuerda si "Dónde estoy" estaba encendido.
7. **Sin animaciones:** el punto salta a cada posición nueva.
8. **Medición antes de integrar:** el tiempo hasta la primera posición con y sin red, y la batería que gasta en una
   hora con el mapa abierto y "Dónde estoy" encendido frente a apagado. Se anota en `docs/mediciones.md`. En el A51
   no se puede: su GPS no funciona con crDroid y no tiene ubicación por red (medición del 2026-12-10). Hace falta
   otro móvil.
9. **"El más cercano"**, en un paso propio después de este: con la posición conocida, la lista de lugares se ordena
   por distancia.

## Consecuencias

- La app vuelve a declarar la ubicación aproximada y declara la exacta en todas las versiones. La política de
  privacidad explica para qué.
- Los móviles de Android 8 a 11 que ya dieron la ubicación para Mensajes cerca no tienen que volver a darla.
- Bajo techo y sin red el GPS puede no encontrar la posición: la pantalla dice cuántos satélites detecta en vez de
  esperar en silencio, y distingue una búsqueda lenta de un GPS que no detecta nada.
- Mientras busca, la pantalla gasta batería hasta dos minutos más de lo normal.
- Queda pendiente la medición del punto 8 en un móvil con GPS que funcione.
