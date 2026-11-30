# 0009. Pruebas con móviles reales

Fecha: 2026-11-29. Estado: Aceptada.

## Contexto

Solo hay un móvil disponible: un Samsung Galaxy A51 con crDroid (Android 16, 4 GB de RAM). No es de gama
baja, no cubre Android 8 a 11 y no basta para la malla Bluetooth: un móvil no se conecta consigo mismo, el
emulador no tiene Bluetooth y el reenvío necesita al menos tres móviles. Ver
`docs/investigacion/14-malla-bluetooth.md`, apartado 6.

El propietario aprobó esta decisión el 2026-11-30. La compra de un móvil de segunda mano queda para que la
decida más adelante.

## Alternativas consideradas

1. **Solo el emulador y el A51.** Gratis, pero la malla nunca se probaría por radio.
2. **Móviles prestados con BitChat instalado.** Gratis. Prueban a la vez la radio y la compatibilidad con
   BitChat, en marcas distintas. No cubren necesariamente Android 8 a 11 ni la gama baja.
3. **Un Android de gama baja de segunda mano con Android 8 a 11.** Cubre los permisos de esas versiones, el
   móvil de referencia del principio 7 y las mediciones de batería realistas. Cuesta dinero.
4. **Móviles del ayuntamiento para la demostración.** Útiles justo cuando hacen falta varios, pero no antes.

## Decisión

1. **La lógica se prueba sin radio.** El formato de los paquetes, las firmas, los fragmentos, el reenvío y
   los duplicados van en Kotlin puro, con tests que simulan varios móviles conectados en memoria. Entran en
   `verifyAll`.
2. **El emulador**, con Android 8 y con la versión objetivo, sirve para las pantallas y para la petición de
   permisos. La radio no se prueba en él.
3. **La radio y la compatibilidad se prueban en el A51 contra móviles prestados con BitChat**, instalado
   desde Google Play, GitHub o la App Store. De cada prueba se anotan en `docs/mediciones.md`:
   - el modelo y la versión de Android de cada móvil;
   - qué se probó y qué pasó.

   No se anota ningún dato personal: ni nombres, ni apodos, ni direcciones Bluetooth, ni el texto de los
   mensajes.
4. **Se propone al propietario comprar un Android de gama baja de segunda mano con Android 8 a 11**, porque
   cubre tres huecos a la vez. El gasto lo decide él (principio 3). Si no se compra, esos huecos siguen
   anotados y no se dan por probados.
5. **Para la demostración se pedirán móviles al ayuntamiento.**
6. **La malla no se enseña en la demostración si no ha funcionado antes por radio entre al menos dos móviles
   reales.**

## Consecuencias

- La mayor parte del código de la malla se prueba en cada compilación, sin esperar a tener móviles.
- La compatibilidad con BitChat se puede probar sin gastar nada, con la ayuda de alguien cercano.
- Mientras no haya un móvil con Android 8 a 11, los permisos de esas versiones solo se prueban en el
  emulador, sin radio.
