#!/bin/sh
set -eu

ROOT=$(CDPATH= cd -- "$(dirname "$0")/../.." && pwd)
OUT="$ROOT/promo-studio/campaign-output"
TMP="$OUT/.scenes"
ASSETS="$ROOT/docs/assets"
VERSION=$(sed -n 's/.*versionName "\([^"]*\)".*/\1/p' "$ROOT/app/build.gradle" | head -1)
FONT=/usr/share/fonts/dejavu/DejaVuSans.ttf
[ -f "$FONT" ] || FONT=/usr/share/fonts/ttf-dejavu/DejaVuSans.ttf
command -v ffmpeg >/dev/null 2>&1 || { echo "FFmpeg no está instalado" >&2; exit 1; }
mkdir -p "$OUT" "$TMP"
rm -f "$OUT"/*.mp4 "$OUT"/*.png "$OUT"/*.srt "$OUT"/*.txt "$TMP"/*

scene() {
  input=$1; seconds=$2; title=$3; subtitle=$4; output=$5; direction=${6:-in}
  if [ "$direction" = out ]; then zoom="max(zoom-0.0007,1.0)"; else zoom="min(zoom+0.0007,1.10)"; fi
  ffmpeg -y -loglevel error -loop 1 -i "$input" -t "$seconds" \
    -vf "scale=1080:1920:force_original_aspect_ratio=increase,crop=1080:1920,zoompan=z='$zoom':d=1:s=1080x1920:fps=30,fade=t=in:st=0:d=0.35,fade=t=out:st=$(awk -v d="$seconds" 'BEGIN{print d-0.35}'):d=0.35,drawbox=x=0:y=0:w=iw:h=285:color=0x101514d9:t=fill,drawtext=fontfile=$FONT:text='VELUNARA':fontcolor=0xFFE1E5E3:fontsize=54:x=64:y=70,drawtext=fontfile=$FONT:text='$title':fontcolor=0xFFFFB1C8:fontsize=46:x=64:y=138,drawtext=fontfile=$FONT:text='$subtitle':fontcolor=0xFFE1E5E3:fontsize=30:x=64:y=210" \
    -an -c:v libx264 -preset veryfast -crf 20 -pix_fmt yuv420p "$output"
}

concat_videos() {
  list=$1; output=$2; shift 2; : > "$list"
  for item in "$@"; do printf "file '%s'\n" "$item" >> "$list"; done
  ffmpeg -y -loglevel error -f concat -safe 0 -i "$list" -c copy "$output"
}

audio_mux() {
  video=$1; output=$2; seconds=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$video")
  # Original synthetic ambient bed: no third-party music or voice is embedded.
  ffmpeg -y -loglevel error -i "$video" -f lavfi -t "$seconds" \
    -i "sine=frequency=196:sample_rate=48000,volume=0.035" \
    -f lavfi -t "$seconds" -i "sine=frequency=293.66:sample_rate=48000,volume=0.018" \
    -filter_complex "[1:a][2:a]amix=inputs=2:duration=first:dropout_transition=2,afade=t=in:st=0:d=1,afade=t=out:st=$(awk -v d="$seconds" 'BEGIN{print d-1}'):d=1[a]" \
    -map 0:v:0 -map "[a]" -c:v copy -c:a aac -b:a 160k -shortest "$output"
}

make_video() {
  id=$1; duration=$2; title=$3; subtitle=$4; first=$5; second=$6; third=$7
  s1=$((duration / 3)); s2=$((duration / 3)); s3=$((duration - s1 - s2))
  scene "$ASSETS/$first" "$s1" "$title" "$subtitle" "$TMP/${id}1.mp4" in
  scene "$ASSETS/$second" "$s2" "$title" "$subtitle" "$TMP/${id}2.mp4" out
  scene "$ASSETS/$third" "$s3" "$title" "$subtitle" "$TMP/${id}3.mp4" in
  concat_videos "$TMP/${id}.txt" "$TMP/${id}-raw.mp4" "$TMP/${id}1.mp4" "$TMP/${id}2.mp4" "$TMP/${id}3.mp4"
  audio_mux "$TMP/${id}-raw.mp4" "$OUT/${id}.mp4"
  ffmpeg -y -loglevel error -i "$OUT/${id}.mp4" -frames:v 1 "$OUT/${id}.png"
}

make_video "01-presentacion-oficial" 24 "Tu navegador. Tu ritmo." "Velunara · Android independiente" inicio.jpg oscuro.jpg claro.jpg
make_video "02-asi-funciona" 48 "Así funciona Velunara" "Una experiencia clara con GeckoView" inicio.jpg ajustes.jpg ia.jpg
make_video "03-privacidad" 30 "Privacidad visible" "Controles locales, sin promesas falsas" ajustes.jpg oscuro.jpg sistema.jpg
make_video "04-diseno" 24 "Diseño que se adapta" "Material 3 Expressive y temas dinámicos" claro.jpg oscuro.jpg sistema.jpg
make_video "05-productividad" 36 "Más control, menos fricción" "Herramientas y ajustes a tu alcance" inicio.jpg ia.jpg ajustes.jpg
make_video "06-herramientas" 15 "Herramientas reales" "No mostramos extensiones sin captura verificada" ia.jpg ajustes.jpg inicio.jpg
make_video "07-truco-rapido" 15 "Un cambio rápido" "Elige tu apariencia en segundos" sistema.jpg claro.jpg oscuro.jpg
make_video "08-personaliza" 15 "Hazlo tuyo" "Claro, oscuro o AMOLED" claro.jpg oscuro.jpg sistema.jpg
make_video "09-funcion-destacada" 15 "Tu punto de partida" "Una página de inicio local y rápida" inicio.jpg banner.png logo.png
make_video "10-descarga" 15 "Conoce Velunara" "Descarga oficial · KoalaSan/Velunara" logo.png inicio.jpg social.png

cat > "$OUT/manifest.csv" <<EOF
id,duracion,es,en,estado
01-presentacion-oficial,24,es,en,verificado-con-capturas
02-asi-funciona,48,es,en,verificado-con-capturas
03-privacidad,30,es,en,verificado-con-capturas
04-diseno,24,es,en,verificado-con-capturas
05-productividad,36,es,en,verificado-con-capturas
06-herramientas,15,es,en,reemplaza-extensiones-sin-captura
07-truco-rapido,15,es,en,verificado-con-capturas
08-personaliza,15,es,en,verificado-con-capturas
09-funcion-destacada,15,es,en,verificado-con-capturas
10-descarga,15,es,en,verificado-con-capturas
EOF
cat > "$OUT/README.txt" <<EOF
Campaña Velunara v$VERSION
Vídeos generados con FFmpeg a partir de capturas verificadas del repositorio.
Audio: cama sintética original, sin música ni voz de terceros.
El vídeo 06 no afirma compatibilidad de extensiones: indica que falta una captura real aprobada.
EOF
rm -rf "$TMP"
echo "Campaña generada en $OUT (v$VERSION)"
