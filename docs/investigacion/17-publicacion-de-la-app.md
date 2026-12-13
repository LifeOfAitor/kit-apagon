# Investigación: publicar la app

Fecha: 2026-12-11. Estado: decidida en la 0028, aceptada el 2026-12-12.

## Pregunta

El 2026-12-04 el propietario aplazó la publicación hasta que la app estuviera presentable. El orden acordado
es GitHub Releases primero, después F-Droid, y las tiendas oficiales solo si una entidad como el ayuntamiento la
publica con su propia cuenta. El 2026-12-11 pidió empezar. Esta investigación responde cómo firmar la app, cómo
numerar sus versiones y qué exige cada canal, incluida la verificación de desarrolladores que Google aplica a las
apps instaladas fuera de Google Play.

## 1. Cómo se compila hoy

- Identificador `io.github.lifeofaitor.kitapagon`, versión `0.1.0` y `versionCode` 1, los mismos para todos los
  APK. El propio `app/build.gradle.kts` avisa de que el identificador solo puede cambiar hasta la primera versión
  pública.
- Un APK por arquitectura: `arm64-v8a`, `armeabi-v7a` y `x86_64`, este último solo para el emulador
  (decisión 0010).
- La versión de publicación usa R8 y reduce los recursos. La decisión 0027 enseñó que un fallo puede aparecer
  solo en esa versión, así que se prueba en un móvil real antes de publicarla.
- No hay firma de publicación ni flujo de publicación: solo el flujo `Comprobaciones`.
- La compilación descarga la Wikipedia esencial de una publicación fija y comprueba su tamaño y su SHA-256
  (decisión 0022).
- El repositorio es público desde el 2026-11-26.

## 2. La verificación de desarrolladores de Google

Google exige que las apps de los móviles Android certificados vengan de un desarrollador registrado, también las
que no se instalan desde Google Play. Según sus páginas oficiales, leídas el 2026-12-11:

- **Dónde y cuándo.** Afecta a los móviles certificados con Android 8 o superior: todos los que puede usar Kit
  Apagón. Empezó el 2026-09-30 en Brasil, Indonesia, Singapur y Tailandia, solo para siete tiendas: Google Play,
  Samsung Galaxy Store, Honor, OPPO, Transsion, vivo y Xiaomi. El despliegue mundial empieza en enero de 2027 con
  esas tiendas, y después llegará "a todas las fuentes de instalación" a lo largo de varios meses. No hay fecha
  para España.
- **Sin registrar.** La app se puede seguir instalando, pero con un "flujo avanzado":
  1. activar el modo de desarrollador;
  2. confirmar que nadie está guiando a la persona;
  3. reiniciar el móvil;
  4. esperar un día, una sola vez;
  5. confirmar con la huella o el PIN.
  
  Después aún sale un aviso. Las instalaciones con ADB no necesitan registro ni espera. Para una app de
  emergencias pensada para cualquier vecino, ese flujo es una barrera seria.
- **Tipos de cuenta en la Android Developer Console:**

| Cuenta | Coste | Qué pide | Qué permite |
|---|---|---|---|
| Distribución completa, particular | 25 dólares (la forma de pago aún no está detallada) | Documento oficial con foto y justificante de domicilio, correo y teléfono verificados | Distribuir a cualquiera |
| Distribución completa, organización | 25 dólares | Número D-U-N-S (gratis, hasta 28 días), web verificada y documentos oficiales | Distribuir a cualquiera |
| Distribución limitada | Gratis | Cuenta de Google con verificación en dos pasos y un perfil de pagos con nombre y dirección; sin documento | Hasta 50 móviles autorizados uno a uno con un código QR o un enlace; pensada para pruebas y uso personal |

- **Qué se registra.** El identificador de la app y la huella SHA-256 del certificado de firma. Para demostrar
  que la clave es tuya, se firma un APK que lleva un fragmento que da la consola. Si la clave se pierde, la app no
  se puede registrar. Se admiten varias claves por app; si un repositorio como F-Droid firma con la suya, se añade
  también esa huella.

Consecuencias para este proyecto:

- Registrarse como particular cuesta dinero y entrega a Google el documento de identidad del propietario. Por los
  principios 3 y 8, es una decisión suya.
