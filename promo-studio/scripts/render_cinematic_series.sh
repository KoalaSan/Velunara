#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/../.." && pwd)
OUT="$ROOT/promo-studio/cinematic-series"
TMP="$OUT/.scenes"
ASSETS="$ROOT/docs/assets"
FONT=/usr/share/fonts/dejavu/DejaVuSans.ttf
[ -f "$FONT" ] || FONT=/usr/share/fonts/ttf-dejavu/DejaVuSans.ttf
mkdir -p "$OUT" "$TMP"
rm -f "$OUT"/*.mp4 "$OUT"/*.png "$OUT"/*.srt "$TMP"/*

card() {
  input=$1; seconds=$2; title=$3; subtitle=$4; output=$5
  ffmpeg -y -loglevel error -loop 1 -i "$input" -f lavfi -i "color=c=0x08131b:s=1080x1920:r=30" \
    -filter_complex "[0:v]scale=620:1102:force_original_aspect_ratio=decrease,setsar=1[screen];[1:v][screen]overlay=230:410,drawbox=x=210:y=390:w=660:h=1142:color=0x2d3e49:t=12,drawbox=x=222:y=402:w=636:h=1118:color=0x0b1115:t=4,drawtext=fontfile=$FONT:text='$title':fontcolor=0xfff4f4f4:fontsize=62:x=64:y=150,drawtext=fontfile=$FONT:text='$subtitle':fontcolor=0xffffb1c8:fontsize=30:x=68:y=235,drawbox=x=64:y=300:w=160:h=5:color=0xffffb1c8:t=fill,drawtext=fontfile=$FONT:text='VELUNARA':fontcolor=0xffb7c8d0:fontsize=26:x=64:y=1780[v]" \
    -map "[v]" -an -c:v libx264 -preset veryfast -crf 18 -pix_fmt yuv420p -t "$seconds" "$output"
}

series() {
  id=$1; duration=$2; title=$3; subtitle=$4; a=$5; b=$6; c=$7
  one=$(awk -v d="$duration" 'BEGIN{printf "%.3f",d/3+0.5}')
  card "$ASSETS/$a" "$one" "$title" "$subtitle" "$TMP/$id-a.mp4"
  card "$ASSETS/$b" "$one" "$title" "$subtitle" "$TMP/$id-b.mp4"
  card "$ASSETS/$c" "$one" "$title" "$subtitle" "$TMP/$id-c.mp4"
  ffmpeg -y -loglevel error -i "$TMP/$id-a.mp4" -i "$TMP/$id-b.mp4" -i "$TMP/$id-c.mp4" \
    -f lavfi -t "$duration" -i "sine=frequency=196:sample_rate=48000,volume=0.03" \
    -filter_complex "[0:v][1:v]xfade=transition=fade:duration=0.5:offset=$(awk -v d="$one" 'BEGIN{printf "%.3f",d-0.5}')[x1];[x1][2:v]xfade=transition=fade:duration=0.5:offset=$(awk -v d="$one" 'BEGIN{printf "%.3f",2*d-1}'),format=yuv420p[v]" \
    -map "[v]" -map 3:a:0 -c:v libx264 -c:a aac -b:a 160k -shortest -movflags +faststart "$OUT/$id.mp4"
  ffmpeg -y -loglevel error -i "$OUT/$id.mp4" -vf "fps=1/5,scale=270:-1,tile=3x2:padding=8:margin=8" -frames:v 1 "$OUT/$id.png"
  cat > "$OUT/$id-es.srt" <<EOF
1
00:00:00,000 --> 00:00:05,000
$title

2
00:00:05,000 --> 00:00:15,000
$subtitle

3
00:00:15,000 --> 00:00:30,000
Velunara · Android independiente
EOF
}

series "02-conoce-velunara" 59 "Así funciona Velunara" "Una experiencia clara con GeckoView" inicio.jpg ajustes.jpg ia.jpg
series "03-diseno" 25 "Diseño que se adapta" "Material 3 Expressive y temas" claro.jpg oscuro.jpg sistema.jpg
series "04-privacidad" 30 "Privacidad visible" "Controles locales y honestos" ajustes.jpg oscuro.jpg sistema.jpg
series "05-extensiones" 30 "Extensiones" "Captura pendiente — sin afirmaciones" ia.jpg ajustes.jpg inicio.jpg
series "06-pestanas" 25 "Más control" "Herramientas y ajustes a tu alcance" inicio.jpg ajustes.jpg claro.jpg
series "07-funciones-ocultas" 30 "Detalles que ayudan" "Una interfaz pensada para Android" ia.jpg inicio.jpg ajustes.jpg
series "08-tutorial-rapido" 45 "Empieza en segundos" "Abre, elige tu tema y navega" inicio.jpg sistema.jpg claro.jpg
series "09-teaser" 15 "Tu ritmo." "Tu navegador." inicio.jpg oscuro.jpg logo.png
series "10-lanzamiento" 20 "Conoce Velunara" "Descarga oficial en GitHub" logo.png inicio.jpg social.png
rm -rf "$TMP"
echo "Serie cinematográfica generada en $OUT"
