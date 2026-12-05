# Wikipedia esencial

Estado: aprobada por el propietario el 2026-12-02 (decisión 0022).

## Para qué sirve

Es un paquete pequeño de artículos de la Wikipedia en español que todo el mundo recibe con su municipio, sin
tener que pedirlo (decisión 0022). Complementa la guía, no la sustituye: la guía da las instrucciones oficiales,
y la Wikipedia esencial explica conceptos que ayudan a entenderlas o a afrontar lo que la guía no cubre. El resto
de la Wikipedia se descarga aparte, por temas.

## Criterio

Un artículo entra si cumple las tres cosas:

1. **Ayuda en un apagón largo o en una emergencia probable en España:** salud y primeros auxilios, agua y
   alimentos, electricidad, calor y fuego, comunicaciones, cómo se organizan las emergencias, riesgos naturales
   y tecnológicos, orientación, y las personas que necesitan más ayuda.
2. **Es un artículo de contenido:** no una página de desambiguación ni una lista.
3. **Explica un concepto o un hecho:** no la vida de una persona ni una marca.

Quedan fuera los artículos muy largos que aportan poco en una emergencia, como «Pan» o «Energía solar
fotovoltaica» (lo útil de este está en «Panel fotovoltaico»).

## Lo que hay que saber

- **No es una fuente oficial.** La app lo dirá en la pantalla de la Wikipedia y en cada artículo, y la mantiene
  separada de la guía (principio 9).
- **Los artículos de salud no son indicaciones médicas.** Explican qué es una enfermedad, un tratamiento o un
  medicamento. En una urgencia, el 112.
- **Cada mes se genera con el texto que tenga la Wikipedia ese día.** La Wikipedia corrige el vandalismo deprisa,
  pero un artículo puede tener un error justo el día en que se genera. Al preparar esta lista, el primer párrafo
  de «Bebé» estaba vandalizado, y por eso no está. Nadie revisa a mano los artículos antes de cada publicación:
  si se detecta un error, se corrige en la Wikipedia y llega al mes siguiente.
- **Tamaño estimado: entre 4 y 9 MB sin imágenes.** Los 199 artículos de la primera versión sumaban 6,3 MB de wikitexto; «Hipotermia»
  pasa de 14,5 KB de wikitexto a 50,7 KB de HTML en el archivo de Kiwix, y el HTML se comprime con zstd. Se
  medirá con el primer archivo generado; si pasa de 20 MB, se revisa la lista.

## Cómo se ha comprobado

El 2026-12-02, contra la Wikipedia en español (API de MediaWiki, con el correo del proyecto como contacto):

- todos los títulos existen y ninguno es una página de desambiguación;
- son los títulos definitivos, con las redirecciones ya resueltas, y no hay dos que lleven al mismo artículo;
- en los títulos que podían ser otra cosa (por ejemplo «Duelo», que es también un combate), se ha leído la
  primera frase para confirmar el significado.

## Revisión

La propone el proyecto y la aprueba el propietario; esta versión la aprobó el 2026-12-02. Conviene que la revise
también el ayuntamiento, como los textos de la guía. Para añadir o quitar un artículo se cambia esta lista y se
vuelve a comprobar de la misma forma.

Cambios aprobados después:

- 2026-12-05: se quita «Insolación». Trata de la energía del sol que llega a la superficie de la Tierra, con decenas
  de fórmulas, y no del daño del sol en el cuerpo, que ya explican «Golpe de calor» y «Quemadura solar». Lo vio el
  propietario al leerlo en la app.
- 2026-12-05: se cambia «Nevada», que es el estado de Estados Unidos, por «Nieve», el artículo al que lleva
  «Nevada (precipitación)». Salió al leer la primera frase de los 199 artículos en el archivo publicado, no solo la
  de los títulos que podían ser otra cosa. «Nieve» existe, no es una página de desambiguación ni una redirección
  (API de MediaWiki, con el correo del proyecto como contacto).
- 2026-12-05: se quita «Frecuencia modulada». Explica con decenas de fórmulas cómo se modula la señal, y lo útil
  en un apagón, cómo se escucha la radio, ya está en «Radio (receptor)» y «Radio (medio de comunicación)».

## Artículos (197)

### Primeros auxilios y urgencias (21)

- Primeros auxilios
- Reanimación cardiopulmonar
- Desfibrilador externo automático
- Maniobra de Heimlich
- Atragantamiento
- Posición lateral de seguridad
- Hemorragia
- Torniquete
- Herida
- Quemadura
- Fractura ósea
- Esguince
- Luxación
- Traumatismo craneoencefálico
- Conmoción cerebral
- Choque circulatorio
- Síncope
- Ahogamiento
- Choque eléctrico
- Botiquín
- Triaje

