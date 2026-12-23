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

if [ -t 1 ]; then
  BOLD=$'\033[1m'; GREEN=$'\033[32m'; RED=$'\033[31m'; YELLOW=$'\033[33m'; RESET=$'\033[0m'
else
  BOLD=""; GREEN=""; RED=""; YELLOW=""; RESET=""
fi

line() { printf '%s\n' "------------------------------------------------------------"; }
ok() { printf '  %s[ OK ]%s %s\n' "$GREEN" "$RESET" "$*"; }
step() { printf '\n  %s[%s]%s %s\n' "$BOLD" "$1" "$RESET" "$2"; }
die() {
  printf '\n%s============================================================%s\n' "$RED" "$RESET"
  printf '%s  Installation failed%s\n' "$RED" "$RESET"
  printf '%s============================================================%s\n\n' "$RED" "$RESET"
  printf '  [ERROR] %s\n' "$*" >&2
  printf '\n  Fix the problem above and run this installer again.\n\n' >&2
  exit 1
}

printf '\n%s============================================================%s\n' "$BOLD" "$RESET"
printf '%s  Why1Time Installer%s\n' "$BOLD" "$RESET"
printf '%s============================================================%s\n\n' "$BOLD" "$RESET"
printf '  App package : %s\n' "$PKG"
printf '  Folder      : %s\n\n' "$HERE"
printf '  This will:\n'
printf '    1. Install the Why1Time app on the phone\n'
printf '    2. Install the Why1Time root module (KernelSU / APatch)\n'
printf '    3. Enable the accessibility service and overlay permission\n'
printf '    4. Reboot the phone\n\n'
printf '  Keep the phone unlocked and connected. Approve the root\n'
printf '  request on the phone when KernelSU or APatch asks.\n\n'
line
printf '  Checking files and adb...\n'
line
printf '\n'

[ -f "$APK" ] || die "Why1Time.apk is missing. Put Why1Time.apk next to this script ($HERE)."
[ -n "$MODULE" ] && [ -f "$MODULE" ] || die "Why1Time-module-*.zip is missing. Keep the module zip next to this script ($HERE)."
ok "App     : $APK"
ok "Module  : $MODULE"

command -v "$ADB" >/dev/null 2>&1 || die "adb was not found in PATH. Install Android platform-tools, add the folder that contains adb to PATH, then run this script again."
ok "adb     : found"

printf '\n  Waiting for the phone (USB debugging must be authorized)...\n'
if ! "$ADB" get-state >/dev/null 2>&1; then
  die "No adb device found. Connect the phone by USB, unlock it, enable \"USB debugging\" and tap \"Allow\" on the phone. Then run this script again."
fi
ok "Device  : connected"

printf '\n  Checking root on the phone...\n'
"$ADB" shell "command -v su >/dev/null 2>&1" || die "No root (su) found on the phone. Why1Time needs KernelSU or APatch on an unlocked, rooted phone. Stock firmware with a locked bootloader cannot run the helper."
ok "Root    : su found"

line
printf '  Installing...\n'
line

step "1/6" "Installing the Why1Time app..."
"$ADB" install -r "$APK" || die "adb install failed. Read the message above and check the phone."

step "2/6" "Pushing the root module to the phone..."
"$ADB" push "$MODULE" /data/local/tmp/why1time-module.zip >/dev/null || die "adb push failed. Check the USB cable and try again."

step "3/6" "Installing the root module..."
printf '        Approve the root request on the phone if asked.\n'
"$ADB" shell "su -c 'rm -rf /data/adb/modules/why1time && mkdir -p /data/adb/modules/why1time && unzip -o /data/local/tmp/why1time-module.zip -d /data/adb/modules/why1time >/dev/null && chmod -R 0755 /data/adb/modules/why1time && chmod 0644 /data/adb/modules/why1time/module.prop /data/adb/modules/why1time/helper/why1time-helper.jar'" || die "The root module could not be installed. Make sure KernelSU or APatch is active and approve the root request."

step "4/6" "Enabling the accessibility service..."
"$ADB" shell settings put secure enabled_accessibility_services "$SERVICE" || die "Could not enable the accessibility service."
"$ADB" shell settings put secure accessibility_enabled 1 || die "Could not enable accessibility."

step "5/6" "Granting the overlay permission..."
"$ADB" shell appops set "$PKG" SYSTEM_ALERT_WINDOW allow || die "Could not grant the overlay permission."

step "6/6" "Rebooting the phone to start the helper..."
"$ADB" reboot || die "adb reboot failed. Reboot the phone manually."
"$ADB" wait-for-device || die "The phone did not come back after the reboot. Reconnect it and open the Why1Time app."

printf '\n%s============================================================%s\n' "$GREEN" "$RESET"
printf '%s  Why1Time installed%s\n' "$GREEN" "$RESET"
printf '%s============================================================%s\n\n' "$GREEN" "$RESET"
printf '  Unlock the phone. Then:\n'
printf '    - Long-press the Recents button to open the Why1Time panel.\n'
printf '    - A short tap still opens Recents normally.\n'
printf '    - With gesture navigation, enable the floating bubble in\n'
printf '      the Why1Time app or use the Quick Settings tile.\n\n'
printf '  If the overlay does not open, open the Why1Time app and check\n'
printf '  that "Why1Time overlay" is on in Accessibility settings.\n\n'
