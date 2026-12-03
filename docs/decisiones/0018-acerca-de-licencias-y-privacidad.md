# 0018. Pantalla "Acerca de": licencias, avisos legales y privacidad

Fecha: 2026-11-29. Estado: Aceptada.

## Contexto

La app distribuye componentes cuyas licencias obligan a mostrar sus avisos, su propia licencia
(GPL-3.0-or-later, decisión 0001) pide mostrar avisos legales en la interfaz, y no tiene política de
privacidad. La investigación 12 comparó cómo generar la lista de licencias, repasó qué avisos son
obligatorios y qué debe decir la política según el RGPD, la AEPD y Google Play.

El propietario decidió el 2026-11-29 que todo vaya en una pantalla "Acerca de", accesible desde una
esquina de la pantalla de inicio, sin pantalla de ajustes por ahora, y que la política se publique también
en el repositorio. Figurará él como autor, con un correo propio del proyecto. Aprobó esta decisión el mismo
día.

## Alternativas consideradas

1. **Lista de licencias:** mantenerla a mano, generarla con AboutLibraries o generarla con Licensee.
2. **Política de privacidad:** solo en el repositorio, solo en la app, o un único texto que se copia a la
   app al compilar.

## Decisión

1. **Pantalla "Acerca de"**, a un toque desde la esquina superior de la pantalla de inicio. Muestra el
   nombre y la versión de la app, el aviso legal de la GPL (copyright, sin garantía, se puede
   redistribuir bajo la GPL-3.0-or-later y dónde está el código) y cuatro apartados, cada uno a un toque
   más:
   - **Privacidad**, de modo que la política queda a dos toques del inicio, como recomienda la AEPD;
   - **Licencia de la app**, con el texto completo de la GPL-3.0;
   - **Fuentes de los datos**: OpenStreetMap y Protomaps (ODbL 1.0), el INE (CC BY 4.0) y, desde la decisión 0022,
     la Wikipedia (CC BY-SA 4.0);
   - **Licencias de terceros**.
2. **Lista de terceros generada al compilar con Licensee 1.14.1**, solo como herramienta de compilación:
   - la compilación falla si aparece una licencia que no sea Apache-2.0, MIT, BSD-2-Clause o
     BSD-3-Clause; ampliar la lista es una decisión del propietario;
   - el informe se copia a la app como `asset` y la pantalla lo lee, sin librerías nuevas dentro de la
     app;
   - un archivo revisado a mano completa lo que los metadatos no traen o traen mal: las correcciones de
     licencia (MapLibre Java es MIT, no Apache-2.0), los avisos de copyright de los componentes BSD y MIT,
     y los recursos que no son librerías (estilos, fuentes e iconos);
   - la app lleva el texto de cada licencia que aparece, y un test comprueba que no falta ninguno;
   - si Licensee deja de funcionar con Gradle 11, se cambia a AboutLibraries, que se probó y produce los
     mismos datos.
3. **Política de privacidad** en castellano claro, con un único texto en `docs/privacidad.md` que se copia a
   la app al compilar, como la clave pública del índice (decisión 0017). Dice:
   - quién publica la app y cómo contactar;
   - que la app no tiene cuentas, ni rastreo, ni publicidad, ni analítica, ni envía informes de errores a
     terceros, y que lo que guarda se queda en el móvil;
   - que al descargar la lista de municipios y los mapas, GitHub ve la dirección IP del móvil, con enlace a
     su declaración de privacidad;
   - cada permiso de la app, quién lo pide, para qué, si actúa en segundo plano y cómo revocarlo;
   - la fecha de la versión; cuando llegue la mensajería por Bluetooth, la política se actualizará antes de
     publicarla.
4. **Permiso del Wi-Fi:** se quita `ACCESS_WIFI_STATE`, que añade MapLibre para los mapas en línea, igual
   que los de ubicación (decisión 0010), comprobando que el mapa sigue funcionando.
5. **Contacto y titular:** el correo del proyecto es kitapagon.app@gmail.com, creado por el propietario el
   2026-11-29. El aviso de copyright dice "los autores de Kit Apagón", que no expone datos personales y se
   puede cambiar en una línea si el propietario lo prefiere.

## Consecuencias

- Se cumplen los avisos que exigen las licencias de lo que se distribuye, y la lista no puede quedar
  incompleta ni incluir una licencia no permitida sin que la compilación lo detecte.
- Una herramienta de compilación nueva, Licensee, que se registra en `docs/licencias-de-terceros.md`. Lleva
  un año sin versiones nuevas y usa una función que desaparecerá en Gradle 11: hay que vigilarlo.
- La app crece unos 100 kB por el informe y los textos de las licencias, sobre todo por el de la GPL.
- La política sirve también para Google Play si algún día se publica allí, enlazando el archivo del
  repositorio.
