#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/../.." && pwd)
OUT="$ROOT/promo-studio/campaign-output"
command -v ffprobe >/dev/null 2>&1 || { echo "FFprobe no está instalado" >&2; exit 1; }
count=0
for file in "$OUT"/*.mp4; do
  [ -f "$file" ] || continue
  duration=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$file")
  width=$(ffprobe -v error -select_streams v:0 -show_entries stream=width -of default=nw=1:nk=1 "$file" | tr -d ',')
  height=$(ffprobe -v error -select_streams v:0 -show_entries stream=height -of default=nw=1:nk=1 "$file" | tr -d ',')
  fps=$(ffprobe -v error -select_streams v:0 -show_entries stream=r_frame_rate -of default=nw=1:nk=1 "$file")
  audio=$(ffprobe -v error -select_streams a:0 -show_entries stream=codec_name -of csv=p=0 "$file" || true)
  awk -v d="$duration" 'BEGIN { if (d < 14 || d > 61) exit 1 }' || { echo "Duración inválida: $file"; exit 1; }
  [ "$width" = 1080 ] && [ "$height" = 1920 ] && [ "$fps" = 30/1 ] && [ "$audio" = aac ] || { echo "Formato inválido: $file"; exit 1; }
  count=$((count + 1)); echo "OK $(basename "$file"): ${width}x${height}, ${duration}s, ${fps}fps, AAC"
done
[ "$count" -eq 10 ] || { echo "Se esperaban 10 vídeos, hay $count"; exit 1; }
echo "Campaña válida: $count vídeos"
