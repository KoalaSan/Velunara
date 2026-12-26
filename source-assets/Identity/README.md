# Velunara — identidad visual
Original generado a partir de las dos referencias del usuario. El símbolo SVG es una reinterpretación simplificada, no una vectorización exacta del original. Las variantes son propuestas de color, no temas completos de la aplicación.
## Integración
Copiar android/res a app/src/main/res del módulo real, fusionando recursos. En application del manifest usar android:icon="@mipmap/velunara_launcher" y android:roundIcon="@mipmap/velunara_launcher_round". Revisar activity-alias existentes. Configurar SplashScreen con @drawable/velunara_splash y fondo @color/velunara_icon_background; no introducir retrasos artificiales. No cambiar applicationId ni firma. El icono promocional original conserva texto y brillo; el launcher usa símbolo sin texto para legibilidad. Las referencias son solo inspiración, no redistribuirlas en la app.
## Fuentes
- https://developer.android.com/develop/ui/compose/system/icon_design_adaptive
- https://developer.android.com/develop/ui/views/launch/splash-screen/
- https://developer.android.com/studio/write/image-asset-studio
- https://github.com/android/compose-samples (referencia para UI; verificar licencias antes de reutilizar)
## Límites
Recursos generados y comprobados estructuralmente; no compilados contra el repositorio real. No incluye vídeos ni código fuente del navegador. Verificar disponibilidad de marca y derechos antes de publicación.
