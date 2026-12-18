# Mediciones en dispositivos reales

Registro de lo medido en móviles reales, para seguir la evolución del rendimiento a medida que la
app crece (principio 7: el consumo se mide, no se supone). Las mediciones de la versión de
depuración no cuentan: siempre es más lenta y pesada que la de publicación.

## Dispositivos

| Dispositivo | Sistema | Memoria | Arquitectura | Observaciones |
|---|---|---|---|---|
| Samsung Galaxy A51 (SM-A515F) | crDroid, derivado de LineageOS, sobre Android 16 (API 36) | 4 GB | arm64-v8a | No es el sistema de Samsung: cierra menos las apps en segundo plano. No representa a un móvil de gama baja ni sirve para probar los permisos de Android 8 a 11. |
| Motorola Moto G7 Plus | Android 10 (API 29), el de Motorola | 4 GB, según el fabricante | arm64-v8a | Prestado. Su batería está defectuosa: no sirve para medir el consumo. |

## 2026-11-26: esqueleto inicial (pantalla de inicio)

Versión de publicación (R8 activado), firmada solo para la prueba con la clave de depuración local.

| Medida | Resultado | Cómo se midió |
|---|---|---|
| Tamaño del APK | 0,9 MB | `app-release-unsigned.apk` |
| Arranque en frío | 459-483 ms (5 arranques) | `adb shell am start -W`, valor `TotalTime`, cerrando la app antes con `am force-stop` |
| Memoria | 31 MB (PSS) | `adb shell dumpsys meminfo`, con la pantalla de inicio abierta |

Comprobaciones manuales:

- La pantalla de inicio se ve correctamente en modo oscuro, con fondo negro.
- El botón "Llamar al 112" abre el marcador con el 112 escrito y no inicia la llamada. Se salió del
  marcador con la tecla atrás y el registro de llamadas del sistema quedó vacío.

Referencia: la versión de depuración tardó 2,9 s en arrancar y usó 75 MB.

## 2026-11-26: primer mapa sin conexión (decisión 0010)

Versión de publicación (R8 activado), APK de arm64-v8a firmado solo para la prueba con la clave de
depuración local. Paquete de Irun (`ES-20045`, margen de 3 km, zoom máximo 14, 3,8 MB) instalado con
`scripts/install-test-package.sh`. El móvil no tenía ninguna red activa durante la prueba
(`dumpsys connectivity`: `Active default network: none`).

| Medida | Resultado | Comparación con el esqueleto |
|---|---|---|
| Tamaño del APK, arm64-v8a | 14,2 MB | 0,9 MB antes: casi todo es la librería nativa de MapLibre |
| Tamaño del APK, armeabi-v7a | 11,0 MB | - |
| Arranque en frío hasta la pantalla de inicio | 513-553 ms (5 arranques) | 459-483 ms antes |
| Memoria en la pantalla de inicio | 34 MB (PSS) | 31 MB antes |
| Memoria con el mapa de Irun abierto | **230 MB (PSS)**: 145 MB gráficos, 60 MB nativa, 4 MB Java | - |

Comprobaciones manuales en el móvil:

- El mapa se dibuja sin red. El registro de MapLibre confirma que no tiene conexión
  (`Mbgl-ConnectivityReceiver: connected - false`) y no aparece ningún intento de acceso a internet.
- Los nombres salen en su forma oficial local: Irun, Hendaye, Oiartzun, Biriatou, Lesaka.
- Al acercarse a nivel de calle, el zoom 14 ampliado se lee bien: nombres de calles, barrios,
  edificios y lugares con icono. Queda resuelto el punto pendiente de la decisión 0006.
- La tecla atrás vuelve del mapa a la pantalla de inicio sin cerrar la app.
- MapLibre registra errores al pedir rangos de caracteres no incluidos (árabe, 1536-1791; tifinagh,
  11520-11775; selectores de variación, 65024-65279). Son nombres de lugares en otros alfabetos que no
  se muestran, como prevé la decisión 0010. No afecta al resto del mapa.

### Riesgo detectado: memoria con el mapa abierto

230 MB es mucho para el móvil de referencia del principio 7 (2 GB de RAM). La mayor parte (145 MB) es
memoria gráfica, que depende de la resolución de la pantalla: el A51 tiene 1080 x 2400, y un móvil
de gama baja suele tener menos. Antes de la demo hay que:

