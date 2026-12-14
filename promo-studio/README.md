# Velunara Promo Studio

Generador local de vídeos verticales para Velunara. El proyecto no modifica la aplicación Android y usa únicamente capturas reales ya verificadas del repositorio.

## Uso

Desde la raíz del repositorio:

```sh
promo-studio/scripts/render.sh
promo-studio/scripts/validate.sh
```

Los resultados aparecen en `promo-studio/output/`. La versión fuente se lee de `app/build.gradle` y las escenas usan `docs/assets/`.

## Alcance verificado

Las capturas muestran la pantalla de inicio, ajustes, IA y temas claro/oscuro. No hay un dispositivo ADB conectado en este entorno, por lo que no se han grabado nuevas sesiones ni se muestran extensiones o navegación que no estén en las capturas aprobadas.

La narración humana/Piper no se incluye porque no hay una voz autorizada ni un paquete Piper disponible. Se generan guiones y subtítulos editables; los MP4 llevan audio AAC silencioso para que puedan sustituirse por una pista autorizada sin rehacer las escenas.

`scripts/capture.sh` permite tomar una captura de un dispositivo ADB autorizado, pero en este entorno no hay ninguno conectado. Las salidas de `output/` son artefactos locales y están excluidas del historial Git; deben adjuntarse como artefactos de Actions o a una release cuando exista una sesión GitHub con permisos de carga.
