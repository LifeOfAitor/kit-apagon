# 0021. Librería criptográfica de la malla

Fecha: 2026-12-01. Estado: Aceptada.

## Contexto

La malla firma sus paquetes y comprueba los de los demás con Ed25519, y cada sesión necesita un par de claves
X25519 (decisión 0020). Más adelante, los mensajes privados (Noise XX) necesitarán además ChaCha20-Poly1305 y
SHA-256. Android 8 no trae Ed25519 ni X25519 de serie (decisión 0013). La criptografía nunca se escribe a mano:
hace falta una librería.

El propietario aprobó esta decisión el 2026-12-01.

Comprobado el 2026-12-01 en Maven Central y en el proyecto:

- **Bouncy Castle**, `org.bouncycastle:bcprov-jdk18on`:
  - última versión estable, la 1.87, del 2026-11-11 (más de dos semanas, decisión 0010);
  - su licencia es el texto MIT palabra por palabra, con el titular "The Legion of the Bouncy Castle Inc."; su
    web pide leerla como MIT;
  - el comprobador de licencias (Licensee, decisión 0018) la rechaza porque no reconoce la dirección de su
    licencia;
  - es la que usa BitChat para Android, y trae todo lo necesario para Noise.
- **Tink de Google**, `com.google.crypto.tink:tink-android`:
  - última versión estable, la 1.24.0, del 2026-10-16;
  - licencia Apache-2.0, ya permitida;
  - tiene Ed25519, X25519 y ChaCha20-Poly1305, pero en su paquete de bajo nivel (`subtle`), que la propia Tink
    desaconseja usar fuera de sus abstracciones;
  - arrastra protobuf-lite.

## Alternativas consideradas

1. **Bouncy Castle 1.87**, permitiendo expresamente su licencia en Licensee.
2. **Tink 1.24.0**, sin tocar la lista de licencias, usando su paquete de bajo nivel.
3. **Escribirla nosotros:** descartado. Un error en criptografía no se ve en los tests normales y rompe la
   seguridad entera.

## Decisión

1. **Bouncy Castle 1.87**, solo su API ligera, sin registrarla como proveedor de seguridad de Java, dentro de
   `core:mesh`. Razones:
   - es la misma librería que BitChat para Android;
   - su API ligera es estable desde hace años;
   - sirve también para los mensajes privados.
2. **En Licensee se permite la dirección de su licencia**, con la justificación escrita junto a la regla: es el
   texto MIT. No se amplía nada más.
3. **En `avisos-de-terceros.json` se corrige su licencia a MIT y se añade su aviso de copyright.** Sin esa
   corrección, la pantalla de licencias de terceros no sabría agruparla.
4. **Se comprueba con los vectores oficiales:** RFC 8032 para Ed25519 y RFC 7748 para X25519. Los tests fallan si
   la librería no da exactamente esos resultados.
5. **Se registra en `docs/licencias-de-terceros.md`.**

## Consecuencias

- Las firmas usan la misma librería que BitChat para Android, y los mensajes privados no necesitarán otra.
- La lista de licencias permitidas gana una dirección, justificada por escrito; ampliarla sigue siendo decisión del
  propietario.
- El archivo de Bouncy Castle ocupa 7,3 MB, pero la compilación de publicación (R8) deja solo las clases que se
  usan. Se medirá el tamaño del APK antes y después.
- Hay que vigilar las actualizaciones de seguridad de Bouncy Castle.
