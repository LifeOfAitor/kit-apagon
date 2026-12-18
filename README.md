<p align="center">
  <img src="docs/imagenes/icono.svg" alt="Icono de Kit Apagón: un faro con dos haces de luz ámbar sobre fondo azul noche" width="112">
</p>

<h1 align="center">Kit Apagón</h1>

<p align="center">
  <strong>Castellano</strong> · <a href="README.eu.md">Euskara</a>
</p>

<p align="center">
  <strong>Para cuando no hay luz ni red.</strong><br>
  App Android que funciona sin conexión: guía con fuentes oficiales, mapa de tu municipio,
  mensajes por Bluetooth entre móviles cercanos y una Wikipedia esencial.
</p>

<p align="center">
  <a href="https://github.com/LifeOfAitor/kit-apagon/actions/workflows/comprobaciones.yml"><img src="https://img.shields.io/github/actions/workflow/status/LifeOfAitor/kit-apagon/comprobaciones.yml?branch=main&style=for-the-badge&logo=githubactions&logoColor=white&label=comprobaciones&labelColor=0B2E4F" alt="Estado de las comprobaciones en main"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-F5BD52?style=for-the-badge&logo=android&logoColor=white&labelColor=0B2E4F" alt="Android 8.0 o superior">
  <img src="https://img.shields.io/badge/rastreo-ninguno-F5BD52?style=for-the-badge&labelColor=0B2E4F" alt="Sin rastreo">
  <a href="LICENSE"><img src="https://img.shields.io/badge/licencia-GPL--3.0--or--later-F5BD52?style=for-the-badge&labelColor=0B2E4F" alt="Licencia GPL-3.0-or-later"></a>
</p>

<p align="center">
  <a href="#qué-es">qué es</a> ·
  <a href="#capturas">capturas</a> ·
  <a href="#funciones">funciones</a> ·
  <a href="#instalar">instalar</a> ·
  <a href="#principios">principios</a> ·
  <a href="#estado">estado</a> ·
  <a href="#documentación">documentación</a> ·
  <a href="#colaborar">colaborar</a>
</p>

<p align="center">
  <img src="docs/imagenes/mapa.gif" alt="Recorrido por el mapa de Hondarribia: se abre el mapa con los lugares útiles, se acerca y se desplaza, se pasa a la lista, se filtran los centros sanitarios y se abre la ficha de un centro de salud con su dirección, su horario y el botón para llamar" width="300">
</p>

> [!NOTE]
> Kit Apagón está en desarrollo constante. Las capturas y el GIF son de diciembre de 2026, con los datos de
> Hondarribia e Irun como ejemplo, y puede que ya no coincidan del todo con la versión actual de `main`.

> [!IMPORTANT]
> La app no sustituye al 112 ni a los avisos oficiales. Si tu vida o la de otra persona corre peligro, llama al 112.

---

## Qué es

Cuando se va la luz durante horas, el móvil puede quedarse sin cobertura ni internet justo cuando más falta
hace saber qué hacer, dónde está el centro de salud o cómo están los vecinos.

Kit Apagón guarda en el móvil, antes de que haga falta, lo esencial para esas horas:

- **Qué hacer**, con recomendaciones de los organismos oficiales y la fuente de cada una.
- **Dónde está lo útil** de tu municipio: centros sanitarios, farmacias, desfibriladores, fuentes de agua
  potable y más, en un mapa que funciona sin red.
- **Cómo hablar con quien tienes cerca**, por Bluetooth y sin cobertura.
- **Dónde consultar**, con unos 200 artículos de la Wikipedia en español elegidos para una emergencia.

Una vez instalada la app y descargado el paquete de tu municipio, todo funciona sin conexión.

La app está en castellano y en euskera, y sigue el idioma del móvil. Desde Android 13 también se puede elegir el idioma
solo para ella, en los ajustes del sistema. Los artículos de la Wikipedia están en castellano.

