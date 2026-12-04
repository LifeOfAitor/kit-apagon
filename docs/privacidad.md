# Política de privacidad de Kit Apagón

Versión del 4 de diciembre de 2026.

## Quién publica la app

Kit Apagón es una app libre y gratuita para prepararse ante un apagón. La publican los autores del proyecto Kit Apagón.

- Correo de contacto: kitapagon.app@gmail.com
- Código fuente: https://github.com/LifeOfAitor/kit-apagon

## En resumen

- La app no tiene cuentas, ni publicidad, ni analítica, ni rastreo.
- La app no envía datos personales a nadie: ni a sus autores ni a terceros.
- Si enciendes Mensajes cerca, lo que escribes ahí y tu apodo llegan por Bluetooth a los móviles cercanos, y cualquiera cerca puede leerlos.
- Lo que la app guarda se queda en tu móvil.
- La app no sustituye al 112 ni a los avisos oficiales.

## Qué guarda la app en tu móvil

- Los mapas y los lugares de los municipios que descargas.
- Qué municipio muestra el mapa.
- Los paquetes de la Wikipedia que descargas, en la memoria del móvil o en la tarjeta SD que elijas.
- La Wikipedia esencial más reciente, si la actualizas desde Actualizaciones. Se sustituye por la siguiente que descargues, y se borra sola si una versión nueva de la app trae una igual o más reciente.

Todo esto se borra cuando borras un municipio desde Mis municipios o un paquete desde Más Wikipedia para descargar, cuando borras los datos de la app o cuando la desinstalas. La app no hace copias de seguridad en la nube.

De Mensajes cerca no se guarda nada en el móvil: ni el apodo, ni las claves, ni los mensajes. Todo vive en la memoria mientras está encendido y se olvida al apagarlo o al cerrarse la app.

## Qué sale de tu móvil

La app solo se conecta a internet cuando tú lo pides: al elegir un municipio, al descargar su mapa, al buscar actualizaciones y al descargar un paquete de la Wikipedia. Los mapas, la lista de paquetes y las actualizaciones de la Wikipedia esencial se descargan de GitHub, el servicio de la empresa GitHub, Inc., con sede en Estados Unidos, donde se publican.

Como en cualquier descarga de internet, GitHub ve la dirección IP de tu móvil y qué archivo se pide. La app no envía nada más: ni tu nombre, ni tu ubicación, ni identificadores del móvil. GitHub trata esos datos según su propia declaración de privacidad: https://docs.github.com/es/site-policy/privacy-policies/github-general-privacy-statement

Los paquetes de la Wikipedia se descargan de Kiwix, de la Asociación Kiwix, con sede en Suiza, y de las réplicas a las que Kiwix envía cada descarga, que llevan otras organizaciones. Ven la dirección IP de tu móvil y qué archivo se pide, como GitHub. Kiwix explica cómo trata esos datos en su política de privacidad: https://kiwix.org/en/privacy-policy/

El mapa y la Wikipedia no se conectan a internet: funcionan solo con los archivos que ya tienes.

El botón Llamar al 112 abre la app de teléfono con el número escrito. La llamada la haces tú; Kit Apagón no llama ni ve la llamada.

## Mensajes cerca

Mensajes cerca está apagado hasta que tú lo enciendes. Mientras está encendido, tu móvil envía por Bluetooth a los móviles cercanos, también a los que usan la app BitChat, y estos lo reenvían a otros:

- tu apodo, el que tú elijas;
- dos claves públicas que identifican tu móvil mientras está encendido; se crean nuevas cada vez que lo enciendes, para que nadie pueda seguirte de un día para otro;
- los mensajes que escribes;
- los mensajes de otros móviles que tu móvil reenvía.

Todo eso es público: cualquiera que esté cerca con un móvil puede leerlo, y cualquiera puede ponerse cualquier apodo. No escribas datos personales. Nada de esto pasa por internet ni llega a los autores de Kit Apagón.

## Permisos que usa la app

Ninguno de estos permisos da acceso a tus contactos, fotos, micrófono ni cámara, y la app nunca lee tu ubicación.

- Acceso a internet: para descargar la lista de municipios y los mapas. Lo piden la app y la librería del mapa, MapLibre. Android no permite quitarlo app por app, pero algunos sistemas, como LineageOS o crDroid, sí: en los ajustes de la app, en Datos móviles y Wi-Fi.
- Ver el estado de la red: para esperar a tener conexión antes de descargar y para avisarte si el móvil tiene bloqueada la red para la app. Lo piden la app y WorkManager, la librería de Android que hace las descargas en segundo plano.
- Servicio en primer plano para sincronizar datos: hasta Android 11, la descarga de un mapa o de la Wikipedia esencial en segundo plano se muestra con una notificación que te deja cancelarla. La de un paquete de la Wikipedia, que puede durar horas, se muestra así en todas las versiones mientras el sistema lo permite.
- Mantener el móvil activo: lo pide WorkManager para que una descarga en segundo plano no se corte al apagar la pantalla. Solo actúa mientras se descarga un mapa, la Wikipedia esencial o un paquete de la Wikipedia.
- Ejecutarse al encender el móvil: lo pide WorkManager para retomar una descarga que estaba pendiente cuando se apagó el móvil. Si no hay descargas pendientes, no hace nada.
- Dispositivos cercanos (desde Android 12): para que Mensajes cerca busque, se anuncie y se conecte por Bluetooth. La app declara que no lo usa para saber dónde estás. Se pide al encender Mensajes cerca.
- Bluetooth y ubicación (hasta Android 11): en esas versiones, Android exige el permiso de ubicación para buscar móviles por Bluetooth. La app no lee la ubicación. Se pide al encender Mensajes cerca. En Android 10 y 11 la app no pide la ubicación "todo el tiempo", así que solo busca móviles cercanos con la app abierta.
- Servicio en primer plano de dispositivo conectado: mantiene Mensajes cerca funcionando con la pantalla apagada y muestra una notificación para apagarlo. Solo funciona mientras está encendido.
- Mostrar notificaciones (desde Android 13): solo para esa notificación. Si no lo das, Mensajes cerca funciona igual y lo apagas desde la app.

Puedes quitar cualquiera de estos permisos en los ajustes de la app; Mensajes cerca dejará de funcionar hasta que vuelvas a darlo.

Las descargas en segundo plano solo empiezan cuando eliges un municipio, pides actualizarlo o actualizar la Wikipedia esencial, o descargas un paquete de la Wikipedia, y puedes cancelarlas desde la app. Los paquetes de la Wikipedia solo se descargan con Wi-Fi, salvo que marques que se usen también los datos móviles.

## Tus derechos

Como la app no recoge datos personales, sus autores no tienen datos tuyos que consultar, corregir o borrar. Para los datos que GitHub o Kiwix ven al descargar, puedes dirigirte a ellos. Si crees que no se respetan tus derechos, puedes reclamar ante la Agencia Española de Protección de Datos: https://www.aepd.es

## Cambios en esta política

Si la app cambia lo que hace con los datos, esta política se actualizará antes, con una fecha nueva.
