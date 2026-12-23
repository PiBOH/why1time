@echo off
setlocal EnableExtensions
title Why1Time Uninstaller

rem Removes the Why1Time module, accessibility service and app, then reboots.

set "PKG=com.piboh.why1time"

echo.
echo ============================================================
echo   Why1Time Uninstaller
echo ============================================================
echo.
echo   App package : %PKG%
echo.
echo   This will:
echo     1. Remove the Why1Time root module
echo     2. Disable the accessibility service and uninstall the app
echo     3. Reboot the phone to stop the helper
echo.
echo   Keep the phone unlocked and connected. Approve the root
echo   request on the phone when KernelSU or APatch asks.
echo.
echo ------------------------------------------------------------
echo  Checking adb...
echo ------------------------------------------------------------
echo.

where adb >nul 2>nul
if errorlevel 1 (
  echo   [ERROR] adb was not found in PATH.
  echo           Install Android platform-tools, add the folder that
  echo           contains adb.exe to PATH, then run this script again.
  goto :fail
)
echo   OK  adb : found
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
echo   OK  Device : connected
echo.
echo ------------------------------------------------------------
echo  Uninstalling...
echo ------------------------------------------------------------
echo.

echo   [1/3] Removing the root module...
echo         Approve the root request on the phone if asked.
call adb shell "su -c 'rm -rf /data/adb/modules/why1time'"
if errorlevel 1 goto :fail_step

echo   [2/3] Disabling the accessibility service and uninstalling the app...
call adb shell settings delete secure enabled_accessibility_services >nul 2>nul
call adb uninstall %PKG% >nul 2>nul

echo   [3/3] Rebooting the phone to stop the helper...
call adb reboot
if errorlevel 1 goto :fail_step
call adb wait-for-device

echo.
echo ============================================================
echo   Why1Time removed
echo ============================================================
echo.
echo   The phone is rebooting. The module, the accessibility service
echo   and the Why1Time app are gone.
echo.
pause
exit /b 0

:fail_step
echo.
echo   [ERROR] A step failed. Read the message above.
echo           Check the phone screen and the USB cable, then run
echo           this uninstaller again.
goto :fail

:fail
echo.
echo ============================================================
echo   Uninstall failed
echo ============================================================
echo.
pause
exit /b 1
