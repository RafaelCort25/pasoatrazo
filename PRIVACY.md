# Política de privacidad — Paso a Trazo

**Última actualización: 27 de noviembre de 2026**

## Resumen

Paso a Trazo **no recolecta ningún dato personal**. No hay cuentas, no hay servidores, no hay analítica, no hay
publicidad y no hay rastreadores.

## Qué datos se guardan y dónde

| Dato | Dónde | Sale del dispositivo |
| --- | --- | --- |
| Dibujos (trazos, capas) | Base de datos local de la app | No |
| Miniaturas | Almacenamiento interno de la app | No |
| Progreso de lecciones y racha | Base de datos local de la app | No |
| Ajustes (tema, idioma, pincel) | Almacenamiento local de la app | No |

Si desinstalas la app, esos datos se borran con ella.

## Permisos

La aplicación **no declara ningún permiso**, en particular **no declara `INTERNET`**. Esto significa que la app no
puede abrir conexiones de red, ni siquiera de forma accidental.

El único permiso que aparece en el APK es
`com.pasoatrazo.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, un permiso interno de nivel *signature* que añade
AndroidX para proteger receptores internos en Android 13+. No da acceso a ningún dato y no se le pide al usuario.

## Exportar y compartir

Cuando exportas una imagen:

- En Android 10 o superior los bytes se escriben en la galería del sistema mediante `MediaStore`, en la carpeta
  `Pictures/Paso a Trazo`.
- En Android 7–9 se abre el selector del sistema (SAF) y el archivo se escribe exactamente donde tú elijas.

Cuando compartes, se crea un archivo temporal en la caché interna y se entrega a la app que elijas con un
`content://` de un solo uso. La app no sabe qué haces después con él.

## Comprobación de actualizaciones

La pantalla de ajustes incluye un botón "Buscar actualizaciones" que **abre tu navegador** en la página de
descargas. La app no consulta esa página ni ninguna otra: no tiene permiso de red.

## Menores

La app no recoge datos de nadie, incluidos menores de edad. No hay compras, anuncios ni comunicación externa.

## Cambios

Si una versión futura cambiara algo de esto, se actualizaría este documento y la pantalla *Privacidad* dentro de la
app, y el cambio requeriría un permiso nuevo visible en la instalación.

## Contacto

Abre un issue en el repositorio del proyecto. No hay canal que reciba datos personales.