- Una organización como el ayuntamiento puede registrar la app a su nombre, que encaja con el plan acordado.
- La cuenta gratuita de distribución limitada no sirve para publicar, pero sí para una demostración en hasta 50
  móviles, igual que instalar con ADB.
- Sea cual sea la opción, la clave de firma tiene que existir y guardarse bien desde la primera versión.

## 3. GitHub Releases: firma y publicación

- **Clave.** Android recomienda que sea válida al menos 25 años y guardarla en un lugar seguro: si se pierde, no
  se pueden publicar actualizaciones, y no se puede volver a generar. Con Android 8 como mínimo, bastan los
  esquemas de firma v2 y v3. `apksigner` elige los esquemas según la versión mínima.
- **El certificado es público.** Va dentro de cada APK, así que su nombre no debe llevar datos personales.
- **Firmar en GitHub Actions.** Los entornos de GitHub, gratis en repositorios públicos, permiten exigir que el
  propietario apruebe cada publicación. Un trabajo no recibe los secretos del entorno hasta que se cumplen sus
  reglas. La clave privada del índice de paquetes ya vive así, en un secreto de `kit-apagon-datos`
  (decisión 0013).
- **Firmar en el Mac del propietario.** La clave nunca sale de su ordenador ni de su gestor de contraseñas. A
  cambio, cada publicación es manual, y el APK no sale de una compilación limpia del commit etiquetado, que es lo
  que pide F-Droid para publicar los APK del desarrollador.
- **Comprobación para quien descarga.** Publicar el SHA-256 de cada APK y la huella del certificado permite
  comprobar el archivo con `apksigner verify --print-certs`.

## 4. F-Droid

Según su documentación oficial, leída el 2026-12-11:

- **Antigüedad.** Pide que la app lleve al menos tres meses desarrollándose en público. Este repositorio lo
  cumplirá el 2027-02-26.
- **Compilación propia.** F-Droid compila la app desde el código. Las librerías en binario solo valen desde
  repositorios Maven de confianza, entre ellos Maven Central y el de Google, y además deben ser libres.
- **Firma.** Las compilaciones reproducibles no son obligatorias, pero sí la práctica recomendada. Si su
  compilación coincide con el APK del desarrollador (campos `Binaries` y `AllowedAPKSigningKeys`), F-Droid publica
  ese APK con su firma original. Así hay una sola clave en todos los canales, lo que simplifica el registro en
  Google.
- **Un APK por arquitectura.** No hay un soporte especial: cada APK necesita su propio `versionCode`, con la
  arquitectura en la última cifra y en este orden: `armeabi-v7a`, `arm64-v8a`, `x86`, `x86_64`. El ejemplo de la
  guía es `10 * %c + 1` a `10 * %c + 4`.
- **Ficha de la app.** Va en `fastlane/metadata/android/<idioma>/`:
  - `title.txt`;
  - `short_description.txt`, de menos de 80 caracteres;
  - `full_description.txt`;
  - `changelogs/<versionCode>.txt`, de hasta 500 caracteres;
  - el icono y las capturas, en `images/`.
  
  `en-US` es el idioma de reserva.
- **Causas habituales de compilaciones que no se reproducen:**
  - el perfil `baseline.prof`;
  - algunas optimizaciones de R8;
  - las marcas de tiempo;
  - la reducción de recursos;
  - las librerías nativas;
  - el `apksigner` de build-tools 35 o posterior, que según F-Droid produce APK que su herramienta no puede
    verificar; recomienda el de la versión 34.
- **Proceso.** Una solicitud de fusión en `fdroiddata`, con la cola de "Request For Packaging". La app aparece
  entre 24 y 48 horas después de que se acepte, si compila.

Preguntas que la documentación no responde y que habrá que hacer a F-Droid antes de pedir la inclusión:

1. **MapLibre.** La app usa el AAR de Maven Central, con librerías nativas ya compiladas. F-Droid mantiene una
   copia propia de MapLibre Native compilada desde el código, lo que sugiere que quizá no acepte el AAR.
2. **La Wikipedia esencial.** La compilación la descarga de GitHub. Según F-Droid, sus servidores de compilación
   restringen la red, y otro proyecto vio fallar una descarga así. Puede hacer falta guardarla en el repositorio
   o prepararla en un paso aparte.
3. **zstd-jni.** Trae librerías nativas para muchas plataformas dentro del JAR.
4. **Antifunciones.** Si descargar los paquetes desde GitHub, siempre a petición de la persona, cuenta como
   alguna. Por lo que dice la documentación, no debería.

