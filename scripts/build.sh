#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_DIR"

if ! command -v java >/dev/null 2>&1; then
  echo "ERROR: Java is not installed. Install JDK 17 first." >&2
  exit 1
fi

if ! command -v gradle >/dev/null 2>&1; then
  echo "ERROR: Gradle is not installed. Install Gradle 8.9 or run the GitHub Actions workflow." >&2
  exit 1
fi

echo "Building Black Hole Launcher debug APK..."
gradle --no-daemon clean :app:assembleDebug

APK="$PROJECT_DIR/app/build/outputs/apk/debug/app-debug.apk"
if [[ ! -f "$APK" ]]; then
  echo "ERROR: Build finished but APK was not found at: $APK" >&2
  exit 1
fi

echo "SUCCESS: $APK"
