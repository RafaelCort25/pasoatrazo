# Keystore: generar, respaldar y usar en CI

El APK de release debe estar firmado. Android identifica una app por su clave de firma, así que **si pierdes la
keystore no podrás publicar una actualización que se instale encima de la versión existente**. No hay recuperación:
la única salida sería publicar con otro `applicationId` y perder a los usuarios actuales.

> La keystore y sus contraseñas **nunca** se suben al repositorio. Están en `.gitignore`.

## 1. Generar la keystore (una sola vez)

```bash
keytool -genkeypair -v \
  -keystore keys/paso-a-trazo-release.jks \
  -alias pasoatrazo \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -storepass "TU_CONTRASEÑA" -keypass "TU_CONTRASEÑA" \
  -dname "CN=Paso a Trazo, OU=Open Source, O=Paso a Trazo, L=Lima, C=PE"
```

`-validity 10000` son ~27 años: Google Play exige al menos 25 para apps nuevas.

## 2. Configurar el build local

Crea `keystore.properties` en la raíz (ya está en `.gitignore`):

```properties
storeFile=keys/paso-a-trazo-release.jks
storePassword=TU_CONTRASEÑA
keyAlias=pasoatrazo
keyPassword=TU_CONTRASEÑA
```

`app/build.gradle.kts` lee ese archivo y, si no existe, compila un release **sin firmar** en lugar de fallar:
así cualquiera puede hacer `assembleRelease` sin la clave.

```bash
./gradlew assembleRelease
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

## 3. Respaldar (crítico)

Guarda **dos copias** en lugares distintos:

1. La keystore `.jks`.
2. La contraseña (gestor de contraseñas).
3. Anota el alias: `pasoatrazo`.

Un backup válido es aquel del que puedes restaurar y firmar. Para comprobarlo:

```bash
keytool -list -keystore keys/paso-a-trazo-release.jks -storepass "TU_CONTRASEÑA"
```

Si ese comando funciona desde tu copia de respaldo, el respaldo sirve.

## 4. Secretos en GitHub Actions

Añade en *Settings → Secrets and variables → Actions*:

| Secreto | Valor |
| --- | --- |
| `SIGNING_KEYSTORE_BASE64` | el `.jks` en base64 (una sola línea, sin saltos) |
| `SIGNING_STORE_PASSWORD` | contraseña del almacén |
| `SIGNING_KEY_ALIAS` | `pasoatrazo` |
| `SIGNING_KEY_PASSWORD` | contraseña de la clave |

Base64 en PowerShell:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes('keys\paso-a-trazo-release.jks')) | Set-Clipboard
```

En macOS/Linux:

```bash
base64 -i keys/paso-a-trazo-release.jks | tr -d '\n'
```

El workflow `release.yml` decodifica el secreto a un archivo temporal, compila, firma y borra el archivo al terminar.

## 5. Publicar una versión

1. Sube `versionCode` y `versionName` en `app/build.gradle.kts`.
2. Commit y push.
3. Crea y sube el tag:

   ```bash
   git tag v1.0.1
   git push origin v1.0.1
   ```

4. El workflow `release.yml` compila, firma, calcula el SHA-256 y publica el APK y el `.sha256` en *Releases*.
5. La página de descargas toma siempre la última release mediante la API pública de GitHub.

## 6. Rotación de clave (si se filtra)

Android solo acepta una clave nueva si la app anterior usó **Play App Signing** (no es el caso: distribución
directa). Fuera de Play Store, si la clave se filtra o se pierde, la única opción práctica es publicar con un
`applicationId` nuevo y avisar a los usuarios. Por eso el respaldo es el paso más importante de este documento.

## Nunca hagas esto

- Commitear `.jks`, `keystore.properties` o la contraseña.
- Subir la keystore como artifact de CI.
- Compartir el APK de release sin el SHA-256 publicado.
- Usar la keystore de depuración (`~/.android/debug.keystore`) para un release: caduca y no es tuya.