### Frío, calor y agua en el cuerpo (6)

- Hipotermia
- Congelamiento
- Golpe de calor
- Deshidratación
- Sales de rehidratación oral
- Quemadura solar

### Enfermedades que se agravan sin electricidad ni medicamentos (26)

- Diabetes mellitus
- Hipoglucemia
- Hiperglucemia
- Insulina
- Asma
- Inhalador
- Anafilaxia
- Adrenalina
- Infarto agudo de miocardio
- Accidente cerebrovascular
- Epilepsia
- Hipertensión arterial
- Enfermedad pulmonar obstructiva crónica
- Oxigenoterapia
- Concentrador de oxígeno
- Diálisis
- Fiebre
- Cefalea
- Diarrea
- Vómito
- Gastroenteritis
- Paracetamol
- Ibuprofeno
- Ácido acetilsalicílico
- Medicamento
- Fecha de caducidad

### Intoxicaciones e infecciones (15)

- Intoxicación
- Intoxicación por monóxido de carbono
- Monóxido de carbono
- Intoxicación alimentaria
- Botulismo
- Salmonelosis
- Cólera
- Leptospirosis
- Tétanos
- Antiséptico
- Iodopovidona
- Peróxido de hidrógeno
- Higiene de manos
- Higiene
- Infección

### Salud mental (6)

- Ansiedad
- Ataque de pánico
- Estrés
- Trastorno por estrés postraumático
- Primeros auxilios psicológicos
- Duelo (psicología)

### Agua (8)

- Agua potable
- Ebullición
- Cloración
- Hipoclorito de sodio
- Lejía
- Desinfección solar del agua
- Agua embotellada
- Sequía

### Alimentos (15)

- Conservación de los alimentos
- Cadena de frío
- Refrigerador
- Congelador
- Conserva
- Lata
- Leche en polvo
- Lactancia materna
- Desnutrición
- Salazón
- Congelación de alimentos
- Ahumado
- Legumbre
- Arroz
- Racionamiento

### Electricidad y apagones (18)

- Apagón eléctrico
- Apagón en la península ibérica de 2025
- Red eléctrica
- Electricidad
- Arranque autógeno
- Red Eléctrica de España
- Grupo electrógeno
- Sistema de alimentación ininterrumpida
- Batería (electricidad)
- Pila eléctrica
- Batería de ion de litio
- Power Bank
- Panel fotovoltaico
- Cortocircuito
- Linterna eléctrica
- Vela (iluminación)
- Lámpara de queroseno
- Ascensor

### Calor, cocina y fuego (17)

- Calefacción
- Estufa (calefacción)
- Brasero
- Chimenea
- Leña
- Gas licuado del petróleo
- Butano
- Hornillo
- Cocina solar
- Termo
- Fuego
- Incendio
- Extintor
- Fósforo (utensilio)
- Encendedor
- Manta isotérmica
- Saco de dormir

### Comunicaciones (13)

- Radio (medio de comunicación)
- Radio (receptor)
- Onda media
- Radioafición
- Banda ciudadana
- Walkie-talkie
- Teléfono móvil
- Telefonía móvil
- Servicio de mensajes cortos
- Teléfono satelital
- 112 (teléfono)
- EU-Alert
- Sistema de alerta temprana

### Organización ante emergencias en España (10)

- Dirección General de Protección Civil y Emergencias
- Protección civil
- Protección civil en España
- Unidad Militar de Emergencias
- Cruz Roja Española
- Bombero
- Medicina de emergencia
- Evacuación
- Mochila de emergencia
- Administración de desastres

### Riesgos naturales en España (19)

- Ola de calor
- Ola de frío
- Nieve
- Inundación
- Avenida (hidrología)
- Gota fría
- Inundaciones de la DANA de 2024 en España
- Tormenta
- Rayo
- Granizo
- Viento
- Terremoto
- Escala sismológica de magnitud de momento
- Tsunami
- Incendio forestal
- Deslizamiento de tierra
- Erupción volcánica
- Erupción volcánica de La Palma de 2021
- Temporal (meteorología)

### Riesgos tecnológicos (7)

- Accidente nuclear
- Yoduro de potasio
- Radiación ionizante
- Desastre químico
- Fuga de gas
- Explosión
- Contaminación atmosférica

### Orientación y supervivencia (10)

- Técnicas de supervivencia
- Orientación
- Brújula
- Mapa
- Coordenadas geográficas
- Estrella polar
- Punto cardinal
- Cuerda
- Saneamiento ambiental
- Letrina

### Personas que necesitan más ayuda (6)

- Tercera edad
- Discapacidad
- Silla de ruedas
- Embarazo humano
- Parto
- Animal de compañía
