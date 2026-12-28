@echo off
setlocal EnableExtensions EnableDelayedExpansion
title Why1Time Installer

rem One-click installer for a rooted Android 12+ device (Magisk).
rem Keep Why1Time.apk and Why1Time-module-*.zip in the same folder as this script.
rem Every failure prints [ERROR] and [SOLUTION]; the window always pauses.

set "PKG=com.piboh.why1time"
set "SERVICE=%PKG%/%PKG%.OverlayService"
set "HERE=%~dp0"
set "APK=%HERE%Why1Time.apk"
set "MODULE="
for %%F in ("%HERE%Why1Time-module-*.zip") do if not defined MODULE set "MODULE=%%~fF"
set "ADB="
set "LOGFILE=%TEMP%\why1time-install.log"
set "ERR_MSG="
set "SOL_MSG="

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
echo     2. Grant the permissions the app needs
echo     3. Install the Why1Time root module (Magisk)
echo     4. Reboot the phone
echo.
echo   Keep the phone unlocked and connected. On Magisk 31.1 or newer,
echo   open Magisk, Superuser tab, tap + and enable Shell before running
echo   this script. On older Magisk, approve the root request on the
echo   phone when asked.
echo.
echo ------------------------------------------------------------
echo  Checking files and adb...
echo ------------------------------------------------------------
echo.

if not exist "%APK%" (
  set "ERR_MSG=Why1Time.apk was not found next to this script."
  set "SOL_MSG=Extract the whole installer zip first: right-click the zip, Extract All, then run install-why1time.cmd from the extracted folder. If you run the script directly from inside the zip, Windows extracts only the script and the APK is missing."
  goto :fail
)
echo   OK  App     : %APK%
if defined MODULE (
  echo   OK  Module  : %MODULE%
) else (
  echo   WARN Module  : Why1Time-module-*.zip not found - needed for the root module
)
echo.

rem Find adb: PATH first, then the usual Android SDK folders.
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
echo   OK  adb     : %ADB%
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
  set "SOL_MSG=1. Connect the phone to the PC with a USB data cable. 2. On the phone open Settings, About phone, tap Build number 7 times, open Developer options and enable USB debugging. 3. Unlock the phone and tap Allow on the USB debugging prompt. 4. Run this script again. If the phone shows as offline, unplug and replug the USB cable or run adb kill-server."
  goto :fail
)
echo   OK  Device  : connected
echo.
echo ------------------------------------------------------------
echo  Installing...
echo ------------------------------------------------------------
echo.

echo   [1/5] Installing the Why1Time app...
call "%ADB%" install -r "%APK%" >"%LOGFILE%" 2>&1
if not errorlevel 1 goto :install_check
findstr /I /C:"INSTALL_FAILED_UPDATE_INCOMPATIBLE" /C:"INCONSISTENT_CERTIFICATES" /C:"signatures do not match" "%LOGFILE%" >nul 2>&1
if not errorlevel 1 goto :install_signature_retry
findstr /I /C:"INSTALL_FAILED_VERSION_DOWNGRADE" "%LOGFILE%" >nul 2>&1
if not errorlevel 1 goto :install_downgrade_retry
goto :install_failed

:install_signature_retry
echo   NOTE Old Why1Time app has a different signature. Removing it and installing again...
call "%ADB%" uninstall %PKG% >"%LOGFILE%" 2>&1
call "%ADB%" install -r "%APK%" >"%LOGFILE%" 2>&1
if not errorlevel 1 goto :install_check
goto :install_failed

:install_downgrade_retry
echo   NOTE Installing over a newer Why1Time version...
call "%ADB%" install -r -d "%APK%" >"%LOGFILE%" 2>&1
if not errorlevel 1 goto :install_check
goto :install_failed

:install_check
findstr /I /C:"Success" "%LOGFILE%" >nul 2>&1
if errorlevel 1 goto :install_failed
call "%ADB%" shell pm path %PKG% >"%LOGFILE%" 2>&1
findstr /I /C:"package:" "%LOGFILE%" >nul 2>&1
if errorlevel 1 (
  set "ERR_MSG=adb reported success but com.piboh.why1time is not installed on the phone."
  set "SOL_MSG=Unlock the phone and open Settings, Apps and look for Why1Time. Run this installer again. If it still fails, restart the phone and retry."
  goto :fail
)
echo   OK  Package : %PKG% installed
echo.

