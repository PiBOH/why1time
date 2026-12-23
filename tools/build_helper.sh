#!/usr/bin/env bash
# Builds helper/build/why1time-helper.jar (dex) from helper/src + version.txt.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

read_version() {
  sed 's/#.*//' version.txt \
    | tr -d '\r' \
    | sed 's/^[[:space:]]*//; s/[[:space:]]*$//' \
    | grep -v '^$' \
    | sed -n "${1}p"
}

VERSION="$(read_version 1)"
VERSION_CODE="$(read_version 2)"
VERSION="${VERSION#v}"
if [ -z "$VERSION" ]; then
  echo "version.txt: missing version name" >&2
  exit 1
fi
if ! [[ "$VERSION_CODE" =~ ^[0-9]+$ ]]; then
  echo "version.txt: invalid version code '$VERSION_CODE'" >&2
  exit 1
fi

find_sdk() {
  if [ -n "${ANDROID_HOME:-}" ] && [ -d "$ANDROID_HOME" ]; then
    printf '%s\n' "$ANDROID_HOME"
    return
  fi
  if [ -n "${ANDROID_SDK_ROOT:-}" ] && [ -d "$ANDROID_SDK_ROOT" ]; then
    printf '%s\n' "$ANDROID_SDK_ROOT"
    return
  fi
  for candidate in \
    "$HOME/AppData/Local/Android/Sdk" \
    "$HOME/Android/Sdk" \
    "$HOME/Library/Android/sdk"; do
    if [ -d "$candidate" ]; then
      printf '%s\n' "$candidate"
      return
    fi
  done
  printf '\n'
}

SDK="$(find_sdk)"
if [ -z "$SDK" ]; then
  echo "Android SDK not found: set ANDROID_HOME" >&2
  exit 1
fi
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
if [ ! -f "$ANDROID_JAR" ]; then
  echo "missing Android 34 platform: $ANDROID_JAR" >&2
  exit 1
fi

BUILD_TOOLS_DIR="$(ls -d "$SDK"/build-tools/*/ 2>/dev/null | sort -V | tail -n 1)"
if [ -z "$BUILD_TOOLS_DIR" ]; then
  echo "no Android build-tools under $SDK/build-tools" >&2
  exit 1
fi
D8="${BUILD_TOOLS_DIR%/}/d8"
if [ -f "${D8}.bat" ]; then
  D8="${D8}.bat"
fi
if [ ! -f "$D8" ]; then
  echo "d8 not found in $BUILD_TOOLS_DIR" >&2
  exit 1
fi

OUT="$ROOT/helper/build"
rm -rf "$OUT"
mkdir -p "$OUT/generated/com/piboh/why1time/helper" "$OUT/classes" "$OUT/dex"

cat > "$OUT/generated/com/piboh/why1time/helper/BuildInfo.java" <<EOF
package com.piboh.why1time.helper;

final class BuildInfo {
    static final String VERSION = "$VERSION";
    static final int VERSION_CODE = $VERSION_CODE;

    private BuildInfo() {
    }
}
EOF

mapfile -t jfiles < <(find "$ROOT/helper/src" "$OUT/generated" -name '*.java' | sort)
if [ "${#jfiles[@]}" -eq 0 ]; then
  echo "no helper sources found" >&2
  exit 1
fi
javac --release 11 -encoding UTF-8 -cp "$ANDROID_JAR" -d "$OUT/classes" "${jfiles[@]}"

if [ -d "$OUT/classes/android" ]; then
  jar cf "$OUT/stubs.jar" -C "$OUT/classes" android
fi
mapfile -t ckfiles < <(find "$OUT/classes" -name '*.class' ! -path '*/android/view/*' | sort)
if [ "${#ckfiles[@]}" -eq 0 ]; then
  echo "no helper classes to dex" >&2
  exit 1
fi
if [ -f "$OUT/stubs.jar" ]; then
  "$D8" --release --lib "$ANDROID_JAR" --classpath "$OUT/stubs.jar" --min-api 31 --output "$OUT/dex" "${ckfiles[@]}"
else
  "$D8" --release --lib "$ANDROID_JAR" --min-api 31 --output "$OUT/dex" "${ckfiles[@]}"
fi
jar cf "$OUT/why1time-helper.jar" -C "$OUT/dex" classes.dex
echo "HELPER_JAR $OUT/why1time-helper.jar version=$VERSION code=$VERSION_CODE"
