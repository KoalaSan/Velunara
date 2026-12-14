#!/bin/sh
set -eu

ROOT=$(CDPATH= cd -- "$(dirname "$0")/../.." && pwd)
DEST="$ROOT/promo-studio/captures"
if ! command -v adb >/dev/null 2>&1; then
  echo "ADB no está instalado; se conservan las capturas verificadas de docs/assets." >&2
  exit 2
fi
devices=$(adb devices | awk 'NR > 1 && $2 == "device" { count++ } END { print count + 0 }')
if [ "$devices" -eq 0 ]; then
  echo "No hay un dispositivo/emulador ADB autorizado. No se generan capturas nuevas." >&2
  exit 3
fi
mkdir -p "$DEST"
adb exec-out screencap -p > "$DEST/device-screen.png"
echo "Captura guardada en $DEST/device-screen.png; úsala solo tras revisar que no contenga datos personales."
