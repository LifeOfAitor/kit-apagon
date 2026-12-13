# 0028. Publicación de la app: firma, versiones y canales

Fecha: 2026-12-11. Estado: Aceptada el 2026-12-12.

## Contexto

La app aún no tiene una versión publicada. El orden acordado con el propietario es GitHub Releases primero,
después F-Droid, y las tiendas oficiales solo si una entidad la publica con su propia cuenta. Hoy no hay firma de
publicación, todos los APK llevan el mismo `versionCode` y no hay un flujo de publicación.

La investigación 17 encontró además tres condiciones:

- **Google** exigirá durante 2027 que las apps de los móviles certificados con Android 8 o superior vengan de un
  desarrollador registrado, también fuera de Google Play. Sin registro, instalar la app exige el modo de
  desarrollador y esperar un día. Registrarse como particular cuesta 25 dólares y pide el documento de identidad.
- **F-Droid** pide tres meses de desarrollo en público (desde el 2027-02-26 en este repositorio) y deja cuatro
  preguntas abiertas: el AAR de MapLibre, la descarga de la Wikipedia esencial durante la compilación, zstd-jni y
  las antifunciones.
- **La clave de firma** no se puede regenerar: sin ella no hay actualizaciones ni registro en Google.

## Alternativas consideradas

### Dónde se firma

1. **En el Mac del propietario.** La clave no sale de su ordenador, pero cada publicación es manual, y el APK no
   sale de una compilación limpia del commit etiquetado, que es lo que pide F-Droid.
2. **En GitHub Actions, con la aprobación del propietario (elegida).** Compila desde la etiqueta en una máquina
   limpia, igual que se publica el índice de paquetes (decisión 0013). La clave queda en un secreto de un entorno
   que solo se abre cuando el propietario aprueba cada publicación.

### Numeración

1. **Un `versionCode` sacado de la versión semántica** (por ejemplo, 0.1.0 da 100). Liga dos números que
   conviene poder cambiar por separado.
2. **Un contador de versiones publicadas con la arquitectura en la última cifra (elegida).** Es el esquema que
   pide F-Droid para los APK por arquitectura.

### Registro en Google

1. **El propietario se registra como particular:** 25 dólares y su documento de identidad.
2. **Una entidad, como el ayuntamiento, registra la app a su nombre.**
3. **No registrarse:** cada persona tendría que pasar el flujo avanzado o instalar con ADB.

Esta decisión no elige entre ellas: es un gasto y un dato personal, y los decide el propietario (principios 3 y
8). Se revisa en enero de 2027, cuando empiece el despliegue mundial.

## Decisión

1. **Identificador definitivo:** `io.github.lifeofaitor.kitapagon`. Desde la primera versión pública ya no
   cambia.
2. **Versiones:**
   - `versionName` semántico, desde la 0.1.0;
   - un contador `N` que sube con cada versión publicada;
   - para cada APK, `versionCode = 10 * N + cifra`, con 1 para `armeabi-v7a`, 2 para `arm64-v8a` y 4 para
     `x86_64`;
   - la etiqueta `vX.Y.Z` debe coincidir con `versionName`.
3. **Clave de firma:**
   - RSA de 4096 bits, válida 30 años, en un almacén PKCS12;
   - el nombre del certificado no lleva datos personales: solo el de la app;
   - la genera el propietario en su ordenador y la guarda en su gestor de contraseñas y en el entorno
     `publicacion` del repositorio;
   - nunca pasa por el chat ni por un repositorio;
   - la huella SHA-256 del certificado, que es pública, se guarda en el repositorio para comprobar cada
     publicación.
4. **Flujo de publicación:** se lanza al subir una etiqueta `vX.Y.Z` a un commit de `main`. Tiene dos partes
   (precisado el 2026-12-13):
   1. Sin acceso a la clave, comprueba la etiqueta, pasa `verifyAll` y compila. La etiqueta tiene que coincidir
      con `versionName`, estar en `main`, llevar un número de versión mayor que las anteriores y tener sus notas en
      español en `docs/versiones/`.
   2. Con la aprobación del propietario en el entorno `publicacion`, firma con los esquemas v2 y v3, rechaza el
      resultado si la huella del certificado no es la del repositorio, y crea un borrador con los APK de
      `arm64-v8a` y `armeabi-v7a`, sus SHA-256 y las notas.

   Así el propietario aprueba cuando todo está comprobado, y ni Gradle ni las librerías se ejecutan donde está la
   clave. El propietario revisa el borrador y lo publica.

   Se firma con el `apksigner` de build-tools 34, porque F-Droid no puede verificar lo que firman las versiones
   posteriores. Con los APK de la app, esa versión conserva la alineación de 16 KB de las librerías nativas.

   Los pasos para el propietario están en [docs/publicar-una-version.md](../publicar-una-version.md).
5. **Antes de cada versión:** se instala en limpio el APK firmado en un móvil real y se recorre toda la app
   (decisión 0027).
6. **F-Droid:**
   - se pide la inclusión a partir del 2027-02-26;
   - antes, se resuelven las preguntas abiertas de la investigación 17 con los empaquetadores de F-Droid;
   - se busca una compilación reproducible, para que F-Droid publique el APK firmado por el proyecto;
   - la ficha va en `fastlane/metadata/android/`.
7. **Google Play y las demás tiendas, sin cambios:** solo si una entidad publica la app con su cuenta.

## Consecuencias

- La primera versión, 0.1.0, se podrá publicar en GitHub sin gastar nada. Cuándo se publica lo decide el
  propietario: al aceptar esta decisión, el 2026-12-12, dijo que todavía no.
- **Pasos en orden, cada uno en su rama y su PR:**
  1. el esquema de versiones;
  2. el flujo de publicación;
  3. la huella del certificado, cuando el propietario haya generado la clave;
  4. una sección "Instalar" en el README que explica cómo comprobar el APK;
  5. la prueba en el A51 y la etiqueta.
- **Si la clave se pierde,** no hay actualizaciones ni registro en Google. Por eso se guarda en dos sitios.
- **Si la clave se filtra,** cualquiera podría publicar una versión falsa. Rotarla es posible desde Android 9 con
  el esquema v3, pero no en Android 8. El entorno con aprobación y las acciones fijadas a un commit reducen ese
  riesgo.
- **Desde 2027,** mientras el propietario no decida el registro en Google, quien instale desde GitHub en un móvil
  certificado tendrá que pasar el flujo avanzado. La README lo explicará.
- **F-Droid puede pedir cambios en la compilación:** guardar la Wikipedia esencial en el repositorio o compilar
  MapLibre desde el código. Cualquiera de los dos se decidiría aparte.