1. Medirlo en el emulador configurado con 2 GB de RAM y una pantalla de gama baja.
2. Revisar qué opciones de MapLibre reducen la memoria (caché de teselas, precarga de zooms vecinos,
   tipo de superficie de dibujo) y medir el efecto de cada una por separado.

### 2026-11-26: memoria del mapa en el emulador de 2 GB

Emulador Pixel 9 con Android 16 (arm64), limitado a 2 GB de memoria y con pantalla de gama baja
(720 x 1600 a 320 ppp, ajustada con `adb shell wm size` y `wm density`). Versión de publicación, mapa
de Irun, tres pasadas por variante: vista inicial y después de cinco dobles toques sobre el centro
de Irun (nivel de calle). Script de medición en el historial de la sesión; se repetirá en una
herramienta del proyecto si estas mediciones se vuelven habituales.

| Variante | PSS vista inicial | PSS a nivel de calle | Memoria nativa a nivel de calle |
|---|---|---|---|
| Configuración actual | 96-132 MB | 117-135 MB | 94-95 MB |
| Sin precarga de zooms vecinos (`prefetchZoomDelta = 0`) | 115-128 MB | 125-126 MB | 85-86 MB |
| Sin caché de teselas (`tileCacheEnabled = false`) | 114-125 MB | 113-123 MB | 81-84 MB |

Conclusiones:

- **El emulador no contabiliza la memoria gráfica** (aparece 0 MB), que en el A51 era la parte más
  grande (145 MB). Sus cifras no son comparables con las de un móvil real.
- Con 2 GB y el mapa abierto, el sistema sigue en estado "normal" y la app no se cierra por falta de
  memoria. El mapa se dibuja correctamente en la pantalla de gama baja, también en modo claro.
- Las dos opciones de MapLibre reducen la memoria nativa alrededor de un 10 %, dentro de la variación
  entre pasadas. Desactivar la caché obliga además a volver a leer y procesar teselas, con más gasto
  de procesador y batería. **No se adopta ninguna** hasta medir la memoria gráfica en un móvil real
  de gama baja; eso forma parte de la decisión pendiente 0009.
- Se adopta sin coste: el mapa libera sus cachés cuando el sistema avisa de que queda poca memoria
  o cuando deja de verse (`onLowMemory` de MapLibre), algo que antes no se hacía.
- Una primera medición sin precarga se descartó porque la compilación había fallado y se midió, sin
  saberlo, el APK anterior. El script de medición ahora solo se ejecuta si la compilación termina bien.

## 2026-11-26: lugares en el mapa (decisión 0011)

Galaxy A51, versión de publicación, paquete de Irun con 273 lugares (`places.json`, 53 KB). Tres
pasadas: vista inicial y tras cinco dobles toques sobre el centro de Irun.

| Medida | Resultado | Antes de los lugares |
|---|---|---|
| Tamaño del APK, arm64-v8a | 14,4 MB | 14,2 MB |
| Tamaño del APK, armeabi-v7a | 11,1 MB | 11,0 MB |
| Memoria, vista inicial | 223-229 MB (PSS), 137 MB gráficos | 230 MB |
| Memoria, a nivel de calle | 241 MB (PSS), 136 MB gráficos, 80 MB nativa | - |

Los lugares apenas añaden memoria. El riesgo de memoria del mapa sigue siendo el mismo que antes.

Comprobaciones manuales en el móvil, sin red:

- Los lugares se dibujan con su icono y color. Cuando se solapan gana el más importante; las fuentes
  solo aparecen a partir del zoom 13.
- Los marcadores no tapan los nombres de pueblos, regiones y países (Irun, Oiartzun, Hendaye). En
  una primera versión los tapaban; un segundo intento los amontonaba unos sobre otros. La solución
  final coloca la capa de lugares justo encima de los nombres de barrios.
- Al tocar una farmacia el mapa se centra en ella y se abre su ficha con tipo y fuente del dato.
- Desde la lista, elegir el hospital del Bidasoa lo abre en el mapa con su ficha y su teléfono.
- La tecla atrás cierra primero la ficha y después vuelve a la pantalla de inicio. En la primera
  versión salía directamente al inicio.

