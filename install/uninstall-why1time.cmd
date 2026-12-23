@echo off
rem Removes the Why1Time module, accessibility service and app, then reboots.
setlocal EnableExtensions

set "PKG=com.piboh.why1time"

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

echo [1/3] Removing the module ^(approve the root request on the phone^)...
adb shell "su -c 'rm -rf /data/adb/modules/why1time'" || exit /b 1

echo [2/3] Disabling the accessibility service and uninstalling the app...
adb shell settings delete secure enabled_accessibility_services >nul 2>nul
adb uninstall %PKG% >nul 2>nul

echo [3/3] Rebooting to stop the helper...
adb reboot || exit /b 1
adb wait-for-device
echo Done.
exit /b 0
