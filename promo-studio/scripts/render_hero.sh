#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/../.." && pwd)
OUT="$ROOT/promo-studio/hero-film"
ASSETS="$ROOT/docs/assets"
FONT=/usr/share/fonts/dejavu/DejaVuSans.ttf
[ -f "$FONT" ] || FONT=/usr/share/fonts/ttf-dejavu/DejaVuSans.ttf
mkdir -p "$OUT"
rm -f "$OUT"/*.mp4 "$OUT"/*.png "$OUT"/*.srt

card() {
  input=$1; title=$2; subtitle=$3; output=$4
  ffmpeg -y -loglevel error -loop 1 -i "$input" -f lavfi -i "color=c=0x08131b:s=1080x1920:r=30" \
    -filter_complex "[0:v]scale=620:1102:force_original_aspect_ratio=decrease,setsar=1[screen];[1:v][screen]overlay=230:410,drawbox=x=210:y=390:w=660:h=1142:color=0x2d3e49:t=12,drawbox=x=222:y=402:w=636:h=1118:color=0x0b1115:t=4,drawtext=fontfile=$FONT:text='$title':fontcolor=0xfff4f4f4:fontsize=62:x=64:y=150,drawtext=fontfile=$FONT:text='$subtitle':fontcolor=0xffffb1c8:fontsize=30:x=68:y=235,drawbox=x=64:y=300:w=160:h=5:color=0xffffb1c8:t=fill,drawtext=fontfile=$FONT:text='VELUNARA':fontcolor=0xffb7c8d0:fontsize=26:x=64:y=1780[v]" \
    -map "[v]" -an -c:v libx264 -preset veryfast -crf 18 -pix_fmt yuv420p -t 5.4 "$output"
}

card "$ASSETS/inicio.jpg" "Tu navegador." "Tu ritmo." "$OUT/01.mp4"
card "$ASSETS/ajustes.jpg" "Control local." "Ajustes que se entienden." "$OUT/02.mp4"
card "$ASSETS/claro.jpg" "Diseño adaptable." "Material 3 Expressive." "$OUT/03.mp4"
card "$ASSETS/oscuro.jpg" "Tu tema." "Claro, oscuro y AMOLED." "$OUT/04.mp4"
card "$ASSETS/ia.jpg" "Herramientas reales." "Sin inventar funciones." "$OUT/05.mp4"
card "$ASSETS/inicio.jpg" "Velunara." "Android independiente." "$OUT/06.mp4"
ffmpeg -y -loglevel error -i "$OUT/01.mp4" -i "$OUT/02.mp4" -i "$OUT/03.mp4" -i "$OUT/04.mp4" -i "$OUT/05.mp4" -i "$OUT/06.mp4" \
  -f lavfi -t 30 -i "sine=frequency=196:sample_rate=48000,volume=0.03" \
  -filter_complex "[0:v][1:v]xfade=transition=fade:duration=0.5:offset=4.9[x1];[x1][2:v]xfade=transition=fade:duration=0.5:offset=9.8[x2];[x2][3:v]xfade=transition=fade:duration=0.5:offset=14.7[x3];[x3][4:v]xfade=transition=fade:duration=0.5:offset=19.6[x4];[x4][5:v]xfade=transition=fade:duration=0.5:offset=24.5,format=yuv420p[v]" \
  -map "[v]" -map 6:a:0 -c:v libx264 -c:a aac -b:a 160k -shortest -movflags +faststart "$OUT/velunara-hero-film-30s.mp4"
ffmpeg -y -loglevel error -i "$OUT/velunara-hero-film-30s.mp4" -vf "fps=1/5,scale=270:-1,tile=3x2:padding=8:margin=8" -frames:v 1 "$OUT/velunara-hero-film-contact.png"
cat > "$OUT/velunara-hero-film-es.srt" <<'EOF'
1
00:00:00,000 --> 00:00:05,000
Tu navegador. Tu ritmo.

2
00:00:05,000 --> 00:00:15,000
Control local y diseño adaptable.

3
00:00:15,000 --> 00:00:25,000
Temas y herramientas reales.

4
00:00:25,000 --> 00:00:30,000
Descubre Velunara en GitHub.
EOF
rm -f "$OUT"/0[1-6].mp4
echo "Hero Film generado en $OUT"