Problemas de los datos de OpenStreetMap vistos en la prueba (no de la app):

- Una farmacia tiene como nombre su dirección ("Pintor Berrueta, 1").
- El hospital del Bidasoa aparece dos veces: como punto y como edificio. El generador debería
  eliminar estos duplicados; queda pendiente para el paso 3.

## 2026-12-01: Mensajes cerca, primer paso (decisiones 0020 y 0021)

Versión de publicación (R8 activado), sin firmar, compilada en el Mac. Se compara `main` (con la guía y el
formato de los paquetes de la malla, que todavía no llega a la app) con la rama que añade la pantalla de
Mensajes cerca, su servicio y Bouncy Castle.

| APK | Antes | Después | Diferencia |
|---|---|---|---|
| arm64-v8a | 15 714 108 bytes | 15 758 910 bytes | +44 802 bytes (0,3 %) |
| armeabi-v7a | 12 296 730 bytes | 12 341 532 bytes | +44 802 bytes (0,4 %) |

El archivo de Bouncy Castle ocupa 7,3 MB, pero R8 solo deja en la app las clases de Ed25519 y X25519 que se
usan, como preveía la decisión 0021.

## 2026-12-04: Wikipedia esencial y Medicina (decisiones 0022 y 0023)

Versión de publicación (R8 activado), APK de arm64-v8a firmado solo para la prueba con la clave de depuración
local. Para los tiempos se compiló una copia con registros temporales (abrir el archivo, cada búsqueda, cada
recurso que pide la vista de lectura y la carga completa de la página), que no está en el repositorio. Tres
pasadas por Wikipedia, cerrando la app antes de cada una: abrirla, buscar "Hipot" letra a letra y abrir
"Hipotermia". La memoria se midió con `adb shell dumpsys meminfo` después de cada paso. Durante las pasadas se
descargaba en segundo plano otro paquete, así que los tiempos son, si acaso, algo peores de lo normal.

| Medida | Wikipedia esencial (4,3 MB, 199 artículos) | Medicina sin imágenes de Kiwix (171 MB) |
|---|---|---|
| Abrir el archivo y preparar el índice | 63-84 ms | 39-49 ms |
| Buscar por título, la búsqueda más lenta | 6 ms | 35 ms (la primera, que carga la lista de títulos) |
| Abrir un artículo hasta que la página termina de cargar | 119-133 ms | 117-133 ms |
| Memoria con la pantalla abierta | 104-119 MB (PSS), 66 MB gráficos | 72-103 MB |
| Memoria leyendo un artículo | 152-156 MB, 18 MB nativa | 121-140 MB |

| APK de publicación | Tamaño | El 2026-12-01 |
|---|---|---|
| arm64-v8a | 20 652 299 bytes | 15 714 108 bytes |
| armeabi-v7a | 17 127 779 bytes | 12 296 730 bytes |

Conclusiones:

- La Wikipedia se lee con soltura: todo responde en menos de un séptimo de segundo, también con un archivo 40 veces
  mayor que la esencial.
- Leer un artículo añade unos 35-50 MB, casi todo del WebView. Queda por debajo de los 230 MB del mapa, que sigue
  siendo el riesgo de memoria de la app.
- El APK crece unos 4,9 MB desde el 2026-12-01: 4,3 MB son la propia Wikipedia esencial, y el resto el lector, el
  descompresor zstd y lo añadido desde entonces.
- No se llegó a medir toda la Wikipedia en español (13,3 GB): durante su descarga el propietario decidió quedarse
  solo con la esencial (decisión 0023).

## 2026-12-06: Mensajes cerca entre el A51 y un iPhone con BitChat (decisión 0009)

Primera prueba de la malla entre dos móviles reales: el A51 con la rama `feature/malla-nodo` (versión de
depuración) y un iPhone del propietario con BitChat de la App Store. No se consiguió un segundo Android, así que
Kit Apagón con Kit Apagón y BitChat para Android siguen sin probar.

