# Guía: cómo añadir una lección

Las lecciones son archivos JSON en `app/src/main/assets/lessons/`. La app las lee al arrancar, las valida y las
ordena por nivel y duración. Un archivo inválido se ignora y se reporta, nunca rompe la app.

## Formato (schemaVersion 1)

```json
{
  "schemaVersion": 1,
  "id": "manzana",
  "title": { "es": "Manzana", "en": "Apple" },
  "description": { "es": "Una manzana con hoja en cuatro trazos.",
                   "en": "An apple with a leaf in four strokes." },
  "level": "beginner",
  "estimatedMinutes": 4,
  "tags": ["comida", "formas"],
  "steps": [
    {
      "title": { "es": "Cuerpo", "en": "Body" },
      "hint":  { "es": "Empieza por un círculo un poco ancho.",
                 "en": "Start with a slightly wide circle." },
      "guides": [
        {
          "points": [ { "x": 0.28, "y": 0.58 }, { "x": 0.50, "y": 0.36 }, { "x": 0.72, "y": 0.58 } ],
          "closed": true,
          "width": 0.007,
          "role": "main"
        }
      ]
    }
  ]
}
```

### Campos

| Campo | Obligatorio | Reglas |
| --- | --- | --- |
| `schemaVersion` | sí | debe ser `1` |
| `id` | sí | minúsculas, números y guiones (`^[a-z0-9]+(-[a-z0-9]+)*$`), único |
| `title.es` | sí | no vacío |
| `title.en` | recomendado | si falta, se usa el español |
| `description.es` | recomendado | |
| `level` | sí | `beginner`, `intermediate` o `advanced` (también acepta `medio`/`avanzado`) |
| `estimatedMinutes` | no | 1–120, por defecto 5 |
| `tags` | no | lista corta de etiquetas |
| `steps` | sí | al menos 1 |
| `steps[].title.es` | sí | no vacío |
| `steps[].hint` | no | texto de ayuda mostrado junto al paso |
| `steps[].guides` | sí | al menos 1 guía |
| `guides[].points` | sí | mínimo 2 puntos, coordenadas normalizadas **0..1** |
| `guides[].closed` | no | `true` para formas cerradas (mínimo 3 puntos) |
| `guides[].width` | no | fracción del lado menor del lienzo, 0.001–0.05 |
| `guides[].role` | no | `main` (por defecto), `accent` (línea discontinua) o `detail` (más tenue) |

### Coordenadas

Se expresan como fracción del lienzo, con `(0,0)` en la esquina superior izquierda y `(1,1)` en la inferior derecha.
Así la misma lección se ve igual en un teléfono pequeño y en una tablet: las guías se multiplican por el tamaño del
documento en tiempo de dibujo.

Recomendaciones prácticas:

- Mantén el dibujo dentro de `0.10`–`0.90` en ambos ejes para dejar aire.
- Usa 12–30 puntos por curva suave; la app las convierte a cúbicas de Bézier.
- Un paso debe introducir **una** idea (una forma, un detalle). Entre 3 y 6 pasos por lección funciona bien.

## Opción A — escribir el JSON a mano

1. Copia una lección existente como plantilla.
2. Cambia `id`, títulos y coordenadas.
3. Valida: `python scripts/generate_lessons.py --check-only` no existe todavía; en su lugar ejecuta los tests,
   que parsean todas las lecciones:

   ```bash
   ./gradlew :app:testDebugUnitTest --tests "*LessonAssetsTest*"
   ```

## Opción B — generarla con el script (recomendado)

`scripts/generate_lessons.py` incluye helpers de geometría (`circle`, `ellipse`, `line`, `bezier`, `polyline`) y
genera los 21 archivos actuales. Añadir una lección es añadir una llamada a `lesson(...)`:

```python
lessons.append(lesson(
    "estrella", "Estrella", "Star",
    "Cinco puntas con líneas rectas.", "Five points with straight lines.",
    "beginner", 4, ["formas"],
    [
        step("Puntas", "Points",
             [guide(polyline([(0.50, 0.10), (0.61, 0.40), (0.90, 0.40), (0.66, 0.57),
                              (0.75, 0.88), (0.50, 0.69), (0.25, 0.88), (0.34, 0.57),
                              (0.10, 0.40), (0.39, 0.40), (0.50, 0.10)]), closed=False)],
             "Una sola línea continua.", "One continuous line."),
    ],
))
```

Después:

```bash
python scripts/generate_lessons.py
./gradlew :app:testDebugUnitTest
```

El script valida ids duplicados, pasos vacíos, guías con menos de 2 puntos y coordenadas fuera de rango antes de
escribir nada.

## Reglas de contenido (legal)

- Dibuja tus propias guías: no copies lecciones, textos ni capturas de otras apps.
- Escribe títulos y pistas en español e inglés.
- Si añades una lección, actualiza el recuento en `README.md` si cambia el total.
