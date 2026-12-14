# Promo Studio 2.0 — selección de herramientas

## Resultado de la investigación

- **FFmpeg/FFmpeg**: elegido para el pipeline local, composición, audio, subtítulos y validación. El proyecto es principalmente LGPL-2.1+, con componentes GPL opcionales; el pipeline usa el binario disponible y registra la procedencia.
- **Blender**: GPL-3.0. Aporta valor para un teléfono 3D real, pero no se instala todavía: no hay modelo de dispositivo con licencia verificada ni render GPU disponible. La muestra usa una composición 2D controlada para no fingir un modelo 3D.
- **Remotion**: viable para una siguiente iteración, pero su licencia actual es source-available: individuos y equipos pequeños pueden usarlo gratis, mientras organizaciones mayores necesitan licencia de empresa. No se añade dependencia hasta confirmar la situación del proyecto.
- **Maestro**: reservado para recorridos reales cuando haya un dispositivo/emulador ADB autorizado. No se anuncian grabaciones que no se hayan capturado.
- **Piper**: repositorio original archivado y con licencia MIT; no hay voz ni modelo autorizado instalado en este entorno. Se deja una pista editable para voz humana y una versión sin narración.
- **awesome-video-editing**: se utilizó como índice de herramientas y licencias; no se descargaron recursos de terceros sin revisar la licencia individual.

## Decisión artística

Se conserva el branding real de Velunara y las capturas aprobadas. La muestra usa fondo de estudio, dispositivo enmarcado, fundidos motivados y texto fuera de la UI. Esto corrige los problemas detectados en el contacto del render anterior: zoom repetitivo, textos superpuestos y ausencia de jerarquía.

## Limitaciones verificadas

- No hay emulador ni dispositivo ADB conectado; no se pueden grabar recorridos nuevos.
- No hay música, efectos ni voz con licencia verificada; la muestra usa una cama sintética original de FFmpeg.
- No se crea una demo de extensiones: la pieza correspondiente indicará que falta una captura real aprobada.
