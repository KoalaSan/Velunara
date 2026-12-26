# Sistema de diseño Velunara

La fuente de diseño es `Velunara_Design_System.zip`. Las capturas muestran la versión anterior y sirven como referencia para corregir incidencias. Los ejemplos de `design/compose/` orientan la adaptación a los componentes existentes.

- `design/tokens/themes.json` y `layout.json` alimentan `VelunaraDesignTokens.kt`. Ejecuta `python3 scripts/generate_design_tokens.py` al editar los JSON. `--check` comprueba la generación y un contraste mínimo de 4,5:1 para las combinaciones de texto y superficie del paquete.
- `VelunaraExpressiveTheme` aplica la paleta, las formas y la tipografía en Compose y publica colores para las vistas Android y los errores de GeckoView. Las paletas oscuras incorporan los colores exactos del ZIP. Las claras usan el generador Material Color Utilities existente. Material You, AMOLED, la mezcla de paletas, Liquid Glass y la reducción de movimiento se controlan desde las preferencias existentes.
- La navegación, el menú y Ajustes usan vectores `v_*`. El icono de inicio mantiene los formatos adaptativos y expone la variante monocromática en Android 13 y posteriores.
- El onboarding mantiene las acciones bajo la descripción y usa un mínimo de 48 dp. Sus previews usan la paleta real. El diálogo Material compartido distribuye acciones en varias líneas cuando falta espacio.
- Los cinco fondos abstractos del paquete están disponibles localmente en el catálogo, con el atenuado inicial del ZIP y la configuración por perfil. Los fondos que ya estaban guardados conservan su ajuste. Los vídeos nuevos quedan pendientes.
- La integración conserva el motor y los datos. El tema compartido alcanza la biblioteca, las pestañas, los menús, las hojas, los cuadros de diálogo y los errores. El control visual de cada pantalla y los gestos en todos los tamaños requieren pruebas en dispositivo.

## Comprobaciones

`python3 scripts/generate_design_tokens.py --check`, `sh scripts/check_design_rules.sh` y `python3 scripts/check_text_overflow.py --list`.

Los previews de permisos cubren 320, 360, 393, 412, 600 y 840 dp, con escalas de 1 a 2. Son configuraciones para renderizado de desarrollo. Las combinaciones completas de escalas, rotación, IME, TalkBack y pantallas grandes siguen pendientes.

El origen oficial se define en `VelunaraOfficialLinks`. La publicación requiere un remoto independiente verificado y los permisos para distribuir los recursos del paquete.

## Referencias

[Material 3 con Compose](https://developer.android.com/develop/ui/compose/designsystems/material3) · [Ejemplos adaptativos de Android](https://github.com/android/adaptive-apps-samples) · [Android Skills](https://github.com/android/skills)
