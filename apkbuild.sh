#!/bin/bash
set -euo pipefail

if [ "$#" -ne 1 ]; then
    echo "Usage: $0 <apk-file>"
    exit 1
fi

APK_FILE="$1"

# adjust paths to local directories
BUILD_TOOLS="/path/to/android-sdk/build-tools/34.0.0"
ANDROID_PLATFORM="/path/to/android-sdk/platforms/android-34"

if [ ! -f "$APK_FILE" ]; then
    echo "Error: APK file not found: $APK_FILE"
    exit 1
fi

if [ ! -f "$BUILD_TOOLS/d8" ]; then
    echo "Error: d8 not found in: $BUILD_TOOLS"
    exit 1
fi

if [ ! -f "$ANDROID_PLATFORM/android.jar" ]; then
    echo "Error: android.jar not found in: $ANDROID_PLATFORM"
    exit 1
fi

APK_DIR="$(dirname "$APK_FILE")"
APK_BASENAME="$(basename "$APK_FILE" .apk)"
WORK_DIR="$APK_DIR/$APK_BASENAME"
JADX_DIR="$APK_DIR/$APK_BASENAME-jadx"

if [ ! -d "$JADX_DIR" ]; then
    echo "Error: jadx dir not found: $JADX_DIR"
    exit 1
fi

if [ ! -d "$WORK_DIR" ]; then
    echo "Error: work dir not found: $WORK_DIR"
    exit 1
fi

echo "[*] Searching for updated JARs in $JADX_DIR..."

JAR_LIST=()
while IFS= read -r -d '' jar; do
    JAR_LIST+=("$jar")
done < <(find "$JADX_DIR" -maxdepth 1 -name 'updated-classes*.jar' -print0)

echo "[*] Converting JARs to dex..."

"$BUILD_TOOLS/d8" \
    --output "$WORK_DIR" \
    --lib "$ANDROID_PLATFORM/android.jar" \
    --min-api 24 \
    "${JAR_LIST[@]}"

echo "[*] Removing old META-INF signatures..."
rm -rf "$WORK_DIR/META-INF"

UNSIGNED_APK="$APK_DIR/${APK_BASENAME}-unsigned.apk"
ALIGNED_APK="$APK_DIR/${APK_BASENAME}-aligned.apk"
SIGNED_APK="$APK_DIR/${APK_BASENAME}-signed.apk"

echo "[*] Rebuilding unsigned APK..."
(cd "$WORK_DIR" && zip -r -q -0 "$UNSIGNED_APK" .)

echo "[*] Aligning APK..."
zipalign -p 4 "$UNSIGNED_APK" "$ALIGNED_APK"

echo "[*] Signing APK..."

# adjust all options to fit your key store
apksigner sign \
  --ks ~/.android/debug.keystore \
  --ks-key-alias androiddebugkey \
  --ks-pass pass:android \
  --key-pass pass:android \
  --out "$SIGNED_APK" "$ALIGNED_APK"

echo "[*] Verifying signature..."
apksigner verify "$SIGNED_APK"

echo "[*] Done. Signed APK: $SIGNED_APK"

echo "[*] Cleanup..."
rm -f "$UNSIGNED_APK" "$ALIGNED_APK"

echo "[*] Finished APK build"