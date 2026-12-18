# 0020. Primera versión de la malla Bluetooth: chat público compatible con BitChat

Fecha: 2026-11-29. Estado: Aceptada.

## Contexto

La decisión 0003 eligió implementar la malla Bluetooth de BitChat. La investigación 14 revisó la versión 2.0
de su especificación y su código Android y encontró:

- un protocolo mucho más grande que en la investigación 01;
- permisos de ubicación en Android 8 a 11;
- metadatos visibles para cualquiera que esté cerca;
- fallos de seguridad que el propio BitChat tuvo.

La demostración es a finales de diciembre de 2026 y solo hay un móvil (decisión 0009).

El propietario aprobó esta decisión el 2026-11-30: el chat público sirve para empezar, y los chats
privados son una mejora para el futuro.

## Alternativas consideradas

1. **Todo el protocolo de BitChat.** Imposible con la calidad exigida antes de la demostración.
2. **Chat público y mensajes privados cifrados (Noise).** Los mensajes privados son la parte más delicada y
   la que más fallos tuvo en BitChat. No caben en cuatro semanas con tests y revisión.
3. **Solo el chat público, compatible con BitChat, y que reenvía los paquetes de los demás.** Lo mínimo útil
   en un apagón: avisos entre vecinos que cualquiera con BitChat también lee.

## Decisión

1. **Alcance de la primera versión:**
   - anunciarse y descubrir vecinos;
   - leer y enviar mensajes públicos;
   - reenviar los paquetes válidos de los demás con las reglas de BitChat (saltos, duplicados, espera al
     azar);
   - reunir fragmentos y descomprimir, con límites.

   Quedan para después los mensajes privados, los mensajeros, la bandeja de salida, la sincronización del
   historial, los archivos, la voz, las rutas elegidas por el emisor y Wi-Fi Aware. Nostr, Tor y los canales
   geográficos quedan fuera (decisión 0003).
2. **Código propio**, escrito con las normas del proyecto a partir de la especificación y del código de iOS,
   que es de dominio público. El código Android de BitChat (GPL-3.0) se usa solo para consultar; si se
   reutiliza algún trozo, se cita su origen y se anota en `docs/licencias-de-terceros.md`.
3. **Criptografía:** Ed25519 para firmar y X25519 para la identidad, con una librería elegida según la
   decisión 0010, porque Android 8 no las trae de serie. BitChat usa Bouncy Castle; su licencia se comprueba
   antes de añadirla.
4. **Privacidad (principio 8):**
   - la malla está apagada por defecto y solo se enciende cuando la persona lo pide;
   - antes de activarla, la app explica que los mensajes son públicos, que cualquiera cerca puede leerlos y
     ver el apodo, y que gasta batería;
   - cada vez que se enciende se crea una identidad nueva que no se guarda en el móvil, para que no se pueda
     seguir a nadie de un día para otro;
   - los mensajes viven solo en memoria;
   - el apodo lo elige la persona, con uno al azar por defecto;
   - la app no usa la ubicación;
   - la política de privacidad se actualiza antes de publicar la malla.
5. **Permisos:**
   - en Android 12 y posteriores, "Dispositivos cercanos", declarando que no se usa para la ubicación;
   - en Android 8 a 11, la ubicación, porque Android la exige para buscar por Bluetooth, explicándolo;
   - en Android 10 y 11 no se pide la ubicación "todo el tiempo": la malla solo busca vecinos con la app
     abierta, hasta comprobar en un móvil real si hay otra forma (decisión 0009).
   - en Android 8 a 11 la búsqueda también necesita la ubicación del móvil activada: si está desactivada, no
     encuentra a nadie y Android no avisa. La pantalla lo dice, con un botón a los ajustes de ubicación (la app no
     puede activarla sin los servicios de Google Play), y la búsqueda vuelve a empezar cuando se activa, porque
     algunas versiones no entregan resultados a una búsqueda empezada sin ella (añadido el 2026-12-07). Mientras
     está desactivada, el móvil no busca y sigue anunciándose: Android mantiene en marcha una búsqueda con filtro,
     como la de la malla, pero tira todo lo que encuentra, así que solo gastaría batería. Comprobado en el código de
     Android 8, 10 y 11 (`GattService.hasScanResultPermission` y `ScanManager`), que solo detiene las búsquedas sin
     filtro (añadido el 2026-12-11).
