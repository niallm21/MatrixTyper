#!/usr/bin/env bash
# Builds app-debug.apk without Gradle/Android Studio.
# Needs: javac (JDK 8+), aapt, dalvik-exchange (dx), zip, zipalign, apksigner, curl.
#   Debian/Ubuntu: sudo apt install aapt dalvik-exchange zipalign apksigner
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
TOOLS="$ROOT/.tools"
OUT="$ROOT/build"
ANDROID_JAR="$TOOLS/android.jar"

mkdir -p "$TOOLS"
if [ ! -f "$ANDROID_JAR" ]; then
    echo "==> Fetching android.jar (API 34 platform stubs)"
    curl -sSL -o "$ANDROID_JAR" \
        "https://raw.githubusercontent.com/Reginer/aosp-android-jar/main/android-34/android.jar"
fi

rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/gen"

echo "==> aapt: packaging resources"
aapt package -f -m \
    -J "$OUT/gen" \
    -M "$ROOT/AndroidManifest.xml" \
    -S "$ROOT/res" \
    -I "$ANDROID_JAR" \
    -F "$OUT/res.apk"

echo "==> javac: compiling sources"
find "$ROOT/src" "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -source 8 -target 8 -encoding UTF-8 \
    -bootclasspath "$ANDROID_JAR" \
    -d "$OUT/classes" \
    @"$OUT/sources.txt" 2> >(grep -v -e '^warning:' -e 'bootstrap class path' -e '^Picked up' >&2 || true)

echo "==> dx: dexing"
dalvik-exchange --dex --min-sdk-version=24 --output="$OUT/classes.dex" "$OUT/classes"

echo "==> assembling apk"
cp "$OUT/res.apk" "$OUT/app-raw.apk"
(cd "$OUT" && zip -q -j app-raw.apk classes.dex)

# targetSdk 30+ installs require resources.arsc stored uncompressed and aligned
(cd "$OUT" \
    && unzip -q -o app-raw.apk resources.arsc \
    && zip -q -d app-raw.apk resources.arsc \
    && zip -q -0 -X app-raw.apk resources.arsc)

zipalign -f 4 "$OUT/app-raw.apk" "$OUT/app-aligned.apk"

KEYSTORE="$TOOLS/debug.keystore"
if [ ! -f "$KEYSTORE" ]; then
    echo "==> generating debug keystore"
    keytool -genkeypair -keystore "$KEYSTORE" -storepass android -keypass android \
        -alias androiddebugkey -dname "CN=Android Debug,O=Android,C=US" \
        -keyalg RSA -keysize 2048 -validity 10000 2>/dev/null
fi

echo "==> signing"
apksigner sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
    --out "$OUT/app-debug.apk" "$OUT/app-aligned.apk"

apksigner verify "$OUT/app-debug.apk"
echo "==> done: $OUT/app-debug.apk"
