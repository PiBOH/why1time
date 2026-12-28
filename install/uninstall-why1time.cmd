@echo off
setlocal EnableExtensions EnableDelayedExpansion
title Why1Time Uninstaller

rem Removes the Why1Time module, accessibility service and app, then reboots.
rem Every failure prints [ERROR] and [SOLUTION]; the window always pauses.

set "PKG=com.piboh.why1time"
set "SERVICE=%PKG%/%PKG%.OverlayService"
set "ADB="
set "LOGFILE=%TEMP%\why1time-uninstall.log"
set "ERR_MSG="
set "SOL_MSG="

echo.
echo ============================================================
echo   Why1Time Uninstaller
echo ============================================================
echo.
echo   App package : %PKG%
echo.
echo   This will:
echo     1. Remove the Why1Time root module when the phone is rooted
echo     2. Disable the Why1Time accessibility service and uninstall the app
echo     3. Reboot the phone to stop the helper
echo.
echo   Keep the phone unlocked and connected.
echo.
echo ------------------------------------------------------------
echo  Checking adb...
echo ------------------------------------------------------------
echo.

for %%A in (adb.exe) do set "ADB=%%~$PATH:A"
if not defined ADB if defined ANDROID_HOME if exist "%ANDROID_HOME%\platform-tools\adb.exe" set "ADB=%ANDROID_HOME%\platform-tools\adb.exe"
if not defined ADB if defined ANDROID_SDK_ROOT if exist "%ANDROID_SDK_ROOT%\platform-tools\adb.exe" set "ADB=%ANDROID_SDK_ROOT%\platform-tools\adb.exe"
if not defined ADB if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if not defined ADB if exist "%USERPROFILE%\Android\Sdk\platform-tools\adb.exe" set "ADB=%USERPROFILE%\Android\Sdk\platform-tools\adb.exe"
if not defined ADB if exist "C:\platform-tools\adb.exe" set "ADB=C:\platform-tools\adb.exe"
if not defined ADB if exist "C:\adb\adb.exe" set "ADB=C:\adb\adb.exe"
if not defined ADB (
  set "ERR_MSG=adb was not found in PATH or in the usual Android SDK folders."
  set "SOL_MSG=Install Android SDK Platform-Tools. Download platform-tools from developer.android.com/tools/releases/platform-tools, unzip it to C:\platform-tools, then run this script again: it finds C:\platform-tools\adb.exe automatically. Alternatively add the folder that contains adb.exe to PATH and reopen this window."
  goto :fail
)
echo   OK  adb    : %ADB%
echo.

echo   Waiting for the phone (USB debugging must be authorized)...
call "%ADB%" get-state >"%LOGFILE%" 2>&1
set "STATE="
for /f "usebackq delims=" %%S in ("%LOGFILE%") do set "STATE=%%S"
if /i not "!STATE!"=="device" (
  call "%ADB%" devices >>"%LOGFILE%" 2>&1
  echo.
  echo   adb output:
  type "%LOGFILE%"
  echo.
  set "ERR_MSG=No authorized Android phone found over adb."
  set "SOL_MSG=1. Connect the phone to the PC with a USB data cable. 2. On the phone enable Developer options and USB debugging. 3. Unlock the phone and tap Allow on the USB debugging prompt. 4. Run this script again."
  goto :fail
)
echo   OK  Device : connected
echo.
echo ------------------------------------------------------------
echo  Uninstalling...
echo ------------------------------------------------------------
echo.

echo   [1/3] Checking root and removing the root module...
set "HAS_ROOT=0"
call "%ADB%" shell "command -v su >/dev/null 2>&1" >nul 2>&1
if errorlevel 1 (
  echo   NOTE No root on the phone: no module to remove.
) else (
  set "HAS_ROOT=1"
  echo         Approve the root request on the phone if asked.
  call "%ADB%" shell "su -c 'rm -rf /data/adb/modules/why1time /data/adb/modules_update/why1time'" >"%LOGFILE%" 2>&1
  if errorlevel 1 (
    echo   adb output:
    type "%LOGFILE%"
    set "ERR_MSG=The root module could not be removed from the phone."
    set "SOL_MSG=Open Magisk on the phone and allow root for the ADB shell: Magisk 31.1 or newer: Superuser tab, tap + and enable Shell; older Magisk: approve the prompt or set Superuser access to Apps and ADB. Or remove the Why1Time module in the Magisk app, then run this uninstaller again."
    goto :fail
  )
  echo   OK  Module removed
)

echo   [2/3] Disabling the accessibility service and uninstalling the app...
rem Remove only Why1Time from the accessibility services list.
set "A11Y="
for /f "usebackq delims=" %%A in (`call "%ADB%" shell settings get secure enabled_accessibility_services 2^>nul`) do set "A11Y=%%A"
if "!A11Y!"=="null" set "A11Y="
set "NEW_A11Y="
if defined A11Y (
  for %%S in ("!A11Y::=" "!") do (
    if /i not "%%~S"=="%SERVICE%" (
      if defined NEW_A11Y (
        set "NEW_A11Y=!NEW_A11Y!:%%~S"
      ) else (
        set "NEW_A11Y=%%~S"
      )
    )
  )
)
if defined NEW_A11Y (
  call "%ADB%" shell settings put secure enabled_accessibility_services "!NEW_A11Y!" >"%LOGFILE%" 2>&1
) else (
  call "%ADB%" shell settings delete secure enabled_accessibility_services >"%LOGFILE%" 2>&1
)
if errorlevel 1 (
  set "ERR_MSG=Could not update the accessibility settings on the phone."
  set "SOL_MSG=Open Settings, Accessibility, Why1Time overlay and turn it off manually, then run this uninstaller again."
  goto :fail
)
call "%ADB%" uninstall %PKG% >"%LOGFILE%" 2>&1
if errorlevel 1 (
  findstr /I /C:"DELETE_FAILED_INTERNAL_ERROR" /C:"Unknown package" /C:"not installed" "%LOGFILE%" >nul 2>&1
  if errorlevel 1 (
    echo   adb output:
    type "%LOGFILE%"
    set "ERR_MSG=The Why1Time app could not be uninstalled."
    set "SOL_MSG=Unlock the phone and uninstall Why1Time manually in Settings, Apps, Why1Time, Uninstall, then run this uninstaller again."
    goto :fail
  )
  echo   NOTE Why1Time app was not installed.
) else (
  echo   OK  App uninstalled
)
echo.

echo   [3/3] Rebooting the phone to stop the helper...
if "!HAS_ROOT!"=="1" (
  call "%ADB%" reboot >"%LOGFILE%" 2>&1
  if errorlevel 1 (
    set "ERR_MSG=Could not reboot the phone with adb."
    set "SOL_MSG=Reboot the phone manually now to stop the helper."
    goto :fail
  )
  call "%ADB%" wait-for-device >"%LOGFILE%" 2>&1
  if errorlevel 1 (
    set "ERR_MSG=The phone did not come back after the reboot."
    set "SOL_MSG=Wait for the phone to finish booting. The module and the app are removed."
    goto :fail
  )
) else (
  echo   NOTE No reboot needed: the helper was not installed.
)
echo.

echo ============================================================
echo   Why1Time removed
echo ============================================================
echo.
echo   The module, the accessibility service and the Why1Time app
echo   are gone.
echo.
pause
exit /b 0

:fail
echo.
echo ============================================================
echo   Uninstall failed
echo ============================================================
echo.
echo   [ERROR] %ERR_MSG%
echo.
echo   [SOLUTION] %SOL_MSG%
echo.
echo   Run this uninstaller again after the fix.
echo.
pause
exit /b 1
