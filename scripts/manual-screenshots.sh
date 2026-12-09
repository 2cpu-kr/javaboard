#!/usr/bin/env bash
# Retakes the screenshots of the administrator manual (manual/assets/images) from the real admin screens with sample
# data, in headless Chromium against a test server (H2, nothing touches your database).
# Needs once: ./gradlew playwrightInstall, and a Korean font (for example Noto Sans KR in ~/.local/share/fonts,
# then fc-cache -f), otherwise Korean text shows as boxes. Do not run it in a shell that loaded .env.
set -euo pipefail
cd "$(dirname "$0")/.."
if ! fc-list :lang=ko | grep -q .; then
  echo "No Korean font found (fc-list :lang=ko). Install one first, e.g. Noto Sans KR into ~/.local/share/fonts." >&2
  exit 1
fi
JAVABOARD_MANUAL_SCREENSHOTS=true ./gradlew test --tests 'com.javaboard.manual.AdminManualScreenshots' --rerun "$@"
echo "Screenshots in manual/assets/images"
