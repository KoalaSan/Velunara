#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/../.." && pwd)
OUT="$ROOT/promo-studio/studio-sample"
ASSETS="$ROOT/docs/assets"
FONT=/usr/share/fonts/dejavu/DejaVuSans.ttf
[ -f "$FONT" ] || FONT=/usr/share/fonts/ttf-dejavu/DejaVuSans.ttf
mkdir -p "$OUT"
rm -f "$OUT"/*.mp4 "$OUT"/*.png

card() {
  input=$1; title=$2; subtitle=$3; output=$4
  ffmpeg -y -loglevel error -loop 1 -i "$input" -t 3.4 -f lavfi -i "color=c=0x08131b:s=1080x1920:r=30" \
    -filter_complex "[0:v]scale=620:1102:force_original_aspect_ratio=decrease,setsar=1[screen];[1:v][screen]overlay=230:410,drawbox=x=210:y=390:w=660:h=1142:color=0x2d3e49:t=12,drawbox=x=222:y=402:w=636:h=1118:color=0x0b1115:t=4,drawtext=fontfile=$FONT:text='$title':fontcolor=0xfff4f4f4:fontsize=62:x=64:y=150,drawtext=fontfile=$FONT:text='$subtitle':fontcolor=0xffffb1c8:fontsize=30:x=68:y=235,drawbox=x=64:y=300:w=160:h=5:color=0xffffb1c8:t=fill,drawtext=fontfile=$FONT:text='VELUNARA':fontcolor=0xffb7c8d0:fontsize=26:x=64:y=1780[v]" \
    -map "[v]" -an -c:v libx264 -preset veryfast -crf 18 -pix_fmt yuv420p -t 3.4 "$output"
}

card "$ASSETS/inicio.jpg" "Tu navegador." "Tu ritmo." "$OUT/hero-a.mp4"
card "$ASSETS/ajustes.jpg" "Control local." "Ajustes que se entienden." "$OUT/hero-b.mp4"
card "$ASSETS/oscuro.jpg" "Tu tema." "Velunara para Android." "$OUT/hero-c.mp4"
ffmpeg -y -loglevel error -i "$OUT/hero-a.mp4" -i "$OUT/hero-b.mp4" -i "$OUT/hero-c.mp4" \
  -f lavfi -t 10 -i "sine=frequency=196:sample_rate=48000,volume=0.03" \
  -filter_complex "[0:v][1:v]xfade=transition=fade:duration=0.45:offset=2.95[x1];[x1][2:v]xfade=transition=fade:duration=0.45:offset=5.90,format=yuv420p[v]" \
  -map "[v]" -map 3:a:0 -c:v libx264 -c:a aac -b:a 160k -shortest -movflags +faststart "$OUT/hero-sample-10s.mp4"
ffmpeg -y -loglevel error -i "$OUT/hero-sample-10s.mp4" -vf "fps=1,scale=270:-1,tile=3x4:padding=8:margin=8" -frames:v 1 "$OUT/hero-contact.png"
rm -f "$OUT/hero-a.mp4" "$OUT/hero-b.mp4" "$OUT/hero-c.mp4"
echo "Muestra renderizada en $OUT/hero-sample-10s.mp4"
