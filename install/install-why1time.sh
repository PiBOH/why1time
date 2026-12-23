#!/usr/bin/env bash
# One-click installer for a rooted Android 12+ device (KernelSU or APatch).
# Keep Why1Time.apk and Why1Time-module-*.zip in the same folder as this script.
set -euo pipefail

PKG="com.piboh.why1time"
SERVICE="$PKG/$PKG.OverlayService"
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
APK="$HERE/Why1Time.apk"
MODULE=""
for f in "$HERE"/Why1Time-module-*.zip; do
  if [ -f "$f" ]; then
    MODULE="$f"
    break
  fi
done
ADB="${ADB:-adb}"

die() {
  echo "ERROR: $*" >&2
  exit 1
}

[ -f "$APK" ] || die "Why1Time.apk not found next to this script ($HERE)"
[ -n "$MODULE" ] && [ -f "$MODULE" ] || die "Why1Time-module-*.zip not found next to this script ($HERE)"
command -v "$ADB" >/dev/null 2>&1 || die "adb not found. Install Android platform-tools and add adb to PATH."
"$ADB" get-state >/dev/null 2>&1 || die "No adb device. Connect the phone with USB debugging enabled and authorize this PC."

echo "[1/6] Installing Why1Time..."
"$ADB" install -r "$APK"

echo "[2/6] Pushing the module..."
"$ADB" push "$MODULE" /data/local/tmp/why1time-module.zip >/dev/null

echo "[3/6] Installing the module (approve the root request on the phone)..."
"$ADB" shell "su -c 'rm -rf /data/adb/modules/why1time && mkdir -p /data/adb/modules/why1time && unzip -o /data/local/tmp/why1time-module.zip -d /data/adb/modules/why1time >/dev/null && chmod -R 0755 /data/adb/modules/why1time && chmod 0644 /data/adb/modules/why1time/module.prop /data/adb/modules/why1time/helper/why1time-helper.jar'"

echo "[4/6] Enabling the accessibility service..."
"$ADB" shell settings put secure enabled_accessibility_services "$SERVICE"
"$ADB" shell settings put secure accessibility_enabled 1

echo "[5/6] Granting overlay permission..."
"$ADB" shell appops set "$PKG" SYSTEM_ALERT_WINDOW allow

echo "[6/6] Rebooting to start the helper..."
"$ADB" reboot
"$ADB" wait-for-device

echo "Done. Unlock the phone: a long press on the Recents button opens the Why1Time overlay."
