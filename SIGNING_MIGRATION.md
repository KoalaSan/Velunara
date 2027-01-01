# Velunara: canal GitHub y migración segura

La nueva instalación de producción usa `es.koalasan.velunara` (namespace de código `com.velunara.browser` conservado), versión 1.2.22/código 45. La beta histórica usa `com.velunara.browser` y una clave de prueba que estuvo en el historial público. No confiar en esa clave para producción ni intentar sustituir/desinstalar automáticamente la app antigua.

1. Abre la instalación antigua y exporta los datos mediante su función Copia de seguridad (marcadores, historial, configuración, inicio y sesión según opciones disponibles). Guarda el archivo en un lugar privado; puede contener historial.
2. Instala la nueva versión **firmada con la clave permanente exclusiva de Velunara**. Ambas aplicaciones pueden coexistir. Importa el archivo en la nueva y comprueba los datos antes de cambiar el navegador predeterminado.
3. Reautentica las cuentas, permisos, accesibilidad, widgets, PWAs y autocompletado según necesidad. Las credenciales y los datos privados de otro sandbox no se copian: las contraseñas precisan su exportación/importación específica, si está disponible. Conserva la instalación original hasta comprobar todo. No se elimina ninguna aplicación o dato.
4. Cada release posterior usa el mismo package y firma, código estrictamente mayor, versionName coherente con la etiqueta GitHub, APK por ABI o universal; GitHub debe informar SHA-256 y tamaño del asset. No utilizar builds debug ni claves antiguas. La aplicación rechaza versiones o firmas incompatibles.

Las comprobaciones de actualización usan únicamente KoalaSan/Velunara, validan el digest publicado por GitHub, la longitud, el package, versión real y certificado de la aplicación instalada. Los redireccionamientos del APK se limitan al asset original y CDN de releases de GitHub. El instalador solo recibe una copia privada verificada por una acción explícita. Los metadatos efímeros de una descarga no se importan en las copias de seguridad.

Ninguna publicación se realiza desde CI de revisión. La firma de producción y la comprobación física de importación/actualización quedan pendientes con el propietario.

Auditoría de los APK públicos (GitHub Actions 53145368895): 1.2.16/código 37 y 1.2.21-test.3/código 44 usan ambos `com.velunara.browser` y certificado Android Debug SHA-256 `4cd34389da387ea8adb649ef266d1fbf58928b93dc1de2e99b215da7e413cce9`. Se verificó el SHA-256 de los dos assets públicos y la identidad del APK, sin leer la clave privada. El historial de Git conserva la antigua clave publicada; no se reutiliza.