## 5. Versiones

- `versionName` con versiones semánticas, desde la 0.1.0. Mientras sea 0.x, la app sigue en desarrollo.
- Un contador de versiones publicadas `N` (1, 2, 3...), y para cada APK un `versionCode` de `10 * N` más la cifra
  de su arquitectura: 1 para `armeabi-v7a`, 2 para `arm64-v8a` y 4 para `x86_64`. Es el esquema de F-Droid, y
  sirve igual en GitHub.
- La etiqueta de Git (`v0.1.0`) tiene que coincidir con `versionName`. El flujo de publicación lo comprueba.

## 6. Recomendación

1. **Firmar en GitHub Actions**, con la clave en un entorno `publicacion` que exige la aprobación del
   propietario, y una copia en su gestor de contraseñas. La genera el propietario en su ordenador: nunca pasa por
   el chat ni por un repositorio.
2. **Publicar en GitHub Releases** los APK de `arm64-v8a` y `armeabi-v7a`, con sus SHA-256 y la huella del
   certificado, como borrador que el propietario revisa y publica.
3. **Antes de la primera versión**, instalar en limpio el APK firmado en el A51 y recorrer toda la app.
4. **F-Droid desde el 2027-02-26**, tras resolver las cuatro preguntas abiertas, con compilaciones reproducibles
   para que publique el APK del desarrollador.
5. **El registro en Google lo decide el propietario** cuando se acerque su llegada a España, con el despliegue
   mundial de enero de 2027 como punto de revisión. Para la demostración no hace falta: basta instalar con ADB o
   la cuenta gratuita de distribución limitada.
6. **Google Play y las demás tiendas, sin cambios:** solo si una entidad publica la app con su cuenta.

## Fuentes

Consultadas el 2026-12-11.

- Google, verificación de desarrolladores de Android:
  - [página principal](https://developer.android.com/developer-verification);
  - [preguntas frecuentes](https://developer.android.com/developer-verification/guides/faq);
  - [Android Developer Console](https://developer.android.com/developer-verification/guides/android-developer-console);
  - [distribución completa](https://developer.android.com/developer-verification/guides/full-distribution);
  - [distribución limitada](https://developer.android.com/developer-verification/guides/limited-distribution);
  - [apps de código abierto](https://developer.android.com/developer-verification/guides/open-source-app-registration).
- Blog de desarrolladores de Android:
  - ["Android developer verification: rolling out to all developers"](https://developer.android.com/blog/posts/android-developer-verification-rolling-out-to-all-developers-on-play-console-and-android-developer-console), 2026-03-30, actualizado en septiembre de 2026;
  - [la entrada sobre 2027](https://developer.android.com/blog/posts/android-developer-verification-2027), 2026-11-19.
- Android, firma de apps:
  - [firmar la app](https://developer.android.com/studio/publish/app-signing);
  - [apksigner](https://developer.android.com/tools/apksigner);
  - [esquemas de firma](https://source.android.com/docs/security/features/apksigning).
- GitHub, [entornos de despliegue](https://docs.github.com/en/actions/how-tos/deploy/configure-and-manage-deployments/manage-environments).
- F-Droid:
  - [política de inclusión](https://f-droid.org/en/docs/Inclusion_Policy/);
  - [compilaciones reproducibles](https://f-droid.org/en/docs/Reproducible_Builds/);
  - [referencia de metadatos](https://f-droid.org/en/docs/Build_Metadata_Reference/);
  - [guía rápida para enviar una app](https://f-droid.org/en/docs/Submitting_to_F-Droid_Quick_Start_Guide/);
  - [descripciones y capturas](https://f-droid.org/en/docs/All_About_Descriptions_Graphics_and_Screenshots/);
  - [antifunciones](https://f-droid.org/en/docs/Anti-Features/).
- F-Droid, contexto:
  - [la infraestructura de compilación](https://f-droid.org/en/2022/05/24/buildserver-overhaul-sponsored-by-calyx-institute.html), 2022;
  - [una descarga que falló durante la compilación](https://gitlab.com/fdroid/fdroiddata/-/issues/1624);
  - [la copia de MapLibre compilada por F-Droid](https://gitlab.com/fdroid/admin/-/issues/364).