| Prueba | Resultado |
|---|---|
| Se encuentran | Sí. Al encender Mensajes cerca, el A51 se conecta al iPhone en menos de un segundo y el iPhone al A51. El A51 muestra «1 móvil cerca: anon6585». |
| Del A51 al iPhone | Llega. |
| Del iPhone al A51 | No llegaba: BitChat para iPhone manda los mensajes públicos sin destinatario, y la app solo aceptaba el destinatario de difusión. Corregido el mismo día; después, llega. |
| Mensaje largo del iPhone (más de 200 letras) | Llega comprimido (124 bytes) y se muestra entero, con la firma válida. |
| Apodo de 29 bytes en el A51 | El iPhone muestra el apodo y sus mensajes. |

- El A51 negocia con el iPhone paquetes de hasta 517 bytes. Por eso la presentación con el apodo largo, de unos
  185 bytes, pudo llegar entera: la prueba no demuestra que el iPhone recomponga los trozos que manda el A51.
- El iPhone cambia su dirección Bluetooth cada pocos minutos; el A51 lo vuelve a encontrar y se conecta solo.
- Para ver los paquetes se registraron los bytes recibidos en una versión de depuración temporal, que no llegó al
  repositorio: la app no registra mensajes.
- Sin medir todavía: el consumo de batería con la malla encendida y los mensajes largos desde el A51, que la app
  aún limita a 99 bytes.

## 2026-12-07: batería con Mensajes cerca encendido (A51)

Versión de depuración de la rama `feature/malla-nodo`. El A51 no deja leer la corriente real sin root, y su modelo de
consumo no tiene valores para el Bluetooth, así que Android no calcula mAh para la radio. Se midió lo que sí es real:
el tiempo de uso de cada recurso, con `dumpsys batterystats`. Para que Android lo registrara con el móvil conectado
al ordenador, se simuló que no cargaba (`dumpsys battery unplug`, deshecho al terminar con `dumpsys battery reset`).
Dos tramos con la pantalla apagada y sin ningún móvil cerca:

| | Malla encendida (22 min) | Sin malla (20 min) |
|---|---|---|
| Pantalla encendida | 29 s | 2 s |
| Búsqueda Bluetooth de la app | 38 s en 23 ráfagas (2,9 %) | 0 s |
| Radio Bluetooth recibiendo | 67 s (5,1 %) | 35 s (2,9 %) |
| Radio Bluetooth emitiendo | 1,6 s (0,1 %) | 0 s |
| CPU de la app | 1,95 s | 0,32 s |
| Bloqueos de suspensión de la app | ninguno | ninguno |

- Con la app cerrada, la malla busca en ráfagas cortas, como prevé la decisión 0020: un 2,9 % del tiempo.
- La app no impide que el móvil duerma: no mantiene ningún bloqueo de suspensión.
- La malla añade unos 32 s de recepción y 1,6 s de emisión cada 20 minutos. Con los consumos típicos de un chip
  Bluetooth de bajo consumo serían menos de 1 mAh por hora, menos del 0,03 % de los 4000 mAh del A51. Es una
  estimación con valores supuestos, no una medida.
- Sin medir todavía: el consumo con otro móvil conectado, y el gasto real con el móvil desenchufado varias horas
  (por ejemplo, una noche con la malla encendida y otra sin ella), que confirmaría la estimación.

## 2026-12-07: la app en Android 8, en el emulador

Primera prueba de la app en un Android 8 de verdad: el emulador de Android Studio con la imagen «Google APIs» de
Android 8.0 (API 26, arm64), 2 GB de RAM, 2 núcleos y pantalla de 720 × 1280 a 320 dpi (360 × 640 dp). Es un
Android 8 real, así que detecta lo que Robolectric no ve: los tests de Robolectric usan el Java del ordenador. No
vale para la velocidad, porque el procesador es el del Mac, ni para la malla, porque no tiene Bluetooth.

| Pantalla | Resultado |
|---|---|
| Portada, guía (temas, un tema y sus fuentes) | Bien |
| Wikipedia: temas, búsqueda con el teclado abierto y un artículo | Bien, con el visor web de Android 8 (Chrome 58, de 2017); los marcos vacíos de las imágenes se ocultan |
| Elegir y descargar un municipio (Albarracín, 5,1 MB) | Bien |
| Mapa | **La app se cerraba al abrirlo.** Corregido el mismo día; después, bien, con sus lugares y su lista |
| Actualizaciones y «Acerca de» | Bien |
| Mensajes cerca | Dice que el móvil no tiene Bluetooth de bajo consumo, como debe |

