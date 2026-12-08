#!/usr/bin/env bash
set -x
adb wait-for-device
adb shell settings put global window_animation_scale 0 || true
adb shell settings put global transition_animation_scale 0 || true
adb shell settings put global animator_duration_scale 0 || true
adb shell settings put system font_scale 1.0 || true
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
python3 "${SCRIPT:-scripts/drive.py}"
adb logcat -d -b crash > shots/crash.txt || true

# صفحات الـPDF نفسها: بنحوّل الملفات اللي اتسحبت من التنزيلات لصور
mkdir -p shots/pdf-pages
if ! command -v pdftoppm >/dev/null 2>&1; then
  sudo apt-get update -qq >/dev/null 2>&1 || true
  sudo apt-get install -y -qq poppler-utils >/dev/null 2>&1 || true
fi
shopt -s nullglob
for f in shots/downloads/*.pdf; do
  base=$(basename "$f" .pdf)
  pdftoppm -r 100 -png -f 1 -l 8 "$f" "shots/pdf-pages/${base}-p" || true
done
ls -la shots/pdf-pages || true

ls -la shots
