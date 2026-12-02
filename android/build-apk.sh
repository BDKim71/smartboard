#!/bin/bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Library/Android/sdk}}"
OUT_APK="${1:-$ROOT_DIR/smart-board.apk}"

if [ ! -d "$SDK_ROOT" ]; then
  echo "[오류] ANDROID_SDK_ROOT 또는 ANDROID_HOME 을 찾을 수 없습니다: $SDK_ROOT" >&2
  exit 1
fi

PLATFORM_DIR="$(ls -d "$SDK_ROOT"/platforms/android-* 2>/dev/null | sort -V | tail -n 1 || true)"
BUILD_TOOLS_DIR="$(ls -d "$SDK_ROOT"/build-tools/* 2>/dev/null | sort -V | tail -n 1 || true)"

if [ -z "$PLATFORM_DIR" ] || [ -z "$BUILD_TOOLS_DIR" ]; then
  echo "[오류] Android platform 또는 build-tools 를 찾을 수 없습니다 ($SDK_ROOT)" >&2
  exit 1
fi

ANDROID_JAR="$PLATFORM_DIR/android.jar"
AAPT2="$BUILD_TOOLS_DIR/aapt2"
D8="$BUILD_TOOLS_DIR/d8"
ZIPALIGN="$BUILD_TOOLS_DIR/zipalign"
APKSIGNER="$BUILD_TOOLS_DIR/apksigner"

WORK_DIR="$(mktemp -d)"
trap 'rm -rf "$WORK_DIR"' EXIT

mkdir -p "$WORK_DIR/res_compiled" "$WORK_DIR/gen" "$WORK_DIR/classes" "$WORK_DIR/dex"

"$AAPT2" compile --dir "$ROOT_DIR/res" -o "$WORK_DIR/res_compiled/res.zip"
"$AAPT2" link -I "$ANDROID_JAR" --manifest "$ROOT_DIR/AndroidManifest.xml" --java "$WORK_DIR/gen" -o "$WORK_DIR/unaligned.apk" "$WORK_DIR/res_compiled/res.zip"

JAVA_FILES=()
while IFS= read -r -d '' f; do
  JAVA_FILES+=("$f")
done < <(find "$ROOT_DIR/src" "$WORK_DIR/gen" -name "*.java" -print0)

javac -source 1.8 -target 1.8 -encoding UTF-8 -bootclasspath "$ANDROID_JAR" -classpath "$ANDROID_JAR" -d "$WORK_DIR/classes" "${JAVA_FILES[@]}"

CLASS_FILES=()
while IFS= read -r -d '' f; do
  CLASS_FILES+=("$f")
done < <(find "$WORK_DIR/classes" -name "*.class" -print0)

"$D8" --min-api 24 --lib "$ANDROID_JAR" --output "$WORK_DIR/dex" "${CLASS_FILES[@]}"
(cd "$WORK_DIR/dex" && zip -q "$WORK_DIR/unaligned.apk" classes*.dex)

"$ZIPALIGN" -f -p 4 "$WORK_DIR/unaligned.apk" "$WORK_DIR/aligned.apk"

KEYSTORE="$WORK_DIR/debug.keystore"
keytool -genkeypair -v -keystore "$KEYSTORE" -alias smartboard -keyalg RSA -keysize 2048 -validity 10000 -storepass android -keypass android -dname "CN=SchoolHub SmartBoard,O=SchoolHub,C=KR" >/dev/null 2>&1

"$APKSIGNER" sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android --ks-key-alias smartboard --out "$OUT_APK" "$WORK_DIR/aligned.apk"
