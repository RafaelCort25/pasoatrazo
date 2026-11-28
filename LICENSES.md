# Licencias de terceros — Paso a Trazo

Paso a Trazo usa únicamente librerías de código abierto con licencias compatibles. Todas las versiones
están fijadas en `gradle/libs.versions.toml`.

## Librerías

| Librería | Versión | Licencia | Uso |
| --- | --- | --- | --- |
| Kotlin Standard Library | 2.4.21 | Apache License 2.0 | Lenguaje |
| kotlinx-coroutines | 1.11.0 | Apache License 2.0 | Concurrencia |
| kotlinx-serialization-json | 1.13.0 | Apache License 2.0 | Formato de proyectos y lecciones |
| AndroidX Core KTX | 1.18.0 | Apache License 2.0 | Compatibilidad y utilidades |
| AndroidX Activity Compose | 1.13.0 | Apache License 2.0 | Host de Compose y resultados de actividad |
| AndroidX Lifecycle (runtime / viewmodel compose) | 2.10.0 | Apache License 2.0 | ViewModel y StateFlow |
| Jetpack Compose UI / Foundation | 1.11.0 | Apache License 2.0 | Interfaz y motor de dibujo |
| Material 3 | 1.4.0 | Apache License 2.0 | Sistema de diseño |
| AndroidX Room | 2.8.5 | Apache License 2.0 | Persistencia de dibujos y progreso |
| AndroidX DataStore | 1.3.0 | Apache License 2.0 | Ajustes |
| JUnit 4 | 4.13.2 | Eclipse Public License 1.0 | Tests de dominio |
| Robolectric | 4.18.1 | Apache License 2.0 | Tests de UI en JVM |
| Truth | 1.4.5 | Apache License 2.0 | Aserciones en tests |

Los textos completos de Apache 2.0 y EPL 1.0 están en
<https://www.apache.org/licenses/LICENSE-2.0> y <https://www.eclipse.org/legal/epl-v10.html>.
AndroidX y Jetpack se distribuyen bajo Apache 2.0 por la Android Open Source Project.

## Contenido original

| Elemento | Autoría | Licencia |
| --- | --- | --- |
| 21 lecciones (`app/src/main/assets/lessons/`) y su generador | Creado para este proyecto | CC BY 4.0 |
| Iconos vectoriales (`ui/src/main/res/drawable/`) | Creado para este proyecto | CC BY 4.0 |
| Icono de la app (PNG generados) | Creado para este proyecto | CC BY 4.0 |
| Paleta, tipografía y textos ES/EN | Creado para este proyecto | CC BY 4.0 |
| Código fuente | Creado para este proyecto | MIT |

## Sin contenido de terceros

- No se usan tipografías externas: la app usa la tipografía del sistema (`FontFamily.Default`), así que no hay
  ficheros OFL que atribuir.
- No se usan imágenes, sonidos ni ilustraciones de otras aplicaciones.
- No se usa ninguna librería de iconos: los 27 vectores son dibujos propios.

## Marca

"Paso a Trazo" es un nombre original de este proyecto. No se reclama ni se usa ninguna marca de terceros.
