#!/usr/bin/env bash
# Removes the Why1Time module, accessibility service and app, then reboots.
set -euo pipefail

PKG="com.piboh.why1time"
ADB="${ADB:-adb}"

if [ -t 1 ]; then
  BOLD=$'\033[1m'; GREEN=$'\033[32m'; RED=$'\033[31m'; RESET=$'\033[0m'
else
  BOLD=""; GREEN=""; RED=""; RESET=""
fi

line() { printf '%s\n' "------------------------------------------------------------"; }
ok() { printf '  %s[ OK ]%s %s\n' "$GREEN" "$RESET" "$*"; }
step() { printf '\n  %s[%s]%s %s\n' "$BOLD" "$1" "$RESET" "$2"; }
die() {
  printf '\n%s============================================================%s\n' "$RED" "$RESET"
  printf '%s  Uninstall failed%s\n' "$RED" "$RESET"
  printf '%s============================================================%s\n\n' "$RED" "$RESET"
  printf '  [ERROR] %s\n' "$*" >&2
  printf '\n  Fix the problem above and run this uninstaller again.\n\n' >&2
  exit 1
}

printf '\n%s============================================================%s\n' "$BOLD" "$RESET"
printf '%s  Why1Time Uninstaller%s\n' "$BOLD" "$RESET"
printf '%s============================================================%s\n\n' "$BOLD" "$RESET"
printf '  App package : %s\n\n' "$PKG"
printf '  This will:\n'
printf '    1. Remove the Why1Time root module\n'
printf '    2. Disable the accessibility service and uninstall the app\n'
printf '    3. Reboot the phone to stop the helper\n\n'
printf '  Keep the phone unlocked and connected. Approve the root\n'
printf '  request on the phone when KernelSU or APatch asks.\n\n'
line
printf '  Checking adb...\n'
line
printf '\n'

command -v "$ADB" >/dev/null 2>&1 || die "adb was not found in PATH. Install Android platform-tools, add the folder that contains adb to PATH, then run this script again."
ok "adb : found"

printf '\n  Waiting for the phone (USB debugging must be authorized)...\n'
if ! "$ADB" get-state >/dev/null 2>&1; then
  die "No adb device found. Connect the phone by USB, unlock it, enable \"USB debugging\" and tap \"Allow\" on the phone. Then run this script again."
fi
ok "Device : connected"

line
printf '  Uninstalling...\n'
line

step "1/3" "Removing the root module..."
printf '        Approve the root request on the phone if asked.\n'
"$ADB" shell "su -c 'rm -rf /data/adb/modules/why1time'" || die "The root module could not be removed. Make sure KernelSU or APatch is active and approve the root request."

step "2/3" "Disabling the accessibility service and uninstalling the app..."
"$ADB" shell settings delete secure enabled_accessibility_services >/dev/null 2>&1 || true
"$ADB" uninstall "$PKG" >/dev/null 2>&1 || true

step "3/3" "Rebooting the phone to stop the helper..."
"$ADB" reboot || die "adb reboot failed. Reboot the phone manually."
"$ADB" wait-for-device || die "The phone did not come back after the reboot. Reconnect it."

printf '\n%s============================================================%s\n' "$GREEN" "$RESET"
printf '%s  Why1Time removed%s\n' "$GREEN" "$RESET"
printf '%s============================================================%s\n\n' "$GREEN" "$RESET"
printf '  The phone is rebooting. The module, the accessibility service\n'
printf '  and the Why1Time app are gone.\n\n'
