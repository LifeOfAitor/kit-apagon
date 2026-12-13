# Publicar una versión

Pasos para el propietario. El porqué está en la [decisión 0028](decisiones/0028-publicacion-de-la-app.md).
**Todavía no se ha publicado ninguna versión, y ninguna se publica sin que el propietario lo decida.**

## Cómo funciona

Una etiqueta `vX.Y.Z` pone en marcha el flujo [Publicación](../.github/workflows/publicacion.yml), que tiene dos
partes:

1. **Comprobar y compilar**, sin acceso a la clave de firma. Comprueba la etiqueta
   ([`check-release.sh`](../scripts/check-release.sh)), pasa `verifyAll` y compila los APK.
2. **Firmar y dejar el borrador.** Espera la aprobación del propietario. Después firma los APK, comprueba que el
   certificado es el nuestro y deja un borrador en GitHub ([`draft-release.sh`](../scripts/draft-release.sh)).

El borrador solo lo ve el propietario. Nadie recibe la versión hasta que pulsa "Publish release".

## Preparación, una sola vez

### 1. El entorno `publicacion`

Un entorno de GitHub guarda secretos que un flujo solo recibe si se cumplen sus reglas. Este pide la aprobación del
propietario y solo admite etiquetas `v*`. Se crea **antes** de guardar la clave: si no existiera, GitHub crearía uno
sin ninguna protección. El flujo lo comprueba y se detiene si nadie tiene que aprobar.

```bash
gh api --method PUT repos/LifeOfAitor/kit-apagon/environments/publicacion --input - <<JSON
{
  "prevent_self_review": false,
  "reviewers": [{"type": "User", "id": $(gh api user --jq .id)}],
  "deployment_branch_policy": {"protected_branches": false, "custom_branch_policies": true}
}
JSON
```

```bash
gh api --method POST repos/LifeOfAitor/kit-apagon/environments/publicacion/deployment-branch-policies -f name='v*' -f type=tag
```

### 2. La clave de firma

La genera el propietario en su ordenador, en una carpeta que no sea un repositorio. `keytool` viene con el JDK y pide
la contraseña sin mostrarla: conviene una larga, creada por el gestor de contraseñas. El nombre del certificado es
público, va dentro de cada APK y no lleva datos personales.

```bash
keytool -genkeypair -keystore kit-apagon.p12 -storetype PKCS12 -alias kit-apagon -keyalg RSA -keysize 4096 -validity 10950 -dname "CN=Kit Apagon"
```

La clave **no se puede volver a generar**, y sin ella no hay actualizaciones. Se guarda en dos sitios:

- el gestor de contraseñas: el archivo `kit-apagon.p12` y su contraseña;
- el entorno `publicacion`, con estas dos órdenes. La segunda pide la contraseña.

```bash
base64 -i kit-apagon.p12 | gh secret set RELEASE_KEYSTORE_BASE64 --env publicacion --repo LifeOfAitor/kit-apagon
```

```bash
gh secret set RELEASE_KEYSTORE_PASSWORD --env publicacion --repo LifeOfAitor/kit-apagon
```

Nunca se pega en un chat ni se guarda en un repositorio. Después de comprobar que la copia del gestor se abre, se
borra el archivo del ordenador.

### 3. La huella del certificado

La huella es pública y sirve para comprobar que un APK es nuestro. Se guarda en `app/certificado-de-firma.sha256`, con
su propio pull request. Sin ese archivo, el flujo no firma nada.

```bash
keytool -exportcert -keystore kit-apagon.p12 -alias kit-apagon | shasum -a 256 | cut -d' ' -f1
```

## En cada versión

1. En un pull request:
   - en `app/build.gradle.kts`, subir `versionName` y sumar uno a `versionCode`; la primera versión se queda con
     `0.1.0` y `1`;
   - escribir las notas en `docs/versiones/X.Y.Z.md`.
2. Con el pull request en `main`, crear la etiqueta y subirla:

   ```bash
   git switch main && git pull && git tag v0.1.0 && git push origin v0.1.0
   ```

3. Cuando acabe la primera parte, aprobar la firma en la página de la ejecución, en "Review deployments".
4. Descargar del borrador el APK `arm64-v8a`, instalarlo en limpio en un móvil real y recorrer toda la app. Algunos
   fallos solo aparecen en la versión de publicación (decisión 0027).
5. Si todo va bien, publicar el borrador. Si no, borrar el borrador y la etiqueta, corregir el fallo y volver a
   empezar.
