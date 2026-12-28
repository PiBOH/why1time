#!/usr/bin/env bash
# One-click installer for a rooted Android 12+ device (Magisk).
# Keep Why1Time.apk and Why1Time-module-*.zip in the same folder as this script.
# Every failure prints [ERROR] and [SOLUTION].
set -uo pipefail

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

if [ -t 1 ]; then
  BOLD=$'\033[1m'; GREEN=$'\033[32m'; RED=$'\033[31m'; YELLOW=$'\033[33m'; RESET=$'\033[0m'
else
  BOLD=""; GREEN=""; RED=""; YELLOW=""; RESET=""
fi

line() { printf '%s\n' "------------------------------------------------------------"; }
ok() { printf '  %s[ OK ]%s %s\n' "$GREEN" "$RESET" "$*"; }
warn() { printf '  %s[WARN]%s %s\n' "$YELLOW" "$RESET" "$*"; }
step() { printf '\n  %s[%s]%s %s\n' "$BOLD" "$1" "$RESET" "$2"; }
die() {
  printf '\n%s============================================================%s\n' "$RED" "$RESET"
  printf '%s  Installation failed%s\n' "$RED" "$RESET"
  printf '%s============================================================%s\n\n' "$RED" "$RESET"
  printf '  [ERROR] %s\n\n' "$1" >&2
  printf '  [SOLUTION] %s\n\n' "$2" >&2
  printf '  Run this installer again after the fix.\n\n' >&2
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
printf '%s  Why1Time Installer%s\n' "$BOLD" "$RESET"
printf '%s============================================================%s\n\n' "$BOLD" "$RESET"
printf '  App package : %s\n' "$PKG"
printf '  Folder      : %s\n\n' "$HERE"
printf '  This will:\n'
printf '    1. Install the Why1Time app on the phone\n'
printf '    2. Grant the permissions the app needs\n'
printf '    3. Install the Why1Time root module (Magisk)\n'
printf '    4. Reboot the phone\n\n'
printf '  Keep the phone unlocked and connected. On Magisk 31.1 or newer,\n'
printf '  open Magisk, Superuser tab, tap + and enable Shell before running this\n'
printf '  script. On older Magisk, approve the root request on the phone\n'
printf '  when asked.\n\n'
line
printf '  Checking files and adb...\n'
line
printf '\n'

[ -f "$APK" ] || die "Why1Time.apk was not found next to this script." "Extract the whole installer zip first, then run install-why1time.sh from the extracted folder: the APK must sit next to the script."
ok "App     : $APK"
if [ -n "$MODULE" ] && [ -f "$MODULE" ]; then
  ok "Module  : $MODULE"
else
  warn "Module  : Why1Time-module-*.zip not found - needed for the root module"
fi

ADB="$(find_adb || true)"
if [ -z "$ADB" ]; then
  die "adb was not found in PATH or in the usual Android SDK folders." "Install Android SDK Platform-Tools. Download platform-tools from developer.android.com/tools/releases/platform-tools, unzip it, add the folder that contains adb to PATH (or set ANDROID_HOME), then run this script again."
fi
ok "adb     : $ADB"

printf '\n  Waiting for the phone (USB debugging must be authorized)...\n'
STATE="$("$ADB" get-state 2>&1 | tr -d '\r' | head -n1)"
if [ "$STATE" != "device" ]; then
  printf '\n  adb output:\n%s\n\n' "$("$ADB" devices 2>&1 | tr -d '\r')"
  die "No authorized Android phone found over adb." "1. Connect the phone to the PC with a USB data cable. 2. On the phone open Settings, About phone, tap Build number 7 times, open Developer options and enable USB debugging. 3. Unlock the phone and tap Allow on the USB debugging prompt. 4. Run this script again. If the phone shows as offline, unplug and replug the USB cable or run adb kill-server."
fi
ok "Device  : connected"

line
printf '  Installing...\n'
line

step "1/5" "Installing the Why1Time app..."
OUT="$("$ADB" install -r "$APK" 2>&1)"; RC=$?
if [ "$RC" -ne 0 ]; then
  case "$OUT" in
    *INSTALL_FAILED_UPDATE_INCOMPATIBLE*|*INCONSISTENT_CERTIFICATES*|*"signatures do not match"*)
      printf '  NOTE Old Why1Time app has a different signature. Removing it and installing again...\n'
      "$ADB" uninstall "$PKG" >/dev/null 2>&1 || true
      OUT="$("$ADB" install -r "$APK" 2>&1)"; RC=$?
      ;;
    *INSTALL_FAILED_VERSION_DOWNGRADE*)
      printf '  NOTE Installing over a newer Why1Time version...\n'
      OUT="$("$ADB" install -r -d "$APK" 2>&1)"; RC=$?
      ;;
  esac
