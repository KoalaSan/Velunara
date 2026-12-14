#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/../.." && pwd)
OUT="$ROOT/promo-studio/campaign-output"
cat > "$OUT/campaign-copy.txt" <<'EOF'
VELUNARA — CAMPAÑA CINEMATOGRÁFICA

01 Presentación oficial — Tu navegador. Tu ritmo.
02 Así funciona Velunara — Una experiencia clara con GeckoView.
03 Privacidad — Controles locales y honestos.
04 Diseño — Material 3 Expressive y temas dinámicos.
05 Productividad — Herramientas y ajustes a tu alcance.
06 Herramientas — Sustituye la demo de extensiones hasta disponer de una captura aprobada.
07 Truco rápido — Cambia la apariencia en segundos.
08 Personaliza — Claro, oscuro o AMOLED.
09 Función destacada — Página de inicio local y rápida.
10 Descarga — KoalaSan/Velunara.

CTA: https://github.com/KoalaSan/Velunara/releases
Hashtags: #Velunara #Android #Privacy #GeckoView #Material3 #OpenSource
EOF
for f in 01-presentacion-oficial 02-asi-funciona 03-privacidad 04-diseno 05-productividad 06-herramientas 07-truco-rapido 08-personaliza 09-funcion-destacada 10-descarga; do
  cat > "$OUT/$f-es.srt" <<EOF
1
00:00:00,000 --> 00:00:04,000
Velunara — navegador Android independiente

2
00:00:04,000 --> 00:00:10,000
Material 3 Expressive · GeckoView · controles locales

3
00:00:10,000 --> 00:00:15,000
Descubre Velunara en GitHub
EOF
  cat > "$OUT/$f-en.srt" <<EOF
1
00:00:00,000 --> 00:00:04,000
Velunara — independent Android browser

2
00:00:04,000 --> 00:00:10,000
Material 3 Expressive · GeckoView · local controls

3
00:00:10,000 --> 00:00:15,000
Discover Velunara on GitHub
EOF
done
echo "Metadatos y subtítulos de campaña escritos en $OUT"
