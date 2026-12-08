#!/usr/bin/env bash
# نسخة سريعة: الشاشة الرئيسية + فورم الوحدة + القايمة المنسدلة + جدول قطع وحدة واحدة.
set -x
adb wait-for-device
adb shell settings put global window_animation_scale 0 || true
adb shell settings put global transition_animation_scale 0 || true
adb shell settings put global animator_duration_scale 0 || true
adb shell settings put system font_scale 1.0 || true
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
FAST=1 python3 scripts/drive.py
adb logcat -d -b crash > shots/crash.txt || true
ls -la shots
