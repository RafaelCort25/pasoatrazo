# Paso a Trazo

**Aprende a dibujar paso a paso y practica en un lienzo libre. Gratis, sin anuncios, sin cuentas y sin internet.**

Paso a Trazo is an original Android drawing app: guided lessons that teach you to draw stroke by stroke, plus a
full free canvas with layers, pressure support and unlimited undo. It is distributed as a directly downloadable APK
(no Play Store), works completely offline and collects no data at all.

> **Descargar:** <https://rafaelcort25.github.io/pasoatrazo/> · **Releases:** <https://github.com/RafaelCort25/pasoatrazo/releases>

> **Originalidad:** este proyecto no copia nombre, logo, assets, lecciones, textos ni capturas de Simply Draw ni de
> ninguna otra app. Todo el contenido (lecciones, iconos, interfaz, textos) se creó para este repositorio.

---

## Por qué este nombre

Se evaluaron tres opciones antes de fijar la marca:

| Opción | Valoración |
| --- | --- |
| **Garabato** | Descartada: ya existe una app en Google Play con ese nombre y en la misma categoría (dibujo), riesgo de confusión. |
| **Trazumo** | Descartada: palabra inventada sin significado claro para el usuario hispanohablante. |
| **Paso a Trazo** ✅ | Elegida: describe el producto (aprendizaje paso a paso + trazo), es memorable, se escribe fácil y no aparece como app existente. |

Paquete: `com.pasoatrazo.app`.

## Características

- **Lienzo libre** — lápiz, pluma, marcador y borrador; grosor y opacidad; paleta + selector HSV; deshacer/rehacer
  ilimitado basado en trazos (no en bitmaps); zoom y paneo con dos dedos; rotación opcional; 3 capas iniciales
  (hasta 6) con visibilidad y opacidad; presión de lápiz si el dispositivo la reporta; rechazo de palma.
- **21 lecciones originales** — 7 principiante, 7 intermedio, 7 avanzado. Cada lección tiene pasos con guías
  vectoriales semitransparentes, pista, repetir paso, ver resultado final y progreso guardado.
- **Galería** — guardar, abrir, duplicar, borrar, exportar PNG/JPG y proyecto editable, compartir por el menú nativo.
- **Ajustes** — tema claro/oscuro/sistema, idioma ES/EN, diestro/zurdo (posición de las herramientas), guías y
  rotación. Pantallas de *Acerca de*, *Privacidad* y *Licencias*.
- **UX** — Material 3, onboarding de 3 pantallas, objetivos táctiles de 48 dp, `contentDescription` en todos los
  controles, textos ES/EN completos.

## Capturas

<p>
  <img src="docs/img/01-home.png" width="250" alt="Pantalla de inicio con racha y progreso" />
  <img src="docs/img/02-lessons.png" width="250" alt="Listado de lecciones por nivel" />
  <img src="docs/img/03-lesson-player.png" width="250" alt="Lección paso a paso con guía circular" />
</p>
<p>
  <img src="docs/img/04-editor.png" width="250" alt="Editor con capas, herramientas y sliders" />
  <img src="docs/img/05-gallery.png" width="250" alt="Galería con dibujos guardados" />
  <img src="docs/img/06-onboarding.png" width="250" alt="Onboarding de tres pantallas" />
</p>

Estas capturas no son mockups: se renderizan desde las pantallas reales de Compose con
`./gradlew :ui:testDebugUnitTest --tests "*ScreenshotTest*"` (Robolectric, sin emulador) y se copian a
`docs/img/`.

## Privacidad en una línea

La app **no declara el permiso `INTERNET`**, no tiene backend, no incluye analítica ni publicidad y no pide ningún
permiso de almacenamiento. Ver [PRIVACY.md](PRIVACY.md).

## Instalar (usuario final)

1. Descarga `paso-a-trazo-v1.0.0.apk` desde la [página de descargas](https://rafaelcort25.github.io/pasoatrazo/) o desde [Releases](https://github.com/RafaelCort25/pasoatrazo/releases/latest).
2. Comprueba el SHA-256 que se muestra en la web (ver [docs/INSTALL.md](docs/INSTALL.md)).
3. Acepta el aviso de Android de "instalar apps de origen desconocido" para tu navegador o gestor de archivos.
4. Instala y abre. No hace falta conexión.

Requisitos: Android 7.0 (API 24) o superior.

## Compilar

```bash
git clone https://github.com/RafaelCort25/pasoatrazo.git
cd paso-a-trazo
./gradlew assembleDebug          # APK de depuración
./gradlew test                   # tests de dominio + UI (JVM, sin emulador)
./gradlew assembleRelease        # requiere keystore.properties (ver docs/KEYSTORE.md)
```

Toolchain fijada: Gradle 8.14.8 · AGP 8.13.2 · Kotlin 2.4.21 · JDK 17+ (probado con JDK 21) · compileSdk 36 ·
minSdk 24 · targetSdk 36.

## Estructura del proyecto

```
app/            aplicación, contenedor de dependencias, MainActivity, idioma, assets de lecciones
domain/         Kotlin puro: modelo (Drawing/Stroke/Layer/Lesson), undo/redo, curvas, parser JSON, rachas
data/           Room (dibujos y progreso), DataStore (ajustes), lecciones desde assets, exportación MediaStore/SAF
ui/             Compose: tema, motor de lienzo, pantallas, ViewModels con StateFlow
docs/           arquitectura, guía de lecciones, instalación, keystore y la web de descarga
scripts/        generador del catálogo de lecciones
```

## Tests

| Suite | Qué cubre |
| --- | --- |
| `domain` (40 tests) | curvas Catmull-Rom y simplificación RDP, undo/redo ilimitado, capas, parser de lecciones, rachas |
| `ui` (7 tests) | onboarding, navegación de pasos, estado vacío y lleno de galería, herramientas del editor |
| `app` (4 tests) | las 21 lecciones empaquetadas se parsean; 3 niveles; ES/EN completos |

Los tests de UI corren en la JVM con Robolectric, así que CI no necesita emulador.

## CI/CD

- `ci.yml` — en cada push/PR: tests de todos los módulos + `assembleDebug`.
- `release.yml` — al crear un tag `vX.Y.Z`: compila release, firma con secretos, calcula SHA-256 y publica el APK en
  *Releases*.
- `pages.yml` — publica `docs/` en GitHub Pages.

Ver [docs/KEYSTORE.md](docs/KEYSTORE.md) para los secretos de firma.

Estado actual del proyecto:

- CI en `main`: <https://github.com/RafaelCort25/pasoatrazo/actions/workflows/ci.yml>
- Release firmada al crear un tag: <https://github.com/RafaelCort25/pasoatrazo/actions/workflows/release.yml>
- Web de descarga: <https://rafaelcort25.github.io/pasoatrazo/>

## Licencia

Código: **MIT** (ver [LICENSE](LICENSE)). Contenido creativo (lecciones, iconos, textos, interfaz): **CC BY 4.0**.
Dependencias de terceros: [LICENSES.md](LICENSES.md).
