# 0019. Guía sin conexión: temas, fuentes y formato

Fecha: 2026-11-29. Estado: Propuesta.

## Contexto

La decisión 0005 fijó una guía propia, corta y redactada a partir de fuentes oficiales. La investigación 13
revisó diez fuentes con sus avisos legales, encontró tres puntos en los que no coinciden y tres huecos sin
fuente oficial, y propone seis temas con cada frase ligada a su fuente.

Restricciones:

- cada contenido cita su fuente oficial en `docs/FUENTES.md` con fecha de revisión (principio 9);
- la app nunca sustituye al 112 y lo dice de forma visible;
- todo funciona sin red (principio 6);
- los textos no pueden desnaturalizar las fuentes ni dar a entender que los organismos respaldan la app.

## Alternativas consideradas

1. **Qué fuentes se aceptan:**
   - solo españolas y de la Unión Europea, dejando fuera los generadores;
   - además, una fuente oficial de otro país cuando ninguna española cubre un riesgo grave.
2. **Dónde van los textos:**
   - solo dentro de la app;
   - un único texto en el repositorio que se copia a la app al compilar, como la política de privacidad.
3. **Cómo se cita:**
   - una lista de fuentes general para toda la guía;
   - cada frase con su fuente, y la lista de fuentes al final de cada tema.

## Decisión

1. **Seis temas en la primera versión,** con los textos de la investigación 13:
   - Prepárate antes del apagón;
   - Durante el apagón;
   - Luz y calor sin riesgos;
   - La nevera y el congelador;
   - Cuándo llamar al 112;
   - Cuando vuelve la luz.
2. **Fuentes:**
   - primero las del Estado, después las de las comunidades autónomas y la Unión Europea;
   - una fuente oficial de otro país solo cuando ninguna española o europea cubre un riesgo grave. Hoy solo
     se usa en un caso: los generadores, con los CDC de Estados Unidos, porque el monóxido de carbono de un
     generador causó muertes en el apagón de 2025 y ninguna fuente española dice dónde ponerlo. La app indica
     que es una fuente de Estados Unidos. Se sustituye en cuanto aparezca una fuente española;
   - cuando dos fuentes no coinciden, manda la autoridad competente en ese tema: la AESAN para los alimentos.
3. **Huecos que se quedan fuera** hasta encontrar fuente oficial: los medicamentos de la nevera y la
   insulina, y el agua del grifo. El agua depende de cada municipio y encaja mejor en los datos de cada
   ayuntamiento (decisión 0007). La lista de temas dice que la guía todavía no los trata porque no hay una
   recomendación oficial, para que nadie crea que se han olvidado.
4. **Un único texto en `docs/guia/`,** un archivo por tema, que se copia a la app al compilar:
   - mismo formato sencillo que la política de privacidad, de tú y con una idea por línea;
   - el identificador de la fuente al final de cada línea, que la app no muestra dentro del texto;
   - `docs/guia/fuentes.json` con el organismo, el título, la fecha de la fuente, el enlace y la frase de
     atribución obligatoria de cada fuente;
   - al final de cada tema, la app muestra sus fuentes; si la fuente no tiene fecha, la fecha de consulta.
5. **Tests que impiden un texto sin fuente:**
   - cada línea de la guía tiene al menos una fuente;
   - cada fuente citada está en `fuentes.json`;
   - cada fuente de `fuentes.json` está "Revisada" en `docs/FUENTES.md`;
   - los tests de pantalla comprueban que el aviso del 112 y las atribuciones obligatorias se ven.
6. **En la app:**
   - un botón "Guía" en la pantalla de inicio, junto al del mapa;
   - una lista con los seis temas y una pantalla por tema;
   - en cada pantalla, el aviso del 112 con el botón de llamar que ya existe;
   - la fecha de la última revisión de los textos visible;
   - un módulo nuevo, `feature:guide`. El lector del formato sencillo pasa de la pantalla "Acerca de" a un
     módulo común, para que lo usen las dos.
7. **Revisión:**
   - cada seis meses, la próxima antes del 2027-05-29, o cuando cambie una fuente;
   - en cada revisión se buscan fuentes para los huecos y una fuente española para los generadores;
   - antes de la demostración se puede ofrecer al ayuntamiento que su servicio de protección civil revise
     los textos.

## Consecuencias

- Cada frase de la guía se puede comprobar contra su fuente, y la compilación falla si una línea no tiene
  fuente o si la fuente no está revisada.
- La guía ocupa unos pocos kilobytes y funciona sin red desde la instalación, sin descargar nada.
- La app tiene que mostrar la atribución que pide cada organismo, como la frase "Información obtenida del
  Portal de la Junta de Andalucía". Quien reutilice la guía tiene que mantenerla: se anota en
  `docs/licencias-de-terceros.md`.
- La guía no habla todavía de los medicamentos de la nevera ni del agua del grifo.
- Usar los CDC rompe la costumbre de fuentes españolas en un caso concreto y justificado; queda anotado para
  revisarlo.
- Solo en castellano. Las lenguas cooficiales y Kiwix quedan para más adelante.
