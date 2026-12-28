#!/usr/bin/env bash
# Removes the Why1Time module, accessibility service and app, then reboots.
# Every failure prints [ERROR] and [SOLUTION].
set -uo pipefail

PKG="com.piboh.why1time"
SERVICE="$PKG/$PKG.OverlayService"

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
  printf '  [ERROR] %s\n\n' "$1" >&2
  printf '  [SOLUTION] %s\n\n' "$2" >&2
  printf '  Run this uninstaller again after the fix.\n\n' >&2
  exit 1
}

find_adb() {
  if [ -n "${ADB:-}" ] && command -v "$ADB" >/dev/null 2>&1; then
    command -v "$ADB"
    return 0
  fi
  if command -v adb >/dev/null 2>&1; then
    command -v adb
    return 0
  fi
  for candidate in \
    "${ANDROID_HOME:-}/platform-tools/adb" \
    "${ANDROID_SDK_ROOT:-}/platform-tools/adb" \
    "$HOME/Android/Sdk/platform-tools/adb" \
    "$HOME/AppData/Local/Android/Sdk/platform-tools/adb" \
    "/c/platform-tools/adb.exe" \
    "/c/adb/adb.exe"; do
    if [ -n "$candidate" ] && [ -x "$candidate" ]; then
      printf '%s\n' "$candidate"
      return 0
    fi
  done
  return 1
}

printf '\n%s============================================================%s\n' "$BOLD" "$RESET"
printf '%s  Why1Time Uninstaller%s\n' "$BOLD" "$RESET"
printf '%s============================================================%s\n\n' "$BOLD" "$RESET"
printf '  App package : %s\n\n' "$PKG"
printf '  This will:\n'
printf '    1. Remove the Why1Time root module when the phone is rooted\n'
printf '    2. Disable the Why1Time accessibility service and uninstall the app\n'
printf '    3. Reboot the phone to stop the helper\n\n'
printf '  Keep the phone unlocked and connected.\n\n'
line
printf '  Checking adb...\n'
line
printf '\n'

ADB="$(find_adb || true)"
if [ -z "$ADB" ]; then
  die "adb was not found in PATH or in the usual Android SDK folders." "Install Android SDK Platform-Tools. Download platform-tools from developer.android.com/tools/releases/platform-tools, unzip it, add the folder that contains adb to PATH (or set ANDROID_HOME), then run this script again."
fi
ok "adb    : $ADB"

printf '\n  Waiting for the phone (USB debugging must be authorized)...\n'
STATE="$("$ADB" get-state 2>&1 | tr -d '\r' | head -n1)"
if [ "$STATE" != "device" ]; then
  printf '\n  adb output:\n%s\n\n' "$("$ADB" devices 2>&1 | tr -d '\r')"
  die "No authorized Android phone found over adb." "1. Connect the phone to the PC with a USB data cable. 2. On the phone enable Developer options and USB debugging. 3. Unlock the phone and tap Allow on the USB debugging prompt. 4. Run this script again."
fi
ok "Device : connected"

line
printf '  Uninstalling...\n'
line

step "1/3" "Checking root and removing the root module..."
HAS_ROOT=0
if ! "$ADB" shell "command -v su >/dev/null 2>&1"; then
  printf '  NOTE No root on the phone: no module to remove.\n'
else
  HAS_ROOT=1
  printf '        Approve the root request on the phone if asked.\n'
  MOD_OUT="$("$ADB" shell "su -c 'rm -rf /data/adb/modules/why1time /data/adb/modules_update/why1time'" 2>&1)"; RC=$?
  if [ "$RC" -ne 0 ]; then
    printf '\n  adb output:\n%s\n\n' "$MOD_OUT"
    die "The root module could not be removed from the phone." "Open Magisk on the phone and allow root for the ADB shell: Magisk 31.1 or newer: Superuser tab, tap + and enable Shell; older Magisk: approve the prompt or set Superuser access to Apps and ADB. Or remove the Why1Time module in the Magisk app, then run this uninstaller again."
  fi
  ok "Module removed"
fi

step "2/3" "Disabling the accessibility service and uninstalling the app..."
# Remove only Why1Time from the accessibility services list.
CUR="$("$ADB" shell settings get secure enabled_accessibility_services 2>/dev/null | tr -d '\r' | head -n1)"
[ "$CUR" = "null" ] && CUR=""
NEW=""
if [ -n "$CUR" ]; then
  IFS=':' read -r -a PARTS <<< "$CUR"
  for part in "${PARTS[@]}"; do
    [ -z "$part" ] && continue
    [ "$part" = "$SERVICE" ] && continue
    if [ -n "$NEW" ]; then
      NEW="$NEW:$part"
    else
      NEW="$part"
    fi
  done
fi
if [ -n "$NEW" ]; then
  "$ADB" shell settings put secure enabled_accessibility_services "$NEW" >/dev/null 2>&1 || die "Could not update the accessibility settings on the phone." "Open Settings, Accessibility, Why1Time overlay and turn it off manually, then run this uninstaller again."
else
  "$ADB" shell settings delete secure enabled_accessibility_services >/dev/null 2>&1 || die "Could not update the accessibility settings on the phone." "Open Settings, Accessibility, Why1Time overlay and turn it off manually, then run this uninstaller again."
fi
UN_OUT="$("$ADB" uninstall "$PKG" 2>&1)"; RC=$?
if [ "$RC" -ne 0 ]; then
  case "$UN_OUT" in
    *DELETE_FAILED_INTERNAL_ERROR*|*"Unknown package"*|*"not installed"*)
      printf '  NOTE Why1Time app was not installed.\n' ;;
    *)
      printf '\n  adb output:\n%s\n\n' "$UN_OUT"
      die "The Why1Time app could not be uninstalled." "Unlock the phone and uninstall Why1Time manually in Settings, Apps, Why1Time, Uninstall, then run this uninstaller again." ;;
  esac
else
  ok "App uninstalled"
fi

step "3/3" "Rebooting the phone to stop the helper..."
if [ "$HAS_ROOT" = "1" ]; then
  "$ADB" reboot >/dev/null 2>&1 || die "Could not reboot the phone with adb." "Reboot the phone manually now to stop the helper."
  "$ADB" wait-for-device >/dev/null 2>&1 || die "The phone did not come back after the reboot." "Wait for the phone to finish booting. The module and the app are removed."
else
  printf '  NOTE No reboot needed: the helper was not installed.\n'
fi

printf '\n%s============================================================%s\n' "$GREEN" "$RESET"
printf '%s  Why1Time removed%s\n' "$GREEN" "$RESET"
printf '%s============================================================%s\n\n' "$GREEN" "$RESET"
printf '  The module, the accessibility service and the Why1Time app\n'
printf '  are gone.\n\n'
