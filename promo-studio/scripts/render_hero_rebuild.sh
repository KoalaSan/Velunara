#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/../.." && pwd)
OUT="$ROOT/promo-studio/hero-rebuild"
ASSETS="$ROOT/docs/assets"
FONT=/usr/share/fonts/dejavu/DejaVuSans.ttf
[ -f "$FONT" ] || FONT=/usr/share/fonts/ttf-dejavu/DejaVuSans.ttf
mkdir -p "$OUT"
rm -f "$OUT"/*.mp4 "$OUT"/*.png "$OUT"/*.srt

shot() {
  input=$1; title=$2; subtitle=$3; output=$4; grade=${5:-1.0}
  ffmpeg -y -loglevel error -loop 1 -i "$input" \
    -vf "scale=1242:2208:force_original_aspect_ratio=increase,crop=1080:1920:x='(iw-1080)*n/114':y='(ih-1920)*(1-n/114)',eq=contrast=1.02:brightness=$grade:saturation=1.06,fade=t=in:st=0:d=0.25,fade=t=out:st=3.55:d=0.25,drawbox=x=0:y=0:w=iw:h=260:color=0x08131bd8:t=fill,drawtext=fontfile=$FONT:text='$title':fontcolor=0xfff5f5f5:fontsize=58:x=58:y=62,drawtext=fontfile=$FONT:text='$subtitle':fontcolor=0xffffb1c8:fontsize=31:x=62:y=145,drawbox=x=62:y=205:w=180:h=5:color=0xffffb1c8:t=fill" \
    -an -r 30 -c:v libx264 -preset veryfast -crf 18 -pix_fmt yuv420p -t 3.8 "$output"
}

shot "$ASSETS/inicio.jpg" "Abre. Explora." "Velunara para Android" "$OUT/a.mp4" 0.01
shot "$ASSETS/ajustes.jpg" "Control sin ruido" "Privacidad a la vista" "$OUT/b.mp4" -0.01
shot "$ASSETS/oscuro.jpg" "Tu tema, tu ritmo" "Material 3 Expressive" "$OUT/c.mp4" -0.02
ffmpeg -y -loglevel error -i "$OUT/a.mp4" -i "$OUT/b.mp4" -i "$OUT/c.mp4" \
  -f lavfi -t 12 -i "sine=frequency=196:sample_rate=48000,volume=0.025" \
  -filter_complex "[0:v][1:v]xfade=transition=slideleft:duration=0.45:offset=3.35[x1];[x1][2:v]xfade=transition=fadeblack:duration=0.45:offset=6.70,format=yuv420p[v]" \
  -map "[v]" -map 3:a:0 -r 30 -c:v libx264 -c:a aac -b:a 160k -shortest -movflags +faststart "$OUT/velunara-hero-rebuilt-sample.mp4"
ffmpeg -y -loglevel error -i "$OUT/velunara-hero-rebuilt-sample.mp4" -vf "fps=1,scale=270:-1,tile=3x4:padding=8:margin=8" -frames:v 1 "$OUT/velunara-hero-rebuilt-contact.png"
cat > "$OUT/velunara-hero-rebuilt-es.srt" <<'EOF'
1
00:00:00,000 --> 00:00:03,800
Abre. Explora.

2
00:00:03,800 --> 00:00:07,600
Control sin ruido.

3
00:00:07,600 --> 00:00:10,050
Tu tema, tu ritmo.
EOF
rm -f "$OUT/a.mp4" "$OUT/b.mp4" "$OUT/c.mp4"
echo "Muestra reconstruida en $OUT"