echo   [2/5] Granting the permissions the app needs...
rem Accessibility service: keep other enabled services and add Why1Time.
set "A11Y="
for /f "usebackq delims=" %%A in (`call "%ADB%" shell settings get secure enabled_accessibility_services 2^>nul`) do set "A11Y=%%A"
if "!A11Y!"=="null" set "A11Y="
echo !A11Y! | findstr /I /C:"%SERVICE%" >nul 2>&1
if not errorlevel 1 goto :a11y_put
if defined A11Y (
  set "A11Y=!A11Y!:%SERVICE%"
) else (
  set "A11Y=%SERVICE%"
)
:a11y_put
call "%ADB%" shell settings put secure enabled_accessibility_services "!A11Y!" >"%LOGFILE%" 2>&1
if errorlevel 1 (
  set "ERR_MSG=Could not enable the Why1Time accessibility service."
  set "SOL_MSG=Unlock the phone, reconnect the USB cable and run this script again. Manual alternative: Settings, Accessibility, Why1Time overlay, On. If the switch is greyed out, open Settings, Apps, Why1Time, three-dot menu, Allow restricted settings first."
  goto :fail
)
call "%ADB%" shell settings put secure accessibility_enabled 1 >>"%LOGFILE%" 2>&1
if errorlevel 1 (
  set "ERR_MSG=Could not turn accessibility on."
  set "SOL_MSG=Unlock the phone and open Settings, Accessibility once, then run this script again."
  goto :fail
)
rem The overlay and bubble use TYPE_ACCESSIBILITY_OVERLAY, so no separate
rem overlay permission is needed; only the accessibility service below.
rem Android 13+ blocks accessibility for sideloaded apps until restricted settings are allowed.
call "%ADB%" shell appops set %PKG% ACCESS_RESTRICTED_SETTINGS allow >>"%LOGFILE%" 2>&1
rem Keep the app alive in the background so it stays connected to the helper.
call "%ADB%" shell cmd appops set %PKG% RUN_ANY_IN_BACKGROUND allow >>"%LOGFILE%" 2>&1
call "%ADB%" shell dumpsys deviceidle whitelist +%PKG% >>"%LOGFILE%" 2>&1

set "CHK="
for /f "usebackq delims=" %%A in (`call "%ADB%" shell settings get secure enabled_accessibility_services 2^>nul`) do set "CHK=%%A"
echo !CHK! | findstr /I /C:"%SERVICE%" >nul 2>&1
if errorlevel 1 (
  set "ERR_MSG=The accessibility service did not stay enabled on the phone."
  set "SOL_MSG=Open Settings, Apps, Why1Time, three-dot menu, Allow restricted settings, then run this script again. Manual alternative: Settings, Accessibility, Why1Time overlay, On."
  goto :fail
)
echo   OK  Accessibility and background permissions granted
echo.

echo   [3/5] Checking Magisk and root on the phone...
call "%ADB%" shell "magisk -c" >"%LOGFILE%" 2>&1
findstr /I /C:"MAGISK" "%LOGFILE%" >nul 2>&1
if errorlevel 1 (
  echo.
  echo   The app and its permissions are installed, but the capture helper
  echo   cannot start without Magisk root.
  set "ERR_MSG=Magisk was not found on the phone. The app is installed, but the Why1Time helper was not."
  set "SOL_MSG=Why1Time needs Magisk on a phone with an UNLOCKED bootloader. Stock firmware with a locked bootloader cannot run the helper. Steps: 1. Use a phone whose bootloader can be unlocked; unlocking erases its data. 2. Install Magisk by patching the boot image with the Magisk app. If another root method is installed, restore the stock boot image first, then install Magisk. 3. Connect that phone and run this script again. The app on this phone can open, but capture stays disabled until the helper runs."
  goto :fail
)
set "MAGISK_VER="
for /f "usebackq delims=" %%V in ("%LOGFILE%") do if not defined MAGISK_VER set "MAGISK_VER=%%V"
echo   OK  Magisk  : !MAGISK_VER!
echo         Approve Shell root in Magisk if asked.
call "%ADB%" shell "su -c 'echo ROOT_OK'" >"%LOGFILE%" 2>&1
findstr /I /C:"ROOT_OK" "%LOGFILE%" >nul 2>&1
if errorlevel 1 (
  echo   adb output:
  type "%LOGFILE%"
  echo.
  set "ERR_MSG=Root access was denied: Magisk is installed, but su did not run as root."
  set "SOL_MSG=Allow root for the ADB shell in Magisk: Magisk 31.1 or newer: open Magisk, Superuser tab, tap + and enable Shell, then run this script again. Older Magisk: approve the root prompt, or set Superuser access to Apps and ADB. The app and its permissions are already installed."
  goto :fail
)
echo   OK  Root    : su found and allowed
echo.

