#!/bin/sh
set -eu

ROOT=$(CDPATH= cd -- "$(dirname "$0")/../.." && pwd)
OUT="$ROOT/promo-studio/output"
TMP="$OUT/.scenes"
ASSETS="$ROOT/docs/assets"
VERSION=$(sed -n 's/.*versionName "\([^"]*\)".*/\1/p' "$ROOT/app/build.gradle" | head -1)
FONT=/usr/share/fonts/dejavu/DejaVuSans.ttf

command -v ffmpeg >/dev/null 2>&1 || { echo "FFmpeg no está instalado" >&2; exit 1; }
test -f "$FONT" || FONT=/usr/share/fonts/ttf-dejavu/DejaVuSans.ttf
mkdir -p "$TMP" "$OUT"
rm -f "$TMP"/*.mp4 "$OUT"/*.mp4 "$OUT"/*.srt "$OUT"/*.txt

concat_videos() {
  list=$1
  output=$2
  shift 2
  : > "$list"
  for item in "$@"; do
    printf "file '%s'\n" "$item" >> "$list"
  done
  ffmpeg -y -loglevel error -f concat -safe 0 -i "$list" -c copy "$output"
}

scene() {
  input=$1; seconds=$2; title=$3; subtitle=$4; output=$5
  ffmpeg -y -loglevel error -loop 1 -i "$input" -t "$seconds" \
    -vf "scale=1080:1920:force_original_aspect_ratio=increase,crop=1080:1920,zoompan=z='min(zoom+0.0007,1.08)':d=1:s=1080x1920:fps=30,drawbox=x=0:y=0:w=iw:h=260:color=0x101514cc:t=fill,drawtext=fontfile=$FONT:text='VELUNARA':fontcolor=0xFFE1E5E3:fontsize=54:x=64:y=70,drawtext=fontfile=$FONT:text='$title':fontcolor=0xFFFFB1C8:fontsize=48:x=64:y=136,drawtext=fontfile=$FONT:text='$subtitle':fontcolor=0xFFE1E5E3:fontsize=30:x=64:y=202" \
    -an -c:v libx264 -preset veryfast -crf 20 -pix_fmt yuv420p "$output"
}

audio_mux() {
  video=$1; output=$2
  seconds=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$video")
  ffmpeg -y -loglevel error -i "$video" -f lavfi -t "$seconds" -i anullsrc=channel_layout=stereo:sample_rate=48000 \
    -map 0:v:0 -map 1:a:0 -c:v copy -c:a aac -b:a 128k -shortest "$output"
}

cat > "$OUT/velunara-15s-es.srt" <<EOF
1
00:00:00,000 --> 00:00:05,000
Velunara: tu navegador Android independiente

2
00:00:05,000 --> 00:00:10,000
Material 3 Expressive, temas y privacidad local

3
00:00:10,000 --> 00:00:15,000
Descarga la versión $VERSION en GitHub
EOF

cat > "$OUT/velunara-15s-en.srt" <<EOF
1
00:00:00,000 --> 00:00:05,000
Velunara: your independent Android browser

2
00:00:05,000 --> 00:00:10,000
Material 3 Expressive, themes and local privacy

3
00:00:10,000 --> 00:00:15,000
Download version $VERSION on GitHub
EOF

scene "$ASSETS/inicio.jpg" 5 "Navega a tu manera" "GeckoView + Material 3 Expressive" "$TMP/a1.mp4"
scene "$ASSETS/ajustes.jpg" 5 "Control local" "Privacidad y ajustes claros" "$TMP/a2.mp4"
scene "$ASSETS/oscuro.jpg" 5 "Tu tema" "Claro, oscuro y AMOLED" "$TMP/a3.mp4"
concat_videos "$TMP/a.txt" "$TMP/a.mp4" "$TMP/a1.mp4" "$TMP/a2.mp4" "$TMP/a3.mp4"
audio_mux "$TMP/a.mp4" "$OUT/velunara-15s-es.mp4"
scene "$ASSETS/inicio.jpg" 5 "Navigate your way" "GeckoView + Material 3 Expressive" "$TMP/ae1.mp4"
scene "$ASSETS/ajustes.jpg" 5 "Local control" "Clear privacy settings" "$TMP/ae2.mp4"
scene "$ASSETS/oscuro.jpg" 5 "Your theme" "Light, dark and AMOLED" "$TMP/ae3.mp4"
concat_videos "$TMP/ae.txt" "$TMP/ae.mp4" "$TMP/ae1.mp4" "$TMP/ae2.mp4" "$TMP/ae3.mp4"
audio_mux "$TMP/ae.mp4" "$OUT/velunara-15s-en.mp4"

scene "$ASSETS/inicio.jpg" 6 "Velunara" "Navegación independiente" "$TMP/b1.mp4"
scene "$ASSETS/claro.jpg" 6 "Material 3" "Personalización visual" "$TMP/b2.mp4"
scene "$ASSETS/ajustes.jpg" 6 "Privacidad" "Protección y control" "$TMP/b3.mp4"
scene "$ASSETS/ia.jpg" 6 "Herramientas" "Funciones reales verificadas" "$TMP/b4.mp4"
scene "$ASSETS/oscuro.jpg" 6 "Descárgala" "github.com/KoalaSan/Velunara" "$TMP/b5.mp4"
concat_videos "$TMP/b.txt" "$TMP/b.mp4" "$TMP/b1.mp4" "$TMP/b2.mp4" "$TMP/b3.mp4" "$TMP/b4.mp4" "$TMP/b5.mp4"
audio_mux "$TMP/b.mp4" "$OUT/velunara-30s-reel.mp4"

scene "$ASSETS/inicio.jpg" 10 "Velunara Browser" "Navegación GeckoView" "$TMP/c1.mp4"
scene "$ASSETS/ajustes.jpg" 10 "Privacidad" "Controles y ajustes locales" "$TMP/c2.mp4"
scene "$ASSETS/claro.jpg" 10 "Material 3 Expressive" "Temas adaptables" "$TMP/c3.mp4"
scene "$ASSETS/oscuro.jpg" 10 "AMOLED" "Diseño cómodo en cualquier luz" "$TMP/c4.mp4"
scene "$ASSETS/ia.jpg" 10 "Hecho para Android" "Pestañas, herramientas y GeckoView" "$TMP/c5.mp4"
scene "$ASSETS/inicio.jpg" 10 "Descarga Velunara" "KoalaSan/Velunara · v$VERSION" "$TMP/c6.mp4"
concat_videos "$TMP/c.txt" "$TMP/c.mp4" "$TMP/c1.mp4" "$TMP/c2.mp4" "$TMP/c3.mp4" "$TMP/c4.mp4" "$TMP/c5.mp4" "$TMP/c6.mp4"
audio_mux "$TMP/c.mp4" "$OUT/velunara-60s-demo.mp4"

cp "$OUT/velunara-15s-es.mp4" "$OUT/velunara-no-narration.mp4"
ffmpeg -y -loglevel error -i "$OUT/velunara-15s-es.mp4" -frames:v 1 "$OUT/velunara-thumbnail.png"
cat > "$OUT/social-copy.txt" <<EOF
ES: Velunara es un navegador Android independiente con GeckoView, Material 3 Expressive y controles de privacidad locales. Descarga v$VERSION: https://github.com/KoalaSan/Velunara/releases
EN: Velunara is an independent Android browser with GeckoView, Material 3 Expressive and local privacy controls. Download v$VERSION: https://github.com/KoalaSan/Velunara/releases

#Velunara #Android #Privacy #GeckoView #Material3 #OpenSource
EOF
rm -rf "$TMP"
echo "Vídeos generados en $OUT (versión $VERSION)"
