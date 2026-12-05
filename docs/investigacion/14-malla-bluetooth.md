# Investigación: la malla Bluetooth compatible con BitChat

Fecha: 2026-11-29. Estado: primera revisión.

## Pregunta

La decisión 0003 eligió implementar solo la parte de malla Bluetooth del protocolo de BitChat y pidió
leer antes su especificación completa y su código de malla. Esta investigación responde:

- qué ha cambiado en BitChat desde la investigación 01;
- qué es lo mínimo que hay que implementar para hablar con BitChat;
- qué permisos, límites de segundo plano y consumo de batería impone Android 8 a 16;
- qué riesgos de seguridad y privacidad hay que evitar;
- cómo se prueba con un solo móvil disponible (decisión pendiente 0009);
- qué cabe antes de la demostración de finales de diciembre.

## 1. Qué ha cambiado en BitChat

Revisado el 2026-11-29 en los repositorios oficiales, descargados y leídos sin ejecutar nada:

- **Especificación:** `WHITEPAPER.md`, versión 2.0, del 6 de julio de 2026.
- **iOS:** versión 2.0.1, último cambio el 2026-11-28. Licencia Unlicense (dominio público).
- **Android:** último cambio el 2026-11-29. Unas 83.000 líneas de Kotlin en 294 archivos. El archivo
  `LICENSE.md` es la GPL-3.0, aunque el README sigue diciendo "dominio público"; se trata como GPL-3.0,
  que es lo más estricto.

El protocolo ha crecido mucho desde la investigación 01. Además de la malla, ahora incluye:

- rutas elegidas por el emisor (enrutado por origen);
- sincronización del historial público entre vecinos;
- "mensajeros": móviles que llevan mensajes cifrados a quien no está cerca;
- una bandeja de salida para reintentar mensajes privados;
- archivos, notas de voz, voz en directo, Wi-Fi Aware y el transporte por internet (Nostr y Tor).

Implementarlo todo no es realista ni necesario. La decisión 0003 ya dejaba fuera Nostr, Tor y los canales
geográficos.

## 2. Lo mínimo para hablar con BitChat

Para leer y escribir en el chat público de la malla, y para reenviar los paquetes de los demás, hace falta:

| Pieza | Cómo es en BitChat |
|---|---|
| Servicio Bluetooth | Servicio GATT `F47B5E2D-4A9E-4C5A-9B3F-8E1D2C3A4B5C` con una característica `A1B2C3D4-E5F6-4A5B-8C9D-0E1F2A3B4C5D` que admite escritura y notificaciones. Cada móvil es a la vez central y periférico. Anuncia el servicio y su identificador de 8 bytes en los datos del anuncio, y pide un MTU de 517 bytes |
| Identidad | Dos pares de claves: Curve25519 para Noise y Ed25519 para firmar. El identificador en la malla son los 8 primeros bytes del SHA-256 de la clave de Noise |
| Paquete | Cabecera de 14 bytes en la versión 1 y 16 en la 2: versión, tipo, saltos restantes (TTL), hora en milisegundos, indicadores (destinatario, firma, compresión, ruta) y longitud. Después, el emisor (8 bytes), el destinatario opcional (8 bytes; todo `FF` es "a todos"), la ruta opcional, el contenido y la firma Ed25519 opcional (64 bytes). Contenido comprimido con DEFLATE sin cabeceras a partir de un umbral, y relleno hasta bloques de 256 a 2048 bytes |
| Tipos | Anuncio 0x01, mensaje 0x02, salida 0x03, Noise 0x10 y 0x11, fragmento 0x20, sincronización 0x21, archivo 0x22, voz 0x29 |
| Anuncio | Campos tipo-longitud-valor: apodo, clave de Noise, clave de firma y capacidades. Va firmado. Se repite cada 4 s si el móvil está solo y cada 15 a 30 s si tiene vecinos |
| Mensaje público | Tipo 0x02, destinatario "a todos", contenido en texto UTF-8, firmado, con 7 saltos |
| Firma | Ed25519 sobre el paquete sin la firma y con el TTL a 0, para que quien reenvía pueda restar saltos sin romperla |
| Reenvío | Hasta 7 saltos (5 donde hay muchos vecinos). Elimina duplicados recordando 1000 paquetes durante 5 minutos, espera de 10 a 220 ms al azar antes de reenviar y no devuelve el paquete por donde llegó |
| Fragmentos | Los paquetes de más de 512 bytes se parten en trozos de unos 469 bytes con un identificador de 8 bytes, el número de trozo y el total; hay 30 s para reunirlos |

