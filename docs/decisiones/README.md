# Registro de decisiones

Cada decisión técnica relevante tiene su propio archivo numerado (`0001-...md`).
Una decisión aceptada no se edita: si cambia, se escribe una nueva que la sustituye y se enlazan.
Única excepción: corregir un error de hecho que no cambia la decisión (por ejemplo, el nombre de un
dispositivo). La corrección se hace en el mismo texto, indicando su fecha.

## Estados

- **Propuesta:** escrita y pendiente de aprobación del propietario.
- **Aceptada:** aprobada; el código debe seguirla.
- **Sustituida:** reemplazada por otra decisión, que se indica.
- **Rechazada:** se valoró y se descartó; se conserva para no repetir el análisis.

## Plantilla

```markdown
# NNNN. Título

Fecha: AAAA-MM-DD. Estado: Propuesta.

## Contexto
Qué problema hay que resolver y qué restricciones aplican.

## Alternativas consideradas
Cada opción con sus ventajas e inconvenientes.

## Decisión
Qué se elige y por qué.

## Consecuencias
Qué implica, qué se gana, qué se pierde y qué queda pendiente.
```

## Índice

| Número | Título | Estado |
|---|---|---|
| 0001 | Licencia del proyecto: GPL-3.0-or-later | Aceptada |
| 0002 | Versión mínima: Android 8.0 (API 26) | Aceptada |
| 0003 | Mensajería en malla compatible con el protocolo de BitChat | Aceptada |
| 0004 | Mapas sin conexión con MapLibre y PMTiles | Aceptada |
| 0005 | Guía propia primero; Kiwix como ampliación posterior | Aceptada |
| 0006 | Generación y distribución de los paquetes por municipio | Aceptada (límites y firma sustituidos por la 0013) |
| 0007 | Formato abierto para los datos oficiales de los ayuntamientos | Aceptada |
| 0008 | Arquitectura de la app y librerías base | Aceptada |
| 0009 | Pruebas con móviles reales | Aceptada |
| 0010 | Primer mapa sin conexión: MapLibre, estilo y recursos | Aceptada |
| 0011 | Puntos de interés: tipos, formato y presentación | Aceptada |
| 0012 | Repetir las comprobaciones solo cuando falla una descarga | Aceptada |
| 0013 | Paquetes de toda España: límites, firma, publicación y descarga | Aceptada (publicación sustituida por la 0014) |
| 0014 | Publicación mensual de los paquetes | Aceptada (formato del índice sustituido por la 0017) |
| 0015 | Reintentos de la publicación mensual cuando Geofabrik rechaza la descarga | Aceptada |
| 0016 | Municipios con un límite incompleto o mal etiquetado en OpenStreetMap | Aceptada |
| 0017 | Elegir y descargar el municipio en la app | Aceptada |
| 0018 | Pantalla "Acerca de": licencias, avisos legales y privacidad | Aceptada |
| 0019 | Guía sin conexión: temas, fuentes y formato | Aceptada (aviso del 112 y fuentes en pantalla sustituidos por la 0024) |
| 0020 | Primera versión de la malla Bluetooth: chat público compatible con BitChat | Aceptada |
| 0021 | Librería criptográfica de la malla | Aceptada |
| 0022 | Wikipedia sin conexión dentro de la app | Aceptada (paquetes opcionales de Kiwix sustituidos por la 0023) |
| 0023 | Solo la Wikipedia esencial: fuera los paquetes de Kiwix | Aceptada |
| 0024 | Diseño visual: una herramienta sobria y legible | Aceptada |
| 0026 | Consejos de batería sin fuente oficial | Aceptada |
| 0027 | La tabla IDN de OkHttp, fuera de la optimización de R8 | Aceptada |
| 0028 | Publicación de la app: firma, versiones y canales | Aceptada |
| 0029 | Idiomas de la app: castellano y euskera | Aceptada |
| 0030 | Diseño: Rice en modo oscuro y Diorama en modo claro | Propuesta |

## Próximas decisiones (pendientes de investigar)

Ninguna por ahora.
