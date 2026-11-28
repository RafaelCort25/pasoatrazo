# Arquitectura — Paso a Trazo (1 página)

## Módulos

```
┌───────────────────────────────────────────────┐
│ :app   Application · AppContainer · MainActivity · idioma · assets
│        └─ implementa AppDependencies (UI nunca toca Android de persistencia)
├───────────────────────────────────────────────┤
│ :ui    Compose · DrawingSession · StrokeRenderer · ViewModels (StateFlow)
│        └─ api(:domain)
├───────────────────────────────────────────────┤
│ :data  Room · DataStore · AssetLessonRepository · MediaStore/SAF/FileProvider
│        └─ api(:domain, :room)
├───────────────────────────────────────────────┤
│ :domain  Kotlin puro: modelo, DrawingEditor (undo), Smoothing, LessonParser,
│          StreakCalculator, interfaces de repositorio
└───────────────────────────────────────────────┘
```

Regla de dependencias: `app → ui, data, domain`; `ui → domain`; `data → domain`; `domain` no depende de nada de
Android. Esto permite testear toda la lógica en JVM rápida y sin emulador.

## Modelo de datos

```
Drawing(id, title, widthPx, heightPx, backgroundColorArgb, layers[], createdAt, updatedAt)
  └─ Layer(id, name, visible, opacity, strokes[])
       └─ Stroke(id, layerId, brush, points[])
            ├─ BrushSpec(type PENCIL|PEN|MARKER|ERASER, colorArgb, widthPx, opacity)
            └─ StrokePoint(x, y, pressure)      // coordenadas del documento
```

El dibujo se guarda como **un registro Room** con identidad + JSON del modelo (`payload_json`). Normalizar los
trazos en su propia tabla multiplicaría las escrituras por trazo sin aportar ninguna consulta que la app necesite
(la galería nunca filtra por trazo).

## Motor de lienzo

- **Modelo de trazos, nunca bitmaps** → deshacer/rehacer ilimitado sale gratis: el historial guarda comandos
  (`InsertStroke`, `RemoveStroke`, `ReplaceLayerStrokes`, `SetLayerVisible/Opacity/Name`, `Insert/RemoveLayer`) y sus
  inversos. No se copia ningún bitmap por paso.
- **Curvas**: Catmull-Rom → cúbicas de Bézier (`Smoothing.toSegments`). Al terminar un trazo se aplica
  Ramer–Douglas–Peucker para reducir puntos sin pérdida visible.
- **Rendimiento**: un único `Canvas`; el estado que cambia al dibujar (`renderVersion`, `liveStroke`, `viewport`) se
  lee **solo dentro del lambda de dibujo**, así un trazo invalida la fase de dibujo y no recompone la pantalla. Las
  rutas de los trazos ya confirmados se cachean por `strokeId`.
- **Borrador**: `BlendMode.CLEAR` (API 29+) o `PorterDuffXfermode(CLEAR)` (API 24–28) dentro de un `saveLayer`
  **por capa**, de modo que borrar en una capa no perfora las demás. Las capas sin borrador usan el camino rápido
  (sin `saveLayer`).
- **Presión**: se usa `PointerInputChange.pressure` y se detecta stylus con `PointerType.Stylus`; mientras el lápiz
  dibuja se ignoran los toques (rechazo de palma). El ancho del trazo se deriva de la presión media.
- **Gestos**: un puntero dibuja; dos o más hacen pan/zoom (y rotación si está activada). La decisión se toma una vez
  por gesto, así un trazo no se convierte en zoom a mitad de línea.
- **Misma geometría al exportar**: `CanvasDrawingExporter` reutiliza `StrokeRenderer` sobre un `Bitmap`, por lo que el
  PNG es idéntico a lo que se ve.

## Persistencia y ajustes

- Room (versión 1, sin *fallback* destructivo): `drawings`, `lesson_progress`, `streak`. Un cambio de esquema deberá
  traer una migración explícita en lugar de borrar dibujos.
- DataStore Preferences para tema, idioma, mano dominante, pincel por defecto, guías y rotación.
- Thumbnails JPEG en `filesDir/thumbnails` (privadas, no visibles en la galería del sistema).

## Exportación sin permisos

| API | Mecanismo |
| --- | --- |
| 29+ | `MediaStore.Images` + `RELATIVE_PATH=Pictures/Paso a Trazo` (sin permiso) |
| 24–28 | Selector SAF `ACTION_CREATE_DOCUMENT` (sin permiso) |
| Compartir | `FileProvider` + `ACTION_SEND` con `content://` |

## Internacionalización

Español es el idioma fuente (`values/`), inglés en `values-en/`. El cambio de idioma en ajustes se aplica en
`MainActivity.attachBaseContext` (necesita ser síncrono, por eso el tag se refleja en SharedPreferences) y la
actividad se recrea una vez. `localeConfig` permite además el selector de idioma por app de Android 13+.

## Decisiones de seguridad y privacidad

- Sin permiso `INTERNET`: la app no puede hacer red ni por error.
- Sin analytics, sin SDK de terceros, sin publicidad.
- Solo `androidx.*`, Kotlin y librerías de test; lista completa en `LICENSES.md`.
- R8 desactivado en v1 hasta validar el APK en hardware real (ver deuda técnica).

## Riesgos y mitigaciones

| Riesgo | Mitigación |
| --- | --- |
| AndroidX actual exige compileSdk 37 (no publicado) | Versiones fijadas a la última que acepta 36; documentado en el catálogo |
| Pérdida de la keystore | Instrucciones de respaldo y secretos de CI documentados |
| Dibujos largos y memoria | Trazos simplificados; sin bitmaps por capa en el modelo; máximo de 6 capas |
| Archivo de lección corrupto | `LessonParser` devuelve `Result`; la lección se omite y se informa, nunca rompe la lista |
| 60 fps sin hardware | Diseño orientado a no recomponer y a cachear rutas; pendiente medir en dispositivo real |