- **El fallo del mapa:** desde la versión 12 de MapLibre, el paquete `android-sdk` dibuja con Vulkan, y el emulador
  de Android 8 no lo tiene: «No Vulkan compatible GPU found». Muchos móviles baratos y antiguos tampoco lo tienen,
  o lo tienen con fallos. La decisión 0010 pedía la variante OpenGL ES, que ahora se publica como
  `android-sdk-opengl`; la app pasa a usarla, y un test comprueba que no vuelve la de Vulkan. En el A51, que sí
  tiene Vulkan, no se había notado.
- La variante OpenGL ES ocupa menos: su librería nativa pesa 10,5 MB en arm64 y 7,7 MB en armeabi-v7a, frente a
  12,4 y 9,2 MB de la de Vulkan (sin comprimir). El APK de publicación para arm64 queda en 17,9 MB.
- Con el mapa de Albarracín abierto, la app ocupa 101 MB de memoria (PSS total).
- Detalle menor: al borrar una búsqueda en la Wikipedia, la lista de temas reaparece a media altura en vez de arriba.

### El mapa con OpenGL ES en el A51

El mismo día, en el Galaxy A51, versión de publicación de las dos variantes con el mismo municipio descargado. Tres
pasadas de cada una: vista inicial y tras cinco dobles toques sobre el centro.

| Medida | Vulkan (`main`) | OpenGL ES |
|---|---|---|
| Memoria, vista inicial | 243-244 MB (PSS), 138 MB gráficos, 69-72 MB nativa | 206 MB (PSS), 122-126 MB gráficos, 47-52 MB nativa |
| Memoria, a nivel de calle | 243-245 MB (PSS), 137 MB gráficos, 70-72 MB nativa | 217-218 MB (PSS), 120-121 MB gráficos, 63-64 MB nativa |
| Tamaño del APK, arm64-v8a | 19,7 MB | 17,9 MB |

- El mapa se dibuja bien con OpenGL ES, también al moverlo y al acercarlo.
- OpenGL ES usa entre 25 y 38 MB menos de memoria que Vulkan en el mismo móvil. El riesgo de memoria del mapa baja,
  pero no desaparece: pasa de 200 MB en una pantalla de 1080 x 2400.

### Más pruebas del mapa con OpenGL ES

| Prueba | Dónde | Resultado |
|---|---|---|
| Salir a la pantalla de inicio del móvil y volver | A51 | El mapa se vuelve a dibujar |
| Cambiar entre «Mapa» y «Lista» cinco veces | A51 | Bien |
| Salir del mapa y volver a entrar 90 veces | A51 | Sin cierres. La memoria sube de 275 a unos 320 MB en las 30 primeras entradas (versión de depuración) y ahí se queda: no es una fuga |
| Aviso de memoria crítica del sistema y mover el mapa | A51 | Bien |
| El sistema cierra la app en segundo plano y se vuelve a ella | A51 | Vuelve al mapa y lo dibuja |
| Girar la pantalla con el mapa abierto | Emulador de Android 8 | Bien |
| Versión de publicación (R8): guía, Wikipedia, mapa, lista, Actualizaciones, «Acerca de» y Mensajes cerca | Emulador de Android 8 | Bien |
| Móvil con OpenGL ES 2.0 y sin la 3.0 | Emulador de Android 8 con `-feature -GLESDynamicVersion` | Antes, el mapa salía en blanco, sin lugares y sin explicación. Ahora la app avisa y ofrece la lista; los datos de cada lugar se ven igual |

- **OpenGL ES 3.0:** MapLibre dibuja con sombreadores `#version 300 es` y pide una configuración gráfica con
  OpenGL ES 3.0. Android solo garantiza la 2.0, y algunos móviles muy baratos se quedan ahí (por ejemplo, los
  de chip gráfico Mali-400). En ellos MapLibre no se cierra, pero deja el mapa en blanco. La app pregunta al
  móvil antes de dibujarlo.