6. **Segundo plano:**
   - un servicio en primer plano de tipo "dispositivo conectado", solo mientras la malla está encendida,
     con una notificación que permite apagarla;
   - el servicio no vuelve a arrancar solo: si la app se cierra con la malla encendida, la malla queda apagada.
     Para que al volver la pantalla diga por qué está apagada y que los mensajes se han perdido, la app guarda en
     el móvil si la malla está encendida, y nada más de ella: ni el apodo, ni la identidad, ni los mensajes
     (añadido el 2026-12-11);
   - la búsqueda filtra por el servicio de BitChat, porque Android detiene las búsquedas sin filtro con la
     pantalla apagada.
7. **Batería (principio 7):**
   - se empieza con los ritmos de búsqueda y anuncio de BitChat para Android;
   - la excepción es el segundo plano sin vecinos (añadido el 2026-12-17): la búsqueda no se interrumpe, en el modo de
     bajo consumo de Android. BitChat busca 1 s de cada 60 con un temporizador que se para cuando el móvil duerme, y
     la búsqueda se paraba con él. Una búsqueda sin pausas la mantiene el chip Bluetooth con el procesador dormido. Se
     renueva cada 5 minutos, porque Android frena las más largas: a los 30 minutos en las versiones antiguas y a los
     10 en Android 16 (`ScanManager` de Android 8, 10, 12 y 16). Se descartó despertar el móvil con alarmas o
     impedir que duerma, porque gastan más;
   - con vecinos enlazados se mantiene el ritmo de BitChat, así que con el móvil dormido no busca a otros: un mensaje
     de un vecino sí lo despierta, pero una búsqueda sin pausas también lo haría con cada anuncio de los ya enlazados;
   - el consumo se mide antes de la demostración (investigación 14, apartado 5);
   - si la malla está encendida y la batería baja al 15 % sin cargador, se apaga sola una vez, para guardar lo que
     queda para llamar al 112, y la pantalla de Mensajes cerca dice por qué (fijado el 2026-12-18 por el propietario,
     tras las medidas de `docs/mediciones.md` del 16 al 18 de diciembre). No vuelve a encenderse sola. Quien la
     enciende con poca batería, antes o después, ha decidido usarla: entonces no se apaga, hasta que el móvil cargue
     por encima del 15 % y vuelva a bajar.
8. **Seguridad:**
   - se comprueban las firmas de anuncios y mensajes, y se descarta lo que no la pasa;
   - hay límites de tamaño y de proporción al descomprimir, y de memoria para los fragmentos y los
     duplicados;
   - nunca se escriben en el registro del sistema claves ni textos de mensajes;
   - los fallos que tuvo BitChat (investigación 14, apartado 4) se convierten en tests.
9. **Módulos:**
   - `core:mesh`, en Kotlin puro: protocolo, firmas, fragmentos y reenvío;
   - `feature:mesh`, de Android: Bluetooth, servicio y pantallas.
10. **Orden, cada paso en su propio PR:**
    1. el módulo del protocolo con sus tests;
    2. el transporte Bluetooth y la primera prueba contra BitChat en un móvil prestado;
    3. las pantallas;
    4. la medición de batería.

## Consecuencias

- Quien use Kit Apagón podrá leer y escribir en el chat público de cualquiera que tenga BitChat cerca, y al
  revés.
- No habrá mensajes privados en la demostración. La app no se presentará como un canal seguro para
  información sensible (decisión 0003).
- La app pedirá permisos nuevos (Dispositivos cercanos, o la ubicación en Android 8 a 11) y una notificación
  fija mientras la malla esté encendida. La política de privacidad y la lista de permisos comprobada por los
  tests cambiarán con ella.
- Sin un segundo móvil (decisión 0009) la malla no se puede dar por terminada.
- Si BitChat cambia su protocolo, habrá que seguir esos cambios (decisión 0003).
