# Política de privacidad de Kit Apagón

Versión del 29 de noviembre de 2026.

## Quién publica la app

Kit Apagón es una app libre y gratuita para prepararse ante un apagón. La publican los autores del proyecto Kit Apagón.

- Correo de contacto: kitapagon.app@gmail.com
- Código fuente: https://github.com/LifeOfAitor/kit-apagon

## En resumen

- La app no tiene cuentas, ni publicidad, ni analítica, ni rastreo.
- La app no envía datos personales a nadie: ni a sus autores ni a terceros.
- Lo que la app guarda se queda en tu móvil.
- La app no sustituye al 112 ni a los avisos oficiales.

## Qué guarda la app en tu móvil

- Los mapas y los lugares de los municipios que descargas.
- Qué municipio muestra el mapa.

Todo esto se borra cuando borras un municipio desde Mis municipios, cuando borras los datos de la app o cuando la desinstalas. La app no hace copias de seguridad en la nube.

## Qué sale de tu móvil

La app solo se conecta a internet cuando tú lo pides: al elegir un municipio, al descargar su mapa y al buscar actualizaciones. Entonces descarga los archivos de GitHub, el servicio de la empresa GitHub, Inc., con sede en Estados Unidos, donde se publican los mapas.

Como en cualquier descarga de internet, GitHub ve la dirección IP de tu móvil y qué archivo se pide. La app no envía nada más: ni tu nombre, ni tu ubicación, ni identificadores del móvil. GitHub trata esos datos según su propia declaración de privacidad: https://docs.github.com/es/site-policy/privacy-policies/github-general-privacy-statement

El mapa no se conecta a internet: funciona solo con los archivos descargados.

El botón Llamar al 112 abre la app de teléfono con el número escrito. La llamada la haces tú; Kit Apagón no llama ni ve la llamada.

## Permisos que usa la app

Ninguno de estos permisos da acceso a tus contactos, fotos, ubicación, micrófono ni cámara. La app no pide permiso para mostrar notificaciones.

- Acceso a internet: para descargar la lista de municipios y los mapas. Lo piden la app y la librería del mapa, MapLibre. Android no permite quitarlo app por app, pero algunos sistemas, como LineageOS o crDroid, sí: en los ajustes de la app, en Datos móviles y Wi-Fi.
- Ver el estado de la red: para esperar a tener conexión antes de descargar y para avisarte si el móvil tiene bloqueada la red para la app. Lo piden la app y WorkManager, la librería de Android que hace las descargas en segundo plano.
- Servicio en primer plano para sincronizar datos: hasta Android 11, una descarga en segundo plano se muestra con una notificación que te deja cancelarla.
- Mantener el móvil activo: lo pide WorkManager para que una descarga en segundo plano no se corte al apagar la pantalla. Solo actúa mientras se descarga un mapa.
- Ejecutarse al encender el móvil: lo pide WorkManager para retomar una descarga que estaba pendiente cuando se apagó el móvil. Si no hay descargas pendientes, no hace nada.

Las descargas en segundo plano solo empiezan cuando eliges un municipio o pides actualizarlo, y puedes cancelarlas desde la app.

## Tus derechos

Como la app no recoge datos personales, sus autores no tienen datos tuyos que consultar, corregir o borrar. Para los datos que GitHub ve al descargar, puedes dirigirte a GitHub. Si crees que no se respetan tus derechos, puedes reclamar ante la Agencia Española de Protección de Datos: https://www.aepd.es

## Cambios en esta política

Si la app cambia lo que hace con los datos, esta política se actualizará antes, con una fecha nueva. La mensajería por Bluetooth, cuando llegue, tendrá aquí su propio apartado antes de publicarse.