- **Sin probar:** la versión de 32 bits (armeabi-v7a). Ni el A51 con crDroid ni el emulador de este Mac pueden
  ejecutar aplicaciones de 32 bits. Hace falta un móvil prestado, por ejemplo uno con Android Go. Tampoco se ha
  probado un móvil real sin OpenGL ES 3.0: solo el emulador limitado a la 2.0.
- MapLibre avisa en el registro de que le faltan caracteres de alfabetos no latinos para algunos nombres. Es lo
  previsto en la decisión 0010: solo se incluyen las letras latinas.

## 2026-12-08: prueba completa en un Android 10 real (Moto G7 Plus)

Primera prueba de toda la app en un móvil real que no es el A51: versión de publicación (R8 activado), firmada solo
para la prueba con la clave de depuración local.

| Medida | Resultado | Cómo se midió |
|---|---|---|
| Tamaño del APK, arm64-v8a | 18,8 MB | APK de publicación |
| Arranque en frío hasta la portada | 437-474 ms (5 arranques) | `adb shell am start -W`, valor `TotalTime`, cerrando la app antes con `am force-stop` |
| Memoria en la portada | 18-20 MB (PSS) | `adb shell dumpsys meminfo` |
| Memoria con un artículo de la Wikipedia abierto | 73 MB (PSS) | ídem |
| Memoria con el mapa de Irun | 141-145 MB (PSS) | ídem |
| Memoria con el mapa de Madrid | 248 MB (PSS), 143 MB de memoria nativa | ídem |
| Descarga de Irun (3,8 MB) | Menos de 7 s, por Wi-Fi | En la app |
| Descarga de Madrid (18,6 MB) | Unos 4,5 MB/s, por Wi-Fi | En la app |

- **Descarga cortada:** se apagó el Wi-Fi con la descarga de Madrid al 61 %. Al volver la red, siguió desde los
  11,45 MB que ya tenía, sin empezar de cero (decisión 0014).
- **Memoria del mapa:** en esta pantalla, más pequeña que la del A51, el mapa de un municipio pequeño ocupa unos
  140 MB, pero el de una ciudad grande como Madrid pasa de 240 MB. Es el riesgo ya anotado para el móvil de
  referencia de 2 GB, y crece con el tamaño del municipio.
- **Fallos encontrados:** la prueba encontró una docena de fallos, de la barra de navegación tapando avisos a la
  Wikipedia perdida al cerrarse la app. Se corrigieron entre el 8 y el 9 de diciembre, cada uno con su test y su
  pull request.
- **Sin medir:** el consumo de batería, porque la batería de este móvil está defectuosa.

## 2026-12-10: prueba en limpio de `main` en el A51

Versión de publicación (R8 activado), firmada solo para la prueba con la clave de depuración local. Antes se
desinstaló la anterior con todos sus datos.

- **Fallo encontrado y corregido:** después de usar la Wikipedia, la app se cerraba siempre al elegir un
  municipio, con un fallo nativo. La causa y el arreglo están en la decisión 0027.
- **Descarga de un municipio de 3,2 MB:** unos 4 s por Wi-Fi, desde tocar "Descargar" hasta ver el mapa. Sin red,
  la app explica que no puede descargar la lista de municipios y ofrece reintentar.
- **Vuelve todo como estaba tras cerrarse la app:** la guía (tema y posición), la Wikipedia (artículo, posición y
  búsqueda) y el mapa (pestaña, filtro y cámara). Se cerró la app con `am kill` estando en segundo plano, como
  hace Android cuando le falta memoria.
- **Borrar el municipio que se muestra:** la app avisa de que es el único mapa, y el mapa deja de mostrarlo.
- **Girar el móvil y letra grande:** el propietario lo probó en el A51 el mismo día, sin problemas.
- **Sin comprobar en un móvil real:** el aviso de los enlaces externos por encima de la barra de navegación de
  tres botones. El A51 usa la navegación por gestos, y el Moto, que usaba tres botones, ya no está disponible.
  Se comprobó en el emulador (Android 16, navegación de tres botones) con la misma versión de publicación: al
  tocar el enlace de la licencia al final de un artículo, el aviso queda entero por encima de la barra, que
  ocupa los 126 px de abajo. Es un problema de márgenes de pantalla, que el emulador calcula igual que un móvil.

## 2026-12-17: una noche con Mensajes cerca encendido (A51)