Detalles importantes:

- **Criptografía en Android 8.** Ed25519 y X25519 no existen de serie en Android 8 (ya visto en la
  decisión 0013). BitChat usa Bouncy Castle 1.85 para Ed25519 y una copia de la librería noise-java
  (licencia MIT) para Noise. Habría que elegir y registrar la librería, como cualquier otra.
- **No hay vectores de prueba publicados del formato de paquete**, solo de Noise. Algunos detalles, como si
  el relleno entra en la firma, solo se confirman probando contra BitChat de verdad.

## 3. Lo que puede esperar

- **Mensajes privados cifrados (Noise XX).** Es la parte más delicada, y BitChat tuvo fallos de seguridad
  en ella (apartado 4). No hace falta para el chat público.
- **Mensajeros, bandeja de salida y sincronización del historial.** Mejoran la entrega cuando la gente se
  mueve, pero añaden mucho estado y almacenamiento.
- **Archivos, voz, rutas elegidas por el emisor y Wi-Fi Aware.**

Aunque no los use, un nodo de la malla puede reenviar los paquetes de esos tipos con las mismas reglas de
saltos y duplicados: así ayuda a que la malla llegue más lejos, sin poder leer nada cifrado. Si la batería lo
exige, se puede limitar.

## 4. Seguridad y privacidad

### Fallos que ya tuvo BitChat y que hay que evitar

El propio proyecto publicó en `docs/security-review-jul-27.md` una revisión de su app Android con fallos
graves. Algunos están corregidos en el código actual; la lista sirve igualmente como lista de comprobación:

- claves de sesión y mensajes privados escritos en el registro del sistema;
- una "bomba de descompresión": un paquete de 30 bytes que dice ocupar 2 GB al descomprimirse y agota la
  memoria;
- la protección contra mensajes repetidos, mal implementada;
- un anuncio que podía hacerse pasar por otro móvil, porque la clave de firma no quedaba ligada a la de Noise.

### Lo que la malla deja ver por diseño

La especificación lo dice claramente (apartado 8): "metadata is the weakest part of this design". Cualquiera
que esté cerca con un receptor Bluetooth ve:

- el apodo y las claves públicas de cada anuncio;
- un identificador fijo que permite seguir a un móvil de un sitio a otro;
- la lista de vecinos directos de cada móvil;
- el texto de los mensajes públicos.

Consecuencias para Kit Apagón (principio 8, privacidad total):

- La app tiene que decir, antes de activar la malla, que los mensajes son públicos y que cualquiera cerca
  puede leerlos y ver el apodo.
- Una identidad nueva en cada sesión, sin guardarla en el móvil, evita el seguimiento entre días. El chat
  público no necesita una identidad fija; los mensajes privados sí la necesitarían, y quedan para más tarde.
- Los mensajes, solo en memoria, como hace BitChat por defecto.
- La política de privacidad se actualizará antes de publicar la malla, como ya promete.

## 5. Android 8 a 16

### Permisos

Según la guía oficial de permisos de Bluetooth:

| Android | Qué pide | Lo que ve la persona |
|---|---|---|
| 8 a 11 (API 26-30) | `BLUETOOTH`, `BLUETOOTH_ADMIN` y `ACCESS_FINE_LOCATION`, porque en esas versiones buscar dispositivos Bluetooth se considera acceso a la ubicación | Permiso de ubicación |
| 10 y 11 (API 29-30) | Además, si la búsqueda se hace desde un servicio, `ACCESS_BACKGROUND_LOCATION` | Ubicación "todo el tiempo" |
| 12 en adelante (API 31+) | `BLUETOOTH_SCAN` con la marca `neverForLocation`, `BLUETOOTH_ADVERTISE` y `BLUETOOTH_CONNECT`; la ubicación se declara solo hasta la API 30 | "Dispositivos cercanos", sin ubicación |
| 14 en adelante (API 34+) | Servicio en primer plano de tipo `connectedDevice` con `FOREGROUND_SERVICE_CONNECTED_DEVICE` | Una notificación fija mientras la malla está activa |

Además, según fuentes no oficiales (foros de Nordic, que fabrica chips Bluetooth, y de desarrolladores),
hasta Android 11 muchas versiones solo devuelven resultados si la ubicación del sistema está activada.

El permiso de ubicación "todo el tiempo" en Android 10 y 11 es lo más delicado para la privacidad. Hay dos
salidas:

- en Android 10 y 11, que la malla solo busque vecinos con la app abierta;
- o pedir ese permiso explicando para qué es.

Antes de decidir conviene comprobar en un móvil real con Android 10 u 11 si basta con un servicio de tipo
ubicación iniciado con la app abierta. No tenemos ese móvil (apartado 6).

### Segundo plano

- Desde Android 8.1, una búsqueda sin filtro se detiene al apagar la pantalla (cambio de AOSP "Stop
  unfiltered BLE scanning on screen off"). La búsqueda tiene que filtrar por el servicio de BitChat. Algunos
  fabricantes, como Samsung, exigen además que el filtro no esté vacío.
- Los fabricantes cierran servicios en reposo (la investigación 01 ya lo anotó para Xiaomi). Hay que probar
  en varias marcas.

### Batería

BitChat ajusta la radio según la batería y si la app está abierta (`mesh/PowerManager.kt`):

| Situación | Búsqueda | Anuncio |
|---|---|---|
| App abierta, batería normal | 8 s sí, 2 s no | Cada 30 s |
| App abierta, batería baja | 2 s cada 30 s | Cada 60 s |
| En segundo plano con vecinos | 1 s cada 30 s | Cada 60 s |
| En segundo plano sin vecinos | 1 s cada 60 s | Cada 60 s |

No he encontrado mediciones publicadas de su consumo. El principio 7 pide medirlo:

- con `dumpsys batterystats`, la pantalla apagada una hora, con la malla activa y sin ella;
- tres veces cada caso, anotando el resultado en `docs/mediciones.md`;
- en el A51 y, si se consigue, en un móvil de gama baja.

## 6. Cómo probarla con un solo móvil (decisión 0009)

- **La lógica no necesita radio:** el formato de los paquetes, las firmas, los fragmentos, el reenvío y la
  eliminación de duplicados van en un módulo de Kotlin puro con tests. Varios "móviles" falsos conectados en
  memoria permiten probar el reenvío entre tres o más nodos.
- **La radio sí necesita móviles reales.** El emulador no sirve. Con el A51 solo no se puede probar nada de
  la malla: un móvil no se conecta consigo mismo.
- **Opciones:**
  - **Móviles prestados con BitChat instalado.** Es gratis, porque BitChat se instala gratis desde Google
    Play, GitHub o la App Store. Prueba a la vez la radio y la compatibilidad: Kit Apagón en el A51 contra
    BitChat en otro móvil. Un iPhone sirve con BitChat abierto en primer plano (investigación 01).
  - **Un Android de gama baja de segunda mano, con Android 8 a 11.** Cubre de una vez tres huecos: los
    permisos de 8 a 11, el móvil de referencia del principio 7 y las mediciones de batería realistas. Cuesta
    dinero; lo decide el propietario.
  - **Pedir móviles al ayuntamiento para la demostración**, que es cuando más hacen falta varios.

## 7. Plazo

La demostración es a finales de diciembre de 2026, dentro de unas cuatro semanas. Estimación honesta:

- El chat público compatible con BitChat cabe si a mediados de diciembre hay al menos un segundo móvil para
  probar.
- Los mensajes privados cifrados no caben con la calidad que exige el proyecto.
- Sin un segundo móvil, la malla puede llegar a la demostración con todos los tests en verde, pero sin
  haberse probado nunca por radio. No se debería enseñar así.

Nota del 2026-12-01: el propietario aclaró que la fecha de la demostración se mueve si hace falta. El plazo no
limita el alcance ni las pruebas: cada parte se hace con el tiempo que necesite para funcionar bien y probarse
en móviles reales. Los mensajes privados siguen después del chat público porque así lo decidió el propietario
(decisión 0020), no por falta de tiempo.

## 8. El transporte Bluetooth en detalle

Añadido el 2026-12-01, antes de escribir la radio, leyendo el código de las mismas versiones del apartado 1.

- **Roles y servicio:** cada móvil es servidor GATT y cliente a la vez. El servidor tiene un servicio con una
  sola característica (lectura, escritura, escritura sin respuesta y notificaciones) y su descriptor de
  notificaciones `0x2902`. La versión de desarrollo de iOS usa otro servicio (`…4B5A`, "testnet"); la
  publicada usa `…4B5C`, la misma que Android.
- **Anuncio por radio:** el servicio en los datos del anuncio y el identificador de 8 bytes como datos del
  servicio en la respuesta al escaneo, sin el nombre del móvil.
- **Búsqueda:** filtrada por el servicio, como pide el apartado 5. Descarta las señales débiles según el modo
  de energía (de -95 a -65 dBm), conecta como mucho con 8 móviles, lo intenta 3 veces con 5 s entre intentos
  y vuelve a arrancar la búsqueda si Android la para sin avisar.
- **Conexión como cliente:** pide un MTU de 517 bytes; si falla, desconecta. Después busca el servicio y
  activa las notificaciones; si falta algo, desconecta.
- **Un paquete por escritura:** cada escritura sin respuesta o notificación lleva un paquete entero, con una
  sola en curso por enlace y una cola limitada. Si un paquete no cabe en un enlace, iOS lo parte en fragmentos
  de `max(64, límite - 42)` bytes para ese enlace; Android parte todo lo que pasa de 512 bytes. Los fragmentos
  copian emisor, destinatario, hora, saltos y ruta, no van firmados y un fragmento nunca se vuelve a partir.
  Hasta un anuncio propio puede no caber en un enlace con un iPhone (182 bytes), así que la app también
  tiene que partir según el enlace.
- **Relleno:** por Bluetooth solo se rellenan los paquetes de Noise. Los anuncios y los mensajes públicos
  viajan sin relleno, aunque la firma se calcule sobre el paquete rellenado.
- **Paquetes reunidos:** Android trata el paquete reunido como uno recibido más. Esta app lo lee, pero solo
  reenvía los fragmentos, que ya llegan a todos los enlaces (decisión 0020), para no duplicar el tráfico.
- **Anuncios:** uno en cada enlace nuevo, a los 200 ms, y luego cada 30 s con la app abierta y batería
  normal; cada 60 s en ahorro o en segundo plano; cada 120 o 300 s con batería baja o crítica.
- **Modos de energía:** con la app abierta, busca 8 s de cada 10 (continuo si está cargando; 2 s de cada 30
  por debajo del 20 % de batería; 1 s de cada 30 por debajo del 10 %). En segundo plano, 1 s de cada 30 con
  vecinos y de cada 60 sin ellos.
- **Un segundo extremo para probar sin pedir un móvil:** BitChat es una app universal para iOS y macOS y es
  gratuita en la App Store. El Mac del propietario tiene Bluetooth, así que BitChat en el Mac puede probar la
  radio y la compatibilidad contra Kit Apagón en el A51. Debe ser la versión publicada: la de desarrollo usa
  el servicio de pruebas. No sustituye a dos Android con Kit Apagón (decisión 0009), pero permite empezar ya.
  El propietario prefirió el 2026-12-01 probar con un móvil prestado, como dice la decisión 0009.

## Fuentes

- https://github.com/permissionlesstech/bitchat (`WHITEPAPER.md` versión 2.0, `LICENSE`, `SECURITY.md`),
  revisado en el commit `b763f1b` del 2026-11-28.
- https://github.com/permissionlesstech/bitchat-android (`LICENSE.md`, `README.md`, `AndroidManifest.xml`,
  `protocol/BinaryProtocol.kt`, `model/IdentityAnnouncement.kt`, `mesh/BluetoothMeshService.kt`,
  `mesh/PowerManager.kt`, `util/AppConstants.kt`, `docs/security-review-jul-27.md`,
  `docs/device-transport-test-matrix.md`), revisado en el commit `cd9828a` del 2026-11-29.
- Apartado 8: `BluetoothGattServerManager.kt`, `BluetoothGattClientManager.kt`, `BluetoothConnectionTracker.kt`,
  `BluetoothPacketBroadcaster.kt`, `BLEPacketPaddingPolicy.kt`, `FragmentManager.kt`, `FragmentingPacketSender.kt`,
  `PacketProcessor.kt` y `PowerManager.kt` de Android (commit `cd9828a`); `BLEService.swift`,
  `BLEOutboundPacketPolicy.swift`, `BLEOutboundFragmentPlanner.swift`, `BLEService+OutboundTransport.swift`
  y `README.md` de iOS (commit `b763f1b`).
- https://developer.android.com/develop/connectivity/bluetooth/bt-permissions
- https://developer.android.com/develop/background-work/services/fgs/service-types
- https://developer.android.com/develop/connectivity/bluetooth/ble/find-ble-devices
- https://android.googlesource.com/platform/packages/modules/Bluetooth/+/465c10d352%5E ("Stop unfiltered BLE
  scanning on screen off")
- https://devzone.nordicsemi.com/f/nordic-q-a/23996/nrf-connect-location-services/94470 (ubicación del
  sistema para buscar, fuente no oficial)
