#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

MODE="${1:-all}" # all | debug | release
DIST_DIR="$ROOT_DIR/dist-apks"
mkdir -p "$DIST_DIR"

# Restore debug keystore from base64 if needed for signing
if [ ! -f "$ROOT_DIR/debug.keystore" ]; then
  if [ -f "$ROOT_DIR/debug.keystore.base64" ]; then
    base64 -d "$ROOT_DIR/debug.keystore.base64" > "$ROOT_DIR/debug.keystore"
  else
    keytool -genkeypair -v \
      -keystore "$ROOT_DIR/debug.keystore" \
      -storepass android \
      -alias androiddebugkey \
      -keypass android \
      -keyalg RSA \
      -keysize 2048 \
      -validity 10000 \
      -dname "CN=Android Debug,O=Android,C=US"
  fi
fi

chmod +x "$ROOT_DIR/gradlew"

case "$MODE" in
  debug)
    ./gradlew assembleDebug --no-daemon
    ;;
  release)
    ./gradlew assembleRelease --no-daemon
    ;;
  all)
    ./gradlew assembleDebug assembleRelease --no-daemon
    ;;
  *)
    echo "Usage: $0 [all|debug|release]" >&2
    exit 1
    ;;
esac

APKSIGNER=""
if [ -n "${ANDROID_SDK_ROOT:-}" ] && [ -d "$ANDROID_SDK_ROOT/build-tools" ]; then
  LATEST_BT="$(ls "$ANDROID_SDK_ROOT/build-tools" | sort -V | tail -n1 || true)"
  if [ -n "$LATEST_BT" ] && [ -x "$ANDROID_SDK_ROOT/build-tools/$LATEST_BT/apksigner" ]; then
    APKSIGNER="$ANDROID_SDK_ROOT/build-tools/$LATEST_BT/apksigner"
  fi
fi

copy_and_verify() {
  local src_glob="$1"
  local dest_file="$2"
  local src_file
  src_file="$(ls $src_glob | head -n1 || true)"
  if [ -z "$src_file" ] || [ ! -f "$src_file" ]; then
    echo "Missing APK matching: $src_glob" >&2
    exit 1
  fi
  cp "$src_file" "$dest_file"
  if [ -n "$APKSIGNER" ]; then
    "$APKSIGNER" verify --print-certs "$dest_file"
  fi
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum "$dest_file"
  fi
}

if [ "$MODE" = "debug" ] || [ "$MODE" = "all" ]; then
  copy_and_verify "$ROOT_DIR/app/build/outputs/apk/debug/*.apk" "$DIST_DIR/Nuviofy-debug.apk"
fi

if [ "$MODE" = "release" ] || [ "$MODE" = "all" ]; then
  copy_and_verify "$ROOT_DIR/app/build/outputs/apk/release/*.apk" "$DIST_DIR/Nuviofy-release.apk"
fi

ls -lh "$DIST_DIR"
