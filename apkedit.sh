#!/bin/bash
set -euo pipefail

if [ "$#" -ne 1 ]; then
    echo "Usage: $0 <apk-file>"
    exit 1
fi

APK_FILE="$1"
DEX2JAR_DIR="/path/to/dex2jar"  # adjust this to your dex2jar folder

if [ ! -f "$APK_FILE" ]; then
    echo "Error: APK file not found: $APK_FILE"
    exit 1
fi

if [ ! -x "$DEX2JAR_DIR/d2j-dex2jar.sh" ]; then
    echo "Error: d2j-dex2jar.sh not found in: $DEX2JAR_DIR"
    exit 1
fi

APK_DIR="$(dirname "$APK_FILE")"
APK_BASENAME="$(basename "$APK_FILE" .apk)"
WORK_DIR="$APK_DIR/$APK_BASENAME"
JADX_DIR="$APK_DIR/$APK_BASENAME-jadx"

mkdir -m=700 -p "$WORK_DIR"
echo "[*] Output dir: $WORK_DIR"

echo "[*] Extracting files from APK..."
unzip -n "$APK_FILE" -d "$WORK_DIR"

JAR_FILES=()
for DEX in "$WORK_DIR"/classes*.dex; do
    if [ -f "$DEX" ]; then
        BASENAME="$(basename "$DEX" .dex)"
        JAR_OUT="$JADX_DIR/$BASENAME.jar"
        echo "[*] Converting $DEX -> $JAR_OUT"
        "$DEX2JAR_DIR/d2j-dex2jar.sh" "$DEX" -o "$JAR_OUT"
        
        JAR_ABS="$(realpath "$JAR_OUT")"
        JAR_FILES+=("$JAR_ABS")
    fi
done

if [ ${#JAR_FILES[@]} -eq 0 ]; then
    echo "Error: No dex files found in APK"
    exit 1
fi

echo "[*] Launching jadx-gui..."
jadx-gui -Pjadx-jaredit.mode=apk "${JAR_FILES[@]}"
