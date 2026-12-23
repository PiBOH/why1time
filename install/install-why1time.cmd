@echo off
setlocal EnableExtensions
title Why1Time Installer

rem One-click installer for a rooted Android 12+ device (KernelSU or APatch).
rem Keep Why1Time.apk and Why1Time-module-*.zip in the same folder as this script.

set "PKG=com.piboh.why1time"
set "SERVICE=%PKG%/%PKG%.OverlayService"
set "HERE=%~dp0"
set "APK=%HERE%Why1Time.apk"
set "MODULE="
for %%F in ("%HERE%Why1Time-module-*.zip") do if not defined MODULE set "MODULE=%%~fF"

echo.
echo ============================================================
echo   Why1Time Installer
echo ============================================================
echo.
echo   App package : %PKG%
echo   Folder      : %HERE%
echo.
echo   This will:
echo     1. Install the Why1Time app on the phone
echo     2. Install the Why1Time root module (KernelSU / APatch)
echo     3. Enable the accessibility service and overlay permission
echo     4. Reboot the phone
echo.
echo   Keep the phone unlocked and connected. Approve the root
echo   request on the phone when KernelSU or APatch asks.
echo.
echo ------------------------------------------------------------
echo  Checking files and adb...
echo ------------------------------------------------------------
echo.

if not exist "%APK%" (
  echo   [ERROR] Why1Time.apk is missing.
  echo           Put Why1Time.apk next to this script:
  echo           %HERE%
  goto :fail
)
if not defined MODULE (
  echo   [ERROR] Why1Time-module-*.zip is missing.
  echo           Keep the module zip next to this script:
  echo           %HERE%
  goto :fail
)
echo   OK  App     : %APK%
echo   OK  Module  : %MODULE%
echo.

where adb >nul 2>nul
if errorlevel 1 (
  echo   [ERROR] adb was not found in PATH.
  echo           Install Android platform-tools, add the folder that
  echo           contains adb.exe to PATH, then run this script again.
  goto :fail
)
echo   OK  adb     : found
echo.

echo   Waiting for the phone (USB debugging must be authorized)...
call adb get-state >nul 2>nul
if errorlevel 1 (
  echo   [ERROR] No adb device found.
  echo           Connect the phone by USB, unlock it, enable
  echo           "USB debugging" and tap "Allow" on the phone.
  echo           Then run this script again.
  goto :fail
)
echo   OK  Device  : connected
echo.

echo   Checking root on the phone...
call adb shell "command -v su >/dev/null 2>&1"
if errorlevel 1 (
  echo   [ERROR] No root ^(su^) found on the phone.
  echo           Why1Time needs KernelSU or APatch on an unlocked,
  echo           rooted phone. Stock firmware with a locked bootloader
  echo           cannot run the helper.
  goto :fail
)
echo   OK  Root    : su found
echo.
echo ------------------------------------------------------------
echo  Installing...
echo ------------------------------------------------------------
echo.

echo   [1/6] Installing the Why1Time app...
call adb install -r "%APK%"
if errorlevel 1 goto :fail_step

echo   [2/6] Pushing the root module to the phone...
call adb push "%MODULE%" /data/local/tmp/why1time-module.zip >nul
if errorlevel 1 goto :fail_step

echo   [3/6] Installing the root module...
echo         Approve the root request on the phone if asked.
call adb shell "su -c 'rm -rf /data/adb/modules/why1time && mkdir -p /data/adb/modules/why1time && unzip -o /data/local/tmp/why1time-module.zip -d /data/adb/modules/why1time >/dev/null && chmod -R 0755 /data/adb/modules/why1time && chmod 0644 /data/adb/modules/why1time/module.prop /data/adb/modules/why1time/helper/why1time-helper.jar'"
if errorlevel 1 goto :fail_step

echo   [4/6] Enabling the accessibility service...
call adb shell settings put secure enabled_accessibility_services %SERVICE%
if errorlevel 1 goto :fail_step
call adb shell settings put secure accessibility_enabled 1
if errorlevel 1 goto :fail_step

echo   [5/6] Granting the overlay permission...
call adb shell appops set %PKG% SYSTEM_ALERT_WINDOW allow
if errorlevel 1 goto :fail_step

echo   [6/6] Rebooting the phone to start the helper...
call adb reboot
if errorlevel 1 goto :fail_step
call adb wait-for-device

echo.
echo ============================================================
echo   Why1Time installed
echo ============================================================
echo.
echo   Unlock the phone. Then:
echo     - Long-press the Recents button to open the Why1Time panel.
echo     - A short tap still opens Recents normally.
echo     - With gesture navigation, enable the floating bubble in
echo       the Why1Time app or use the Quick Settings tile.
echo.
echo   If the overlay does not open, open the Why1Time app and check
echo   that "Why1Time overlay" is on in Accessibility settings.
echo.
pause
exit /b 0

:fail_step
echo.
echo   [ERROR] A step failed. Read the message above.
echo           Check the phone screen and the USB cable, then run
echo           this installer again.
goto :fail

:fail
echo.
echo ============================================================
echo   Installation failed
echo ============================================================
echo.
pause
exit /b 1
