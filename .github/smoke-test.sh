#!/usr/bin/env bash
# Installs the debug APK the way a sideload would and checks that the app stays up.
set -euo pipefail
APK=app/build/outputs/apk/debug/app-debug.apk
adb install "$APK"
adb logcat -c
adb shell am start -W -n com.nexus.control/.MainActivity
sleep 8
if adb logcat -d -b crash | grep -q "com.nexus.control"; then
  adb logcat -d -b crash
  exit 1
fi
adb shell pidof com.nexus.control
echo "Install and launch OK"
