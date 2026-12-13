# Auditoría de Ajustes

Fecha: 2026-12-13

## Evidencia automatizada

- `scripts/settings_audit.py`: 354 candidatos de texto literal en Compose dentro de Ajustes.
- `scripts/i18n_inventory.py`: 2.672 claves base; español sin claves ausentes, pero 754 claves ausentes en cada uno de los otros locales auditados.
- `scripts/check_text_overflow.py`: 0 textos dinámicos sin límite detectados por la regla actual.

Los literales son candidatos, no traducciones automáticas: se deben revisar nombres propios, URLs,
identificadores de modelos y terminología técnica antes de externalizarlos.

## Corregido en esta pasada

- Buscador de idiomas: placeholder, borrar búsqueda y estado seleccionado localizados.
- Página de movimiento: título de App Icon & Intro y textos de los diálogos de formas/desenfoque externalizados.
- Se añadieron recursos en inglés y español para esas cadenas.

## Pendiente por grupos

1. Índice de búsqueda de Ajustes (`PetalSettingsSearchIndex.kt`), que aún contiene descripciones en inglés.
2. Pantallas de privacidad, descargas, pestañas, actualizador y bloqueo: externalizar literales por pantalla.
3. Completar traducciones reales de locales distintos de español sin copiar el inglés como solución final.
4. Recorrer físicamente cada categoría en tamaños pequeño y grande y registrar controles que no respondan.

## Recorrido físico del dispositivo (2026-12-13)

Se abrió cada categoría visible del centro de Ajustes en la versión instalada 1.2.0. Se inspeccionaron controles seguros sin activar claves, sincronización, bloqueo, aplicaciones externas, subida de diagnósticos ni acciones destructivas.

Funcionamiento y navegación comprobados: tema/paleta, tipografía, Liquid Glass, icono e inicio, selector de idioma, movimiento, privacidad, buscador/página de inicio, accesibilidad, multimedia, descargas, pestañas, varios y actualizaciones/diagnóstico.

Gaps observados realmente en pantalla:

- Cuenta y sincronización: la mayor parte de títulos y descripciones siguen en inglés.
- Extensiones: Installed/Explore/Tweaks y descripciones de complementos en inglés.
- Bloqueo de la aplicación: estado, protección y autenticación en inglés.
- Apariencia: descripciones de tema, vista previa tipográfica, Liquid Glass y estilo de inicio contienen inglés.
- Actualizaciones/diagnóstico: descripción de informes de fallos y parte del canal en inglés.
- Selector de buscador y barra de direcciones: descripciones y muchas opciones en inglés.
- Accesibilidad: Haptics y la vista previa de fuentes en inglés.
- Multimedia: se observó `Huele continuamente transmisiones...`; debe ser `Detecta continuamente transmisiones...`.

No se ejecutó ninguna acción destructiva ni se introdujeron credenciales. La navegación de Ajustes es accesible; el problema restante es cobertura de recursos y textos hardcodeados.