echo   [4/5] Installing the root module...
if not defined MODULE (
  set "ERR_MSG=Why1Time-module-*.zip is missing from the installer folder, so the root module was not installed."
  set "SOL_MSG=Extract the whole installer zip again; the module zip must sit next to this script. Then run the script again. The app and its permissions are already installed."
  goto :fail
)
call "%ADB%" push "%MODULE%" /data/local/tmp/why1time-module.zip >"%LOGFILE%" 2>&1
if errorlevel 1 (
  echo   adb output:
  type "%LOGFILE%"
  set "ERR_MSG=Could not copy the root module to the phone."
  set "SOL_MSG=Reconnect the USB cable, unlock the phone and run this script again. If the phone storage is full, free some space first."
  goto :fail
)
echo         Approve Shell root in Magisk if asked.
rem Magisk installs the module through its own installer (staged in
rem modules_update until reboot).
call "%ADB%" shell "su -c 'M=$(command -v magisk 2>/dev/null); [ x$M = x ] && M=/data/adb/magisk/magisk; rm -rf /data/adb/modules/why1time /data/adb/modules_update/why1time && $M --install-module /data/local/tmp/why1time-module.zip'" >"%LOGFILE%" 2>&1
if errorlevel 1 (
  echo   adb output:
  type "%LOGFILE%"
  set "ERR_MSG=The root module could not be installed on the phone."
  set "SOL_MSG=1. Open Magisk on the phone and allow root for the ADB shell: Magisk 31.1 or newer: Superuser tab, tap + and enable Shell; older Magisk: approve the prompt or set Superuser access to Apps and ADB. 2. Run this script again. You can also install Why1Time-module-*.zip directly in the Magisk app."
  goto :fail
)
call "%ADB%" shell "su -c 'F=/data/adb/modules/why1time; [ -f $F/module.prop ] || F=/data/adb/modules_update/why1time; [ -f $F/module.prop ] && [ -f $F/helper/why1time-helper.jar ] && echo MODULE_OK'" >"%LOGFILE%" 2>&1
findstr /I /C:"MODULE_OK" "%LOGFILE%" >nul 2>&1
if errorlevel 1 (
  set "ERR_MSG=The root module files are missing after installation."
  set "SOL_MSG=Open Magisk on the phone, allow root for the ADB shell, and run this script again. Check that Magisk is installed and that /data/adb/modules is writable."
  goto :fail
)
echo   OK  Module  : installed
echo.

echo   [5/5] Rebooting the phone to start the helper...
call "%ADB%" reboot >"%LOGFILE%" 2>&1
if errorlevel 1 (
  set "ERR_MSG=Could not reboot the phone with adb."
  set "SOL_MSG=Reboot the phone manually now. After it starts, unlock it and open Why1Time."
  goto :fail
)
call "%ADB%" wait-for-device >"%LOGFILE%" 2>&1
if errorlevel 1 (
  set "ERR_MSG=The phone did not come back after the reboot."
  set "SOL_MSG=Wait for the phone to finish booting, unlock it, then open Why1Time. If the helper is not connected, check that the Why1Time module is enabled in the Magisk app."
  goto :fail
)
set /a BOOT_TRIES=0
:wait_boot
call "%ADB%" shell getprop sys.boot_completed >"%LOGFILE%" 2>&1
findstr /C:"1" "%LOGFILE%" >nul 2>&1
if not errorlevel 1 goto :booted
set /a BOOT_TRIES+=1
if %BOOT_TRIES% GEQ 30 goto :booted
ping -n 3 127.0.0.1 >nul
goto :wait_boot

:booted
set "CHK="
for /f "usebackq delims=" %%A in (`call "%ADB%" shell settings get secure enabled_accessibility_services 2^>nul`) do set "CHK=%%A"
echo !CHK! | findstr /I /C:"%SERVICE%" >nul 2>&1
if errorlevel 1 (
  set "ERR_MSG=The accessibility service is off after the reboot."
  set "SOL_MSG=Open Settings, Accessibility, Why1Time overlay and turn it on. If the switch is greyed out, open Settings, Apps, Why1Time, three-dot menu, Allow restricted settings first. Then open Why1Time."
  goto :fail
)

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

:install_failed
echo.
echo   adb output:
type "%LOGFILE%"
echo.
findstr /I /C:"INSUFFICIENT_STORAGE" "%LOGFILE%" >nul 2>&1
if not errorlevel 1 (
  set "ERR_MSG=Android refused the install: not enough free storage on the phone."
  set "SOL_MSG=Free at least 200 MB on the phone in Settings, Storage, then run this script again."
  goto :fail
)
findstr /I /C:"NO_MATCHING_ABIS" "%LOGFILE%" >nul 2>&1
if not errorlevel 1 (
  set "ERR_MSG=Android refused the install: the APK does not fit the phone CPU."
  set "SOL_MSG=Download the installer zip again from the Releases page; this build supports Android 12 or newer phones with ARM or x86 CPUs."
  goto :fail
)
set "ERR_MSG=adb install failed on the phone."
set "SOL_MSG=Unlock the phone and look at its screen: accept any install or Play Protect prompt. Uninstall the old Why1Time app in Settings, Apps, Why1Time, Uninstall, then run this script again. Saved captures in Pictures, Movies and Music are not deleted."
goto :fail

:fail
echo.
echo ============================================================
echo   Installation failed
echo ============================================================
echo.
echo   [ERROR] %ERR_MSG%
echo.
echo   [SOLUTION] %SOL_MSG%
echo.
echo   Run this installer again after the fix.
echo.
pause
exit /b 1
