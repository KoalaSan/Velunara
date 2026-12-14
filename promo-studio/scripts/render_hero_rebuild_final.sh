#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/../.." && pwd)
OUT="$ROOT/promo-studio/hero-rebuild"
ASSETS="$ROOT/docs/assets"
FONT=/usr/share/fonts/dejavu/DejaVuSans.ttf
[ -f "$FONT" ] || FONT=/usr/share/fonts/ttf-dejavu/DejaVuSans.ttf
mkdir -p "$OUT/.final"
rm -f "$OUT/.final"/*.mp4 "$OUT/velunara-hero-rebuilt-30s.mp4" "$OUT/velunara-hero-rebuilt-30s-contact.png" "$OUT/velunara-hero-rebuilt-30s-es.srt"

shot() {
  input=$1; seconds=$2; title=$3; subtitle=$4; output=$5; grade=$6
  ffmpeg -y -loglevel error -loop 1 -i "$input" \
    -vf "scale=1242:2208:force_original_aspect_ratio=increase,crop=1080:1920:x='(iw-1080)*n/162':y='(ih-1920)*(1-n/162)',eq=contrast=1.02:brightness=$grade:saturation=1.06,fade=t=in:st=0:d=0.25,fade=t=out:st=5.15:d=0.25,drawbox=x=0:y=0:w=iw:h=260:color=0x08131bd8:t=fill,drawtext=fontfile=$FONT:text='$title':fontcolor=0xfff5f5f5:fontsize=58:x=58:y=62,drawtext=fontfile=$FONT:text='$subtitle':fontcolor=0xffffb1c8:fontsize=31:x=62:y=145,drawbox=x=62:y=205:w=180:h=5:color=0xffffb1c8:t=fill" \
    -an -r 30 -c:v libx264 -preset veryfast -crf 18 -pix_fmt yuv420p -t "$seconds" "$output"
}

shot "$ASSETS/inicio.jpg" 5.4 "Abre. Explora." "Velunara para Android" "$OUT/.final/01.mp4" 0.01
shot "$ASSETS/ajustes.jpg" 5.4 "Control sin ruido" "Privacidad a la vista" "$OUT/.final/02.mp4" -0.01
shot "$ASSETS/claro.jpg" 5.4 "Diseño adaptable" "Material 3 Expressive" "$OUT/.final/03.mp4" 0.02
shot "$ASSETS/oscuro.jpg" 5.4 "Tu tema" "Claro, oscuro y AMOLED" "$OUT/.final/04.mp4" -0.02
shot "$ASSETS/ia.jpg" 5.4 "Herramientas reales" "Sin inventar funciones" "$OUT/.final/05.mp4" -0.01
shot "$ASSETS/inicio.jpg" 5.4 "Velunara" "Android independiente" "$OUT/.final/06.mp4" 0.01
ffmpeg -y -loglevel error -i "$OUT/.final/01.mp4" -i "$OUT/.final/02.mp4" -i "$OUT/.final/03.mp4" -i "$OUT/.final/04.mp4" -i "$OUT/.final/05.mp4" -i "$OUT/.final/06.mp4" \
  -f lavfi -t 30 -i "sine=frequency=196:sample_rate=48000,volume=0.025" \
  -filter_complex "[0:v][1:v]xfade=transition=slideleft:duration=0.5:offset=4.9[x1];[x1][2:v]xfade=transition=fade:duration=0.5:offset=9.8[x2];[x2][3:v]xfade=transition=fadeblack:duration=0.5:offset=14.7[x3];[x3][4:v]xfade=transition=slideup:duration=0.5:offset=19.6[x4];[x4][5:v]xfade=transition=fade:duration=0.5:offset=24.5,format=yuv420p[v]" \
  -map "[v]" -map 6:a:0 -r 30 -c:v libx264 -c:a aac -b:a 160k -shortest -movflags +faststart "$OUT/velunara-hero-rebuilt-30s.mp4"
ffmpeg -y -loglevel error -i "$OUT/velunara-hero-rebuilt-30s.mp4" -vf "fps=1/5,scale=270:-1,tile=3x2:padding=8:margin=8" -frames:v 1 "$OUT/velunara-hero-rebuilt-30s-contact.png"
cat > "$OUT/velunara-hero-rebuilt-30s-es.srt" <<'EOF'
1
00:00:00,000 --> 00:00:05,000
Abre. Explora.

2
00:00:05,000 --> 00:00:10,000
Control sin ruido.

3
00:00:10,000 --> 00:00:15,000
Diseño adaptable.

4
00:00:15,000 --> 00:00:20,000
Tu tema.

5
00:00:20,000 --> 00:00:25,000
Herramientas reales.

6
00:00:25,000 --> 00:00:30,000
Velunara · Android independiente.
EOF
rm -rf "$OUT/.final"
echo "Hero final reconstruido en $OUT"
