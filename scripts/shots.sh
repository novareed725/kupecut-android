#!/usr/bin/env bash
set -x
adb wait-for-device
adb shell settings put global window_animation_scale 0 || true
adb shell settings put global transition_animation_scale 0 || true
adb shell settings put global animator_duration_scale 0 || true
adb shell settings put system font_scale 1.0 || true
adb install -r app/build/outputs/apk/debug/app-debug.apk
python3 scripts/drive.py
ls -la shots