Versión de publicación del 10 de diciembre, desenchufado de 22:31 a 07:56 (9 h 25 min), con la pantalla apagada, sin
Wi-Fi ni ubicación y sin ningún móvil con la malla cerca. Datos de `dumpsys batterystats` y `dumpsys bluetooth_manager`.

| Medida | Resultado |
|---|---|
| Batería de todo el móvil | del 100 al 95 %, 198 mAh de 3960 |
| Mensajes cerca y su anuncio | encendidos toda la noche |
| Búsquedas de la app | **3, de 1 s cada una** |
| Radio Bluetooth recibiendo | 2,9 % |
| Radio Bluetooth emitiendo | 0,1 % |

- **Fallo encontrado:** con el móvil dormido la malla casi no buscaba. Las pausas entre búsquedas dependían de un
  temporizador (`Handler.postDelayed`) que se para con el procesador. La medición del 7 de diciembre no lo vio porque
  el cable USB mantenía el móvil despierto, así que su 2,9 % de búsqueda solo vale para un móvil despierto.
- **Por eso esta noche no mide el gasto de la malla,** solo el del móvil mientras se anuncia.
- **Arreglo** (decisión 0020): sin vecinos, la búsqueda en segundo plano no se interrumpe. En el A51 con la pantalla
  apagada y conectado por USB, siguió en marcha sin cortes durante la comprobación, de 106 s.

## 2026-12-17: un día con la búsqueda arreglada (A51)

Versión de publicación con el arreglo anterior, en las mismas condiciones que esa noche, desenchufado de 08:09 a
22:35 (14 h 26 min).

| Medida | Antes del arreglo (9 h 25 min) | Con el arreglo (14 h 26 min) |
|---|---|---|
| Tiempo con la búsqueda en marcha | 3 s | 14 h 26 min, todo el tiempo |
| Batería de todo el móvil | 198 mAh, del 100 al 95 % | 368 mAh, del 100 al 90 % |
| Gasto medio de todo el móvil | 21,0 mAh por hora | 25,5 mAh por hora |
| Radio Bluetooth recibiendo | 2,9 % | 7,9 % |
| Procesador despierto | 0,6 % | 0,6 % |

- **La búsqueda aguanta con el móvil dormido.** Android no la detuvo ni la frenó, y no despertó más al procesador.
- **Buscar sin pausas añade unos 4,5 mAh por hora,** un 0,11 % de la batería del A51 cada hora y cerca de un 2,7 % al
  día. Es una sola medida de cada caso, a horas distintas, así que es aproximada.
- **Sin comprobar todavía:** el gasto con otros móviles cerca o enlazados, y que un móvil dormido encuentre a otro.

## 2026-12-18: una noche con Mensajes cerca apagado (A51)

Misma versión y mismas condiciones, con Mensajes cerca apagado y desenchufado de 22:59 a 08:49 (9 h 50 min).

| | Mensajes cerca | Gasto de todo el móvil | Radio Bluetooth recibiendo |
|---|---|---|---|
| Noche del 16, antes del arreglo | encendido, casi sin buscar | 21,0 mAh por hora | 2,9 % |
| Día 17, con el arreglo | encendido, buscando siempre | 25,5 mAh por hora | 7,9 % |
| Noche del 17 | apagado | 31,0 mAh por hora (305 mAh, del 100 al 92 %) | 3,1 % |

- **Con la malla apagada el móvil gastó más que con ella encendida.** La diferencia entre medidas viene de otras
  causas: la hora, la temperatura, lo que hace Android por su cuenta y que la batería pierde más en las primeras
  horas tras llegar al 100 %. Esas variaciones, de 5 a 10 mAh por hora, son mayores que el gasto de la malla.
- **Conclusión:** en reposo y sin nadie cerca, la malla gasta menos de lo que este método distingue. La radio
  recibiendo pasa del 3,1 al 7,9 % del tiempo, que con los consumos típicos de un chip de bajo consumo son unos pocos
  mAh por hora. Para medirlo mejor haría falta un medidor de corriente o el acceso de root.
- **Con esto se fija el apagado automático** que pide la decisión 0020.
- **Sin medir:** el gasto con otros móviles cerca o enlazados, que despiertan al móvil con cada mensaje.
