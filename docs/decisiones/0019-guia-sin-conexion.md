# 0019. Guía sin conexión: temas, fuentes y formato

Fecha: 2026-11-29. Estado: Aceptada.

## Contexto

La decisión 0005 fijó una guía propia, corta y redactada a partir de fuentes oficiales. La investigación 13:

- revisó las fuentes oficiales con sus avisos legales; la guía usa diez;
- comprobó que no hay una guía estatal española sobre apagones, y que la Comisión Europea publicó el
  2026-10-30 unas directrices con lo que debería tener cada hogar para 72 horas;
- anotó dónde no coinciden o no están claras;
- anotó qué no tiene fuente oficial española;
- propone seis temas con cada línea ligada a su fuente, comparada con el texto original.

Restricciones:

- cada contenido cita su fuente oficial en `docs/FUENTES.md` con fecha de revisión (principio 9);
- la app nunca sustituye al 112 y lo dice de forma visible;
- todo funciona sin red (principio 6);
- los textos no pueden desnaturalizar las fuentes ni dar a entender que los organismos respaldan la app.

El propietario aprobó esta decisión el 2026-11-29.

## Alternativas consideradas

1. **Qué fuentes se aceptan:**
   - solo españolas y de la Unión Europea, dejando fuera los generadores y los medicamentos de la nevera;
   - además, una fuente oficial de otro país cuando ninguna española cubre un riesgo grave.
2. **Dónde van los textos:**
   - solo dentro de la app;
   - un único texto en el repositorio que se copia a la app al compilar, como la política de privacidad.
3. **Cómo se cita:**
   - una lista de fuentes general para toda la guía;
   - cada línea con su fuente, y la lista de fuentes al final de cada tema.

## Decisión

1. **Seis temas en la primera versión,** con los textos de la investigación 13:
   - Prepárate antes del apagón;
   - Durante el apagón;
   - Luz y calor sin riesgos;
   - La nevera y el congelador;
   - Cuándo llamar al 112;
   - Cuando vuelve la luz.
2. **Fuentes:**
   - primero las del Estado y la Unión Europea, después las de las comunidades autónomas;
   - una fuente oficial de otro país solo cuando ninguna española o europea cubre un riesgo grave. Hoy son
     los CDC de Estados Unidos en dos casos: los generadores y el monóxido de carbono, que causaron muertes
     en el apagón de 2025, y los medicamentos de la nevera. La app indica que es una fuente de Estados
     Unidos, y se sustituye en cuanto aparezca una fuente española;
   - cuando dos fuentes no coinciden, manda la autoridad competente en ese tema: la AESAN para los alimentos;
   - una frase que no está clara no entra hasta que el organismo la aclare, como la de la AESAN sobre los
     alimentos descongelados;
   - nunca se copia un texto: se usan los hechos y las recomendaciones con redacción propia, sin añadir nada
     que la fuente no diga.
3. **El agua del grifo se queda fuera.** Depende de cada municipio y encaja mejor en los datos de cada
   ayuntamiento (decisión 0007). La guía dice que no la trata, para que nadie crea que se ha olvidado.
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
   - en cada pantalla, el aviso del 112 con el botón de llamar que ya existe. Desde el 2026-12-04, el botón solo
     está en la portada y la guía muestra el aviso sin él; las fuentes de cada tema quedan plegadas bajo un botón
     (decisión 0024);
   - la fecha de la última revisión de los textos visible;
   - un módulo nuevo, `feature:guide`. El lector del formato sencillo pasa de la pantalla "Acerca de" a un
     módulo común, para que lo usen las dos.
7. **Revisión:**
   - cada seis meses, la próxima antes del 2027-05-29, o cuando cambie una fuente;
   - en cada revisión se vuelve a comparar cada línea con su fuente y se buscan fuentes españolas para los
     huecos;
   - antes de la demostración se puede ofrecer al ayuntamiento que su servicio de protección civil revise
     los textos.

## Consecuencias

- Cada línea de la guía se puede comprobar contra su fuente, y la compilación falla si una línea no tiene
  fuente o si la fuente no está revisada. Los tests no pueden comprobar que el texto diga lo mismo que la
  fuente: eso lo garantiza la revisión de personas.
- La guía ocupa unos pocos kilobytes y funciona sin red desde la instalación, sin descargar nada.
- La app tiene que mostrar la atribución que pide cada organismo, como la frase "Información obtenida del
  Portal de la Junta de Andalucía". Quien reutilice la guía tiene que mantenerla: se anota en
  `docs/licencias-de-terceros.md`.
- La guía no habla todavía del agua del grifo ni de los alimentos que se han descongelado del todo.
- Usar los CDC rompe la costumbre de fuentes españolas en dos casos concretos y justificados; queda anotado
  para revisarlo.
- Solo en castellano. Las lenguas cooficiales y Kiwix quedan para más adelante.