fi
if [ "$RC" -ne 0 ] || ! printf '%s' "$OUT" | grep -q "Success"; then
  printf '\n  adb output:\n%s\n\n' "$OUT"
  case "$OUT" in
    *INSUFFICIENT_STORAGE*)
      die "Android refused the install: not enough free storage on the phone." "Free at least 200 MB on the phone in Settings, Storage, then run this script again." ;;
    *NO_MATCHING_ABIS*)
      die "Android refused the install: the APK does not fit the phone CPU." "Download the installer zip again from the Releases page; this build supports Android 12 or newer phones with ARM or x86 CPUs." ;;
  esac
  die "adb install failed on the phone." "Unlock the phone and look at its screen: accept any install or Play Protect prompt. Uninstall the old Why1Time app in Settings, Apps, Why1Time, Uninstall, then run this script again. Saved captures in Pictures, Movies and Music are not deleted."
fi
if ! "$ADB" shell pm path "$PKG" 2>/dev/null | tr -d '\r' | grep -q "package:"; then
  die "adb reported success but com.piboh.why1time is not installed on the phone." "Unlock the phone and open Settings, Apps and look for Why1Time. Run this installer again. If it still fails, restart the phone and retry."
fi
ok "Package : $PKG installed"

step "2/5" "Granting the permissions the app needs..."
# Accessibility service: keep other enabled services and add Why1Time.
CUR="$("$ADB" shell settings get secure enabled_accessibility_services 2>/dev/null | tr -d '\r' | head -n1)"
[ "$CUR" = "null" ] && CUR=""
case ":$CUR:" in
  *":$SERVICE:"*) ;;
  *)
    if [ -n "$CUR" ]; then
      CUR="$CUR:$SERVICE"
    else
      CUR="$SERVICE"
    fi
    ;;
esac
"$ADB" shell settings put secure enabled_accessibility_services "$CUR" >/dev/null 2>&1 || die "Could not enable the Why1Time accessibility service." "Unlock the phone, reconnect the USB cable and run this script again. Manual alternative: Settings, Accessibility, Why1Time overlay, On. If the switch is greyed out, open Settings, Apps, Why1Time, three-dot menu, Allow restricted settings first."
"$ADB" shell settings put secure accessibility_enabled 1 >/dev/null 2>&1 || die "Could not turn accessibility on." "Unlock the phone and open Settings, Accessibility once, then run this script again."
# The overlay and bubble use TYPE_ACCESSIBILITY_OVERLAY, so no separate
# overlay permission is needed; only the accessibility service below.
# Android 13+ blocks accessibility for sideloaded apps until restricted settings are allowed.
"$ADB" shell appops set "$PKG" ACCESS_RESTRICTED_SETTINGS allow >/dev/null 2>&1 || true
# Keep the app alive in the background so it stays connected to the helper.
"$ADB" shell cmd appops set "$PKG" RUN_ANY_IN_BACKGROUND allow >/dev/null 2>&1 || true
"$ADB" shell dumpsys deviceidle whitelist "+$PKG" >/dev/null 2>&1 || true

CHK="$("$ADB" shell settings get secure enabled_accessibility_services 2>/dev/null | tr -d '\r')"
case "$CHK" in
  *"$SERVICE"*) ;;
  *) die "The accessibility service did not stay enabled on the phone." "Open Settings, Apps, Why1Time, three-dot menu, Allow restricted settings, then run this script again. Manual alternative: Settings, Accessibility, Why1Time overlay, On." ;;
esac
ok "Accessibility and background permissions granted"

step "3/5" "Checking Magisk and root on the phone..."
# `magisk -c` works from a normal adb shell and prints `<ver>:MAGISK:R (<code>)`.
MAGISK_OUT="$("$ADB" shell "magisk -c" 2>&1)"; RC=$?
if [ "$RC" -ne 0 ] || ! printf '%s' "$MAGISK_OUT" | grep -q "MAGISK"; then
  printf '\n  The app and its permissions are installed, but the capture helper\n'
  printf '  cannot start without Magisk root.\n'
  die "Magisk was not found on the phone. The app is installed, but the Why1Time helper was not." "Why1Time needs Magisk on a phone with an UNLOCKED bootloader. Stock firmware with a locked bootloader cannot run the helper. Steps: 1. Use a phone whose bootloader can be unlocked; unlocking erases its data. 2. Install Magisk by patching the boot image with the Magisk app. If another root method is installed, restore the stock boot image first, then install Magisk. 3. Connect that phone and run this script again. The app on this phone can open, but capture stays disabled until the helper runs."
