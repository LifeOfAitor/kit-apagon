# Datos de Kit Apagón

Paquetes municipales de la app [Kit Apagón](https://github.com/LifeOfAitor/kit-apagon): el mapa y los
lugares útiles de cada municipio de España, para usarlos sin conexión durante un apagón, y la Wikipedia
esencial. Se generan y se publican solos cada mes con el flujo `.github/workflows/publicar.yml`.

El flujo se ejecuta los días 2 a 8 de cada mes. Geofabrik, de donde salen los datos de OpenStreetMap,
rechaza a veces a los ejecutores de GitHub; cada día es otro ejecutor, y en cuanto un día publica, los
siguientes terminan sin hacer nada. Un aviso de fallo uno de esos días no requiere hacer nada si el día
siguiente funciona. Si fallan los siete, ese mes no se publica y los móviles siguen con la versión
anterior, que sigue siendo válida.

## Cómo los usa la app

1. Descarga la lista de municipios, `municipios.json.gz`, y su firma, `municipios.json.gz.sig`, de la
   última publicación:
   `https://github.com/LifeOfAitor/kit-apagon-datos/releases/latest/download/municipios.json.gz`.
2. Comprueba la firma con la clave pública que lleva dentro. Si no es válida, no usa la lista.
3. Cuando la persona elige su municipio, descarga los detalles de su provincia,
   `provincia-ES-NN.json.gz`, y comprueba su tamaño y su huella SHA-256 con los que da la lista.
4. Descarga solo los archivos de su municipio, con una petición parcial al tar de su provincia, y
   comprueba su tamaño y su huella SHA-256 antes de instalarlos.

## Publicaciones

- Una por mes con el índice, con la fecha de los datos como nombre (por ejemplo, `2026-12-02`): la lista
  firmada de municipios y los detalles de cada provincia. Es la versión vigente y lleva el informe de
  la comparación con la relación oficial de municipios del INE.
- En esa misma publicación, la Wikipedia esencial (`wikipedia-esencial-AAAA-MM-DD.zim`): unos 200 artículos
  de la Wikipedia en español elegidos para una emergencia, sin imágenes. La lista firmada da su tamaño, su
  huella SHA-256, su fecha y su número de artículos, y también los paquetes opcionales de Kiwix con su
  dirección, su tamaño y su huella; esos archivos están en Kiwix, no aquí.
- Si un mes no se puede generar la Wikipedia esencial (la Wikipedia no responde, tarda más de 30 minutos o
  le falta algún artículo), se vuelve a publicar la del mes anterior, comprobada con la firma de su índice,
  y los mapas se publican igual. Lo mismo con los paquetes de Kiwix si su catálogo no responde. Las notas
  de cada publicación dicen qué pasó.
- Una por provincia y mes con su tar (por ejemplo, `2026-12-02-ES-20`). Se marcan como preliminares a
  propósito, para que GitHub nunca las tome por la versión vigente.
- Se conservan las dos últimas versiones, para que un móvil que leyó el índice anterior pueda terminar
  su descarga.
- Cada Wikipedia esencial nueva se guarda además en una publicación propia que nunca se borra (por ejemplo,
  `wikipedia-esencial-2026-12-03`), también preliminar. La app lleva dentro una de ellas y fija su
  dirección y su huella, así que tiene que seguir existiendo cuando la versión mensual se borre.

Quien quiera los datos sin la app puede descargar el tar de su provincia y extraerlo con `tar -xf`.

## Licencias

- Mapas y lugares: © colaboradores de OpenStreetMap y Protomaps, con licencia
  [ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/). Cualquiera puede rehacerlos con el
  generador público de Kit Apagón.
- Relación de municipios usada en el informe: elaboración propia con datos extraídos del sitio web del
  INE (www.ine.es), con licencia CC BY 4.0.
- Wikipedia esencial: artículos de la Wikipedia en español, de sus autores, con licencia
  [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/deed.es). Cada artículo lleva su
  atribución. Se genera con mwoffliner, de Kiwix, que pide a la Wikipedia el correo del proyecto como
  contacto.

## Privacidad

GitHub ve la dirección IP de quien descarga los archivos y qué archivo pide. La app no envía nada más.

## Mantenimiento

- El flujo usa el generador de `LifeOfAitor/kit-apagon` en el commit fijado en `GENERATOR_COMMIT`. Para
  actualizarlo, se cambia ese valor por el commit nuevo de `main`, una vez fusionado allí.
- La clave privada del índice está en el secreto `KIT_APAGON_INDEX_SIGNING_KEY`. Si se pierde o se
  filtra, hay que crear una nueva y publicar una versión de la app con su clave pública.
- Para probar sin que los móviles lo vean: Actions, "Publicar los paquetes", "Run workflow", con unas
  pocas provincias y sin marcar "Publicar el índice". El índice queda en una publicación en borrador.