## Capturas

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/imagenes/portada.png" alt="Pantalla de inicio con el aviso del 112, el botón para llamar y el acceso a cada función" width="240"><br>
      <sub><b>Inicio.</b> El aviso del 112 siempre a la vista.</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/imagenes/guia-tema.png" alt="Tema Durante el apagón de la guía, con sus recomendaciones y el botón para ver sus tres fuentes" width="240"><br>
      <sub><b>Guía.</b> Cada recomendación con su fuente oficial.</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/imagenes/mapa-ficha.png" alt="Mapa con la ficha de un centro de salud: dirección, horario y botón para llamar" width="240"><br>
      <sub><b>Mapa.</b> Ficha de cada lugar, sin conexión.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/imagenes/lista.png" alt="Lista de los lugares del municipio con filtros por tipo: centros sanitarios y desfibriladores" width="240"><br>
      <sub><b>Lista.</b> Los mismos lugares, filtrados por tipo.</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/imagenes/elegir-municipio.png" alt="Confirmación antes de descargar el paquete de Irun, con su tamaño y el aviso de que GitHub verá la dirección IP" width="240"><br>
      <sub><b>Descarga.</b> El tamaño y lo que ve el servidor, antes de descargar.</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/imagenes/actualizaciones.png" alt="Pantalla de actualizaciones con la fecha de los datos del municipio y de la Wikipedia esencial" width="240"><br>
      <sub><b>Actualizaciones.</b> Solo cuando tú lo pides.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/imagenes/mensajes.png" alt="Pantalla de Mensajes cerca antes de encenderlo, con lo que conviene saber y el apodo" width="240"><br>
      <sub><b>Mensajes cerca.</b> Chat por Bluetooth, apagado por defecto.</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/imagenes/wikipedia.png" alt="Inicio de la Wikipedia esencial con el buscador y los temas" width="240"><br>
      <sub><b>Wikipedia esencial.</b> Dentro de la app, sin otras apps.</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/imagenes/bateria.png" alt="Consejos para ahorrar batería, con el aviso de que no vienen de una fuente oficial" width="240"><br>
      <sub><b>Ahorrar batería.</b> Consejos de sentido común, avisado.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/imagenes/portada-claro.png" alt="Pantalla de inicio en modo claro, con el fondo de color papel y el aviso del 112 en rojo" width="240"><br>
      <sub><b>Modo claro.</b> La app sigue el modo del móvil.</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/imagenes/guia-tema-claro.png" alt="Tema Durante el apagón de la guía, en modo claro" width="240"><br>
      <sub><b>Guía en modo claro.</b> Se lee mejor al sol.</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/imagenes/mapa-ficha-claro.png" alt="Mapa en modo claro con la ficha de un centro de salud" width="240"><br>
      <sub><b>Mapa en modo claro.</b> Con los mismos marcadores.</sub>
    </td>
  </tr>
</table>

<p align="center">
  <sub>Mapa y lugares de las capturas y del GIF: © <a href="https://www.openstreetmap.org/copyright">colaboradores de OpenStreetMap</a> (ODbL) · Protomaps.</sub>
</p>

## Funciones

### Guía para un apagón

Seis temas: antes del apagón, durante el apagón, luz y calor sin riesgos, la nevera y el congelador, cuándo
llamar al 112 y cuando vuelve la luz. Cada línea viene de una fuente oficial revisada, y la app enseña las
fuentes de cada tema. Los textos están en [docs/guia](docs/guia/) y sus fuentes en [docs/FUENTES.md](docs/FUENTES.md).

### Mapa sin conexión

Un paquete por municipio, para toda España, con el mapa y los lugares útiles sacados de OpenStreetMap:
centros sanitarios, farmacias, desfibriladores, fuentes de agua potable, puntos de encuentro, policía y
bomberos. Cada lugar tiene su ficha, con la dirección, el horario y el teléfono cuando se conocen. Los
paquetes se generan cada mes, van firmados y la app muestra siempre la fecha de sus datos.

### Mensajes cerca