fi
MAGISK_VER="$(printf '%s' "$MAGISK_OUT" | tr -d '\r' | head -n1)"
ok "Magisk  : $MAGISK_VER"
printf '        Approve Shell root in Magisk if asked.\n'
ROOT_OUT="$("$ADB" shell "su -c 'echo ROOT_OK'" 2>&1)"; RC=$?
if [ "$RC" -ne 0 ] || ! printf '%s' "$ROOT_OUT" | grep -q "ROOT_OK"; then
  printf '\n  adb output:\n%s\n\n' "$ROOT_OUT"
  die "Root access was denied: Magisk is installed, but su did not run as root." "Allow root for the ADB shell in Magisk: Magisk 31.1 or newer: open Magisk, Superuser tab, tap + and enable Shell, then run this script again. Older Magisk: approve the root prompt, or set Superuser access to Apps and ADB. The app and its permissions are already installed."
fi
ok "Root    : su found and allowed"

step "4/5" "Installing the root module..."
if [ -z "$MODULE" ] || [ ! -f "$MODULE" ]; then
  die "Why1Time-module-*.zip is missing from the installer folder, so the root module was not installed." "Extract the whole installer zip again; the module zip must sit next to this script. Then run the script again. The app and its permissions are already installed."
fi
"$ADB" push "$MODULE" /data/local/tmp/why1time-module.zip >/dev/null 2>&1 || die "Could not copy the root module to the phone." "Reconnect the USB cable, unlock the phone and run this script again. If the phone storage is full, free some space first."
printf '        Approve Shell root in Magisk if asked.\n'
# Magisk installs the module through its own installer (staged in
# modules_update until reboot).
MOD_OUT="$("$ADB" shell "su -c 'M=\$(command -v magisk 2>/dev/null); [ x\$M = x ] && M=/data/adb/magisk/magisk; rm -rf /data/adb/modules/why1time /data/adb/modules_update/why1time && \$M --install-module /data/local/tmp/why1time-module.zip'" 2>&1)"; RC=$?
if [ "$RC" -ne 0 ]; then
  printf '\n  adb output:\n%s\n\n' "$MOD_OUT"
  die "The root module could not be installed on the phone." "1. Open Magisk on the phone and allow root for the ADB shell: Magisk 31.1 or newer: Superuser tab, tap + and enable Shell; older Magisk: approve the prompt or set Superuser access to Apps and ADB. 2. Run this script again. You can also install Why1Time-module-*.zip directly in the Magisk app."
fi
CHK_MOD="$("$ADB" shell "su -c 'F=/data/adb/modules/why1time; [ -f \$F/module.prop ] || F=/data/adb/modules_update/why1time; [ -f \$F/module.prop ] && [ -f \$F/helper/why1time-helper.jar ] && echo MODULE_OK'" 2>&1 | tr -d '\r')"
case "$CHK_MOD" in
  *MODULE_OK*) ;;
  *) die "The root module files are missing after installation." "Open Magisk on the phone, allow root for the ADB shell, and run this script again. Check that Magisk is installed and that /data/adb/modules is writable." ;;
esac
ok "Module  : installed"

step "5/5" "Rebooting the phone to start the helper..."
"$ADB" reboot >/dev/null 2>&1 || die "Could not reboot the phone with adb." "Reboot the phone manually now. After it starts, unlock it and open Why1Time."
"$ADB" wait-for-device >/dev/null 2>&1 || die "The phone did not come back after the reboot." "Wait for the phone to finish booting, unlock it, then open Why1Time. If the helper is not connected, check that the Why1Time module is enabled in the Magisk app."
for _ in $(seq 1 30); do
  BOOT="$("$ADB" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')"
  [ "$BOOT" = "1" ] && break
  sleep 2
done
CHK="$("$ADB" shell settings get secure enabled_accessibility_services 2>/dev/null | tr -d '\r')"
case "$CHK" in
  *"$SERVICE"*) ;;
  *) die "The accessibility service is off after the reboot." "Open Settings, Accessibility, Why1Time overlay and turn it on. If the switch is greyed out, open Settings, Apps, Why1Time, three-dot menu, Allow restricted settings first. Then open Why1Time." ;;
esac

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
