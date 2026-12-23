@echo off
rem One-click installer for a rooted Android 12+ device (KernelSU or APatch).
rem Keep Why1Time.apk and Why1Time-module-*.zip in the same folder as this script.
setlocal EnableExtensions

set "PKG=com.piboh.why1time"
set "SERVICE=%PKG%/%PKG%.OverlayService"
set "HERE=%~dp0"
set "APK=%HERE%Why1Time.apk"
set "MODULE="
for %%F in ("%HERE%Why1Time-module-*.zip") do if not defined MODULE set "MODULE=%%~fF"

if not exist "%APK%" (
  echo ERROR: Why1Time.apk not found next to this script.
  exit /b 1
)
if not defined MODULE (
  echo ERROR: Why1Time-module-*.zip not found next to this script.
  exit /b 1
)
where adb >nul 2>nul
if errorlevel 1 (
  echo ERROR: adb not found. Install Android platform-tools and add adb to PATH.
  exit /b 1
)
adb get-state >nul 2>nul
if errorlevel 1 (
  echo ERROR: No adb device. Connect the phone with USB debugging enabled and authorize this PC.
  exit /b 1
)

echo [1/6] Installing Why1Time...
adb install -r "%APK%" || exit /b 1

echo [2/6] Pushing the module...
adb push "%MODULE%" /data/local/tmp/why1time-module.zip >nul || exit /b 1

echo [3/6] Installing the module ^(approve the root request on the phone^)...
adb shell "su -c 'rm -rf /data/adb/modules/why1time && mkdir -p /data/adb/modules/why1time && unzip -o /data/local/tmp/why1time-module.zip -d /data/adb/modules/why1time >/dev/null && chmod -R 0755 /data/adb/modules/why1time && chmod 0644 /data/adb/modules/why1time/module.prop /data/adb/modules/why1time/helper/why1time-helper.jar'" || exit /b 1

echo [4/6] Enabling the accessibility service...
adb shell settings put secure enabled_accessibility_services %SERVICE% || exit /b 1
adb shell settings put secure accessibility_enabled 1 || exit /b 1

echo [5/6] Granting overlay permission...
adb shell appops set %PKG% SYSTEM_ALERT_WINDOW allow || exit /b 1

echo [6/6] Rebooting to start the helper...
adb reboot || exit /b 1
adb wait-for-device

echo Done. Unlock the phone: a long press on the Recents button opens the Why1Time overlay.
exit /b 0
