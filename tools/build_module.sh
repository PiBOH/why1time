#!/usr/bin/env bash
# Builds the KernelSU/APatch module zip from module/ + the helper jar.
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

read_version() {
  sed 's/#.*//' version.txt \
    | tr -d '\r' \
    | sed 's/^[[:space:]]*//; s/[[:space:]]*$//' \
    | grep -v '^$' \
    | sed -n "${1}p"
}

VERSION="$(read_version 1)"
VERSION_CODE="$(read_version 2)"
CHANNEL="$(read_version 3)"
VERSION="${VERSION#v}"
CHANNEL="${CHANNEL:-stable}"
if [ -z "$VERSION" ]; then
  echo "version.txt: missing version name" >&2
  exit 1
fi
if ! [[ "$VERSION_CODE" =~ ^[0-9]+$ ]]; then
  echo "version.txt: invalid version code '$VERSION_CODE'" >&2
  exit 1
fi

bash "$ROOT/tools/build_helper.sh"

STAGE="$ROOT/module/build/stage/why1time"
rm -rf "$ROOT/module/build"
mkdir -p "$STAGE/helper"
sed \
  -e "s/@VERSION_NAME@/v${VERSION}/g" \
  -e "s/@VERSION_CODE@/${VERSION_CODE}/g" \
  -e "s/@CHANNEL@/${CHANNEL}/g" \
  "$ROOT/module/module.prop.in" > "$STAGE/module.prop"
cp "$ROOT/module/service.sh" "$STAGE/service.sh"
chmod 0755 "$STAGE/service.sh"
cp "$ROOT/helper/build/why1time-helper.jar" "$STAGE/helper/why1time-helper.jar"
chmod 0644 "$STAGE/helper/why1time-helper.jar"

mkdir -p "$ROOT/dist"
OUT="$ROOT/dist/Why1Time-module-v${VERSION}.zip"
rm -f "$OUT"
"$PYTHON" "$ROOT/tools/zip_dir.py" "$STAGE" "$OUT"
echo "MODULE_ZIP $OUT version=$VERSION code=$VERSION_CODE channel=$CHANNEL"