Chat público con los móviles de alrededor por Bluetooth, compatible con el protocolo de
[BitChat](https://github.com/permissionlesstech/bitchat) en su parte sin internet. Está apagado por defecto,
cada vez que se enciende usa una identidad nueva y los mensajes solo viven en la memoria del móvil.

### Wikipedia esencial

Unos 200 artículos de la Wikipedia en español, sin imágenes, sobre primeros auxilios, frío y calor,
enfermedades que se agravan sin electricidad y otros temas útiles en una emergencia. Se leen dentro de la
app, con un lector propio, y se buscan por su título. Siempre aparece marcada como fuente no oficial. La lista
de artículos está en [docs/wikipedia-esencial.md](docs/wikipedia-esencial.md).

### Ahorrar batería

Consejos de sentido común para que el móvil aguante más, en su propia pantalla y con un aviso que dice
que no vienen de una fuente oficial.

### Actualizaciones

La app nunca se actualiza sola. Desde "Actualizaciones" buscas datos más recientes de tus municipios y de la
Wikipedia esencial cuando tú quieres. La app solo usa internet para eso y para descargar tus municipios.

## Instalar

**Todavía no hay una versión publicada.** Quien quiera probar la app ya puede compilarla, como explica
[CONTRIBUTING.md](CONTRIBUTING.md). Cuando salga la primera, se instalará así, en un móvil con Android 8.0 o
superior:

1. En la página de [versiones](https://github.com/LifeOfAitor/kit-apagon/releases), descarga el APK (el archivo que
   instala la app):
   - `arm64-v8a`, para casi todos los móviles actuales;
   - `armeabi-v7a`, para los antiguos de 32 bits, si el anterior no se instala.
2. Abre el archivo. Android pedirá permiso para instalar apps desde el navegador o el gestor de archivos. Puedes
   quitarlo después.
3. Abre la app con conexión y descarga tu municipio. Desde ese momento ya funciona sin red.

Durante 2027, Google empezará a pedir pasos adicionales para instalar apps de desarrolladores sin registrar. Esta
sección los explicará si afectan a Kit Apagón.

### Comprobar que el APK es auténtico

Es opcional y se hace en un ordenador. Cada versión incluirá un archivo `SHA256SUMS`. Con él en la misma carpeta que
el APK, esta orden comprueba en Linux que la descarga está completa (en macOS, con `shasum -a 256` en lugar de
`sha256sum`):

```bash
sha256sum --check --ignore-missing SHA256SUMS
```

Para comprobar quién lo firmó, `apksigner`, de las herramientas de Android, muestra la huella SHA-256 del
certificado. Debe ser la misma que la de `app/certificado-de-firma.sha256`, un archivo que se añadirá a este
repositorio antes de la primera versión:

```bash
apksigner verify --print-certs kit-apagon-X.Y.Z-arm64-v8a.apk
```

## Principios

- **Sin conexión primero.** La red solo sirve para descargar o actualizar los datos.
- **Privacidad total.** Sin cuentas, sin publicidad, sin analítica y sin rastreo. Lo que guardas se queda en
  tu móvil. Lo esencial no depende de los servicios de Google Play. Detalles en la
  [política de privacidad](docs/privacidad.md).
- **Móviles modestos.** El móvil de referencia es un Android de gama baja con 2 GB de RAM y la batería a la
  mitad. Funciona desde Android 8.0.
- **Información con fuente.** La guía cita la fuente oficial de cada línea, y lo que no es oficial se avisa.
- **Libre y gratuita.** Código abierto con licencia GPL-3.0-or-later, sin coste y con datos abiertos.

## Estado

En desarrollo. Todavía no hay una versión publicada: de momento se compila desde el código, como explica
[CONTRIBUTING.md](CONTRIBUTING.md). Cada cambio pasa por pruebas automáticas, y las pruebas en móviles
reales se anotan en [docs/mediciones.md](docs/mediciones.md).

## Datos y proyectos en los que se apoya

Kit Apagón existe gracias a datos y proyectos abiertos: [OpenStreetMap](https://www.openstreetmap.org/copyright)
para los lugares y el mapa, [Protomaps](https://protomaps.com) y [MapLibre](https://maplibre.org) para
dibujarlo, la [Wikipedia](https://es.wikipedia.org) en español, el protocolo de BitChat para los mensajes y la
relación de municipios del [INE](https://www.ine.es). La lista completa, con cada licencia y cómo se cumple,
está en [docs/licencias-de-terceros.md](docs/licencias-de-terceros.md).

## Documentación

- [Normas del proyecto](CLAUDE.md)
- [Decisiones técnicas](docs/decisiones/README.md)
- [Investigación](docs/investigacion/)
- [Fuentes de los contenidos de seguridad](docs/FUENTES.md)
- [Política de privacidad](docs/privacidad.md)
- [Licencias de terceros](docs/licencias-de-terceros.md)
- [Mediciones en dispositivos reales](docs/mediciones.md)

## Colaborar

Cómo compilar, comprobar y proponer cambios: [CONTRIBUTING.md](CONTRIBUTING.md).

## Licencia

GPL-3.0-or-later. Ver [LICENSE](LICENSE) y la [decisión 0001](docs/decisiones/0001-licencia-gpl-3.md).
