# Velunara Motion System

Dos intros GIF originales reconstruidas desde sus spritesheets, 18 animaciones vectoriales Lottie y 22 especificaciones de transición nativa. Los JSON Lottie son prototipos generados programáticamente, no renderizados ni probados en el motor Android. La intro vectorial es un símbolo orbital simplificado sin texto; superponer el logotipo oficial existente. Los GIF tienen resolución por fotograma limitada y no son 4K. No usar como bloqueo obligatorio del arranque.

## Integración
- Android 12+: SplashScreen del sistema con icono adaptativo; intro opcional después del primer frame, sin retrasar la navegación. No repetir al volver de segundo plano.
- Compose: usar VelunaraMotion.kt como punto de partida; adaptar paquete y versiones existentes. Los tokens son especificaciones, no implementaciones completas.
- Lottie: usar dependencia lottie-compose compatible con el proyecto, cargar JSON local, iterar solo si el catálogo indica loop y detener al salir de pantalla. Validar visualmente cada JSON antes de publicar.
- Respetar escala de animaciones del sistema, modo reducir movimiento y ahorro de batería; ofrecer desactivación de intro y fondos. No animar continuamente páginas web ni interceptar gestos del motor.
- Estados de error y éxito deben incluir texto accesible, no depender del color ni del movimiento. No ocultar progreso real con animaciones ficticias.
- Validar arranque frío/caliente, navegación atrás, rotación, pestañas, modo privado, TalkBack y rendimiento. Probar en dispositivo real antes de declarar éxito.

Referencias oficiales para consultar durante integración: https://developer.android.com/develop/ui/views/launch/splash-screen ; https://developer.android.com/develop/ui/compose/animation ; https://github.com/airbnb/lottie-android . No se han descargado dependencias externas.
