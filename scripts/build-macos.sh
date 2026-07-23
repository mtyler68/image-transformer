#!/usr/bin/env bash
# Build the macOS .app bundle and .dmg installer for the current Mac architecture.
# Requires: JDK 21+ with jpackage (full JDK, not a JRE).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

APP_NAME="image-transformer"
DIST_DIR="$ROOT/target/dist"
OUT_DIR="$ROOT/dist/macos"
MVN=(./mvnw -B -Pdist)

if [[ "$(uname -s)" != "Darwin" ]]; then
  echo "error: build-macos.sh must be run on macOS" >&2
  exit 1
fi

if ! command -v jpackage >/dev/null 2>&1; then
  echo "error: jpackage not found on PATH (install a full JDK 21+)" >&2
  exit 1
fi

echo "==> Packaging application JARs and building macOS app image (.app)"
"${MVN[@]}" package -Djpackage.type=APP_IMAGE

if [[ ! -d "$DIST_DIR/${APP_NAME}.app" ]]; then
  echo "error: expected $DIST_DIR/${APP_NAME}.app" >&2
  exit 1
fi

mkdir -p "$OUT_DIR"
rm -rf "$OUT_DIR/${APP_NAME}.app"
cp -R "$DIST_DIR/${APP_NAME}.app" "$OUT_DIR/"

echo "==> Building macOS disk image (.dmg)"
"${MVN[@]}" jpackage:jpackage -Djpackage.skip=false -Djpackage.type=DMG

DMG_PATH="$(find "$DIST_DIR" -maxdepth 1 -name "*.dmg" | head -n 1)"
if [[ -z "$DMG_PATH" ]]; then
  echo "error: DMG was not created in $DIST_DIR" >&2
  exit 1
fi

cp "$DMG_PATH" "$OUT_DIR/"

echo
echo "macOS artifacts:"
echo "  $OUT_DIR/${APP_NAME}.app"
echo "  $OUT_DIR/$(basename "$DMG_PATH")"
echo
echo "Run the CLI with:"
echo "  $OUT_DIR/${APP_NAME}.app/Contents/MacOS/${APP_NAME} --help"
