# Instalar el APK (guía paso a paso)

## 1. Descarga

Descarga `paso-a-trazo-v1.0.0.apk` desde la sección **Releases** del repositorio o desde la página de descargas.
Comprueba el tamaño: unos 9 MB.

## 2. Verifica el SHA-256 (recomendado)

La página de descargas muestra el hash SHA-256 del archivo. Comprobarlo garantiza que la descarga no se corrompió
ni se sustituyó.

**Windows (PowerShell)**

```powershell
Get-FileHash .\paso-a-trazo-v1.0.0.apk -Algorithm SHA256
```

**macOS / Linux**

```bash
shasum -a 256 paso-a-trazo-v1.0.0.apk
# o
sha256sum paso-a-trazo-v1.0.0.apk
```

Compara el resultado con el valor publicado. Debe coincidir carácter por carácter.

## 3. Permite instalar apps de origen desconocido

Android bloquea por defecto los APK que no vienen de Play Store. Es normal y esperado:

1. Abre el APK desde tu gestor de archivos o desde la notificación de descarga.
2. Aparecerá un aviso del tipo *"Por tu seguridad, tu teléfono no puede instalar apps desconocidas de esta
   fuente"*.
3. Pulsa **Ajustes** en ese aviso.
4. Activa **Permitir desde esta fuente** para la app con la que abriste el archivo (Chrome, Files, etc.).
5. Vuelve atrás y pulsa **Instalar**.

Rutas manuales, si prefieres hacerlo desde ajustes:

- **Android 8–15:** Ajustes → Apps → Acceso especial → Instalar apps desconocidas → elige el navegador o el gestor
  de archivos → Permitir.
- **Android 7:** Ajustes → Seguridad → Fuentes desconocidas → activar.

## 4. Abre la app

No pide permisos, no pide cuenta y funciona sin conexión. La primera vez verás el onboarding de tres pantallas.

## 5. Actualizar más adelante

Descarga el APK nuevo e instálalo encima: Android conserva tus dibujos y tu progreso siempre que la firma sea la
misma (la keystore del proyecto). Si intentas instalar una versión firmada con otra clave, Android la rechazará;
en ese caso desinstala primero (perderás los datos locales).

## Instalar por ADB (opcional, para desarrollo)

```bash
adb install -r paso-a-trazo-v1.0.0.apk
```

## Problemas frecuentes

| Síntoma | Causa y solución |
| --- | --- |
| "Aplicación no instalada" | Suele ser una versión previa firmada con otra clave. Desinstala la anterior primero. |
| "Análisis del paquete falló" | APK incompleto o descarga corrupta: vuelve a descargarlo y verifica el SHA-256. |
| No aparece la opción de instalar | El navegador no tiene permiso de "instalar apps desconocidas"; actívalo en Ajustes. |
| El lápiz no dibuja | Comprueba que no estás usando dos dedos (eso es zoom); el lápiz debe ser compatible con el sistema. |
| Play Protect advierte | Es normal en apps distribuidas fuera de Play Store; el código es abierto y verificable. |

## Desinstalar

Mantén pulsado el icono → *Desinstalar*. Se borran dibujos, progreso y ajustes guardados en el dispositivo.
