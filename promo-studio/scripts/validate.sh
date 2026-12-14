#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/../.." && pwd)
OUT="$ROOT/promo-studio/output"
command -v ffprobe >/dev/null 2>&1 || { echo "FFprobe no está instalado" >&2; exit 1; }
for file in "$OUT"/*.mp4; do
  [ -f "$file" ] || continue
  duration=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$file")
  width=$(ffprobe -v error -select_streams v:0 -show_entries stream=width -of default=nw=1:nk=1 "$file" | tr -d ',')
  height=$(ffprobe -v error -select_streams v:0 -show_entries stream=height -of default=nw=1:nk=1 "$file" | tr -d ',')
  audio=$(ffprobe -v error -select_streams a:0 -show_entries stream=codec_name -of csv=p=0 "$file" || true)
  awk -v d="$duration" 'BEGIN { if (d < 14 || d > 61) exit 1 }' || { echo "Duración inválida: $file"; exit 1; }
  [ "$width" = 1080 ] && [ "$height" = 1920 ] || { echo "Resolución inválida: $file"; exit 1; }
  [ "$audio" = aac ] || { echo "Audio AAC ausente: $file"; exit 1; }
  echo "OK $(basename "$file"): ${width}x${height}, ${duration}s, AAC"
done
