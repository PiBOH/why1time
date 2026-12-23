#!/usr/bin/env bash
# Local dev build: debug APK + module zip + installer scripts in dist/.
# Release and nightly CI workflows build signed/release variants themselves.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

PYTHON="${PYTHON:-}"
if [ -z "$PYTHON" ]; then
  if command -v python3 >/dev/null 2>&1; then
    PYTHON=python3
  else
    PYTHON=python
  fi
fi

VERSION="$(sed 's/#.*//' version.txt | tr -d '\r' | sed 's/^[[:space:]]*//; s/[[:space:]]*$//' | grep -v '^$' | sed -n 1p)"
VERSION="${VERSION#v}"
if [ -z "$VERSION" ]; then
  echo "version.txt: missing version name" >&2
  exit 1
fi

if [ -z "${ANDROID_HOME:-}" ]; then
  if [ -n "${ANDROID_SDK_ROOT:-}" ]; then
    export ANDROID_HOME="$ANDROID_SDK_ROOT"
  elif [ -d "$HOME/AppData/Local/Android/Sdk" ]; then
    export ANDROID_HOME="$HOME/AppData/Local/Android/Sdk"
  elif [ -d "$HOME/Android/Sdk" ]; then
    export ANDROID_HOME="$HOME/Android/Sdk"
  fi
fi

chmod +x gradlew
./gradlew :app:assembleDebug --no-daemon
bash "$ROOT/tools/build_module.sh"

mkdir -p "$ROOT/dist/installer"
cp "$ROOT/app/build/outputs/apk/debug/app-debug.apk" "$ROOT/dist/Why1Time.apk"
cp "$ROOT/dist/Why1Time.apk" "$ROOT/dist/installer/Why1Time.apk"
cp "$ROOT/dist/Why1Time-module-v${VERSION}.zip" "$ROOT/dist/installer/"
cp "$ROOT/install/install-why1time.sh" "$ROOT/install/install-why1time.cmd" \
   "$ROOT/install/uninstall-why1time.sh" "$ROOT/install/uninstall-why1time.cmd" "$ROOT/dist/"
cp "$ROOT/install/install-why1time.sh" "$ROOT/install/install-why1time.cmd" \
   "$ROOT/install/uninstall-why1time.sh" "$ROOT/install/uninstall-why1time.cmd" "$ROOT/dist/installer/"

OUT="$ROOT/dist/Why1Time-installer-v${VERSION}.zip"
rm -f "$OUT"
"$PYTHON" "$ROOT/tools/zip_dir.py" "$ROOT/dist/installer" "$OUT"
rm -rf "$ROOT/dist/installer"
echo "DIST $ROOT/dist"
