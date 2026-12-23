#!/usr/bin/env bash
# Removes the Why1Time module, accessibility service and app, then reboots.
set -euo pipefail

PKG="com.piboh.why1time"
ADB="${ADB:-adb}"

die() {
  echo "ERROR: $*" >&2
  exit 1
}

command -v "$ADB" >/dev/null 2>&1 || die "adb not found. Install Android platform-tools and add adb to PATH."
"$ADB" get-state >/dev/null 2>&1 || die "No adb device. Connect the phone with USB debugging enabled and authorize this PC."

echo "[1/3] Removing the module (approve the root request on the phone)..."
"$ADB" shell "su -c 'rm -rf /data/adb/modules/why1time'"

echo "[2/3] Disabling the accessibility service and uninstalling the app..."
"$ADB" shell settings delete secure enabled_accessibility_services >/dev/null 2>&1 || true
"$ADB" uninstall "$PKG" >/dev/null 2>&1 || true

echo "[3/3] Rebooting to stop the helper..."
"$ADB" reboot
"$ADB" wait-for-device
echo "Done."
