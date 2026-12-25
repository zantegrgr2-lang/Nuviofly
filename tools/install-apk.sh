#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VARIANT="release"
TV_HOST=""

while [ $# -gt 0 ]; do
  case "$1" in
    --debug)
      VARIANT="debug"
      ;;
    --release)
      VARIANT="release"
      ;;
    --host)
      shift
      TV_HOST="${1:-}"
      ;;
    -h|--help)
      echo "Usage: $0 [--release|--debug] [--host <device-ip[:port]>]"
      exit 0
      ;;
    *)
      echo "Unknown argument: $1" >&2
      exit 1
      ;;
  esac
  shift
done

if ! command -v adb >/dev/null 2>&1; then
  echo "Error: adb is not installed or not in PATH." >&2
  exit 1
fi

APK_PATH="$ROOT_DIR/dist-apks/Nuviofy-${VARIANT}.apk"
if [ ! -f "$APK_PATH" ]; then
  "$ROOT_DIR/tools/build-apk.sh" "$VARIANT"
fi

if [ -n "$TV_HOST" ]; then
  adb connect "$TV_HOST"
fi

echo "Installing $APK_PATH..."
adb install -r "$APK_PATH"
echo "Installed Nuviofy ($VARIANT) successfully."
