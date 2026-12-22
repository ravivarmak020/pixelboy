#!/bin/sh
# Builds Pixelboy.apk. Needs: aapt, zipalign, apksigner, dx (dalvik-exchange), a JDK and an android.jar.
# Usage: KEYSTORE=/path/pixelboy.keystore KEYPASS=... sh build.sh
set -e
cd "$(dirname "$0")"
JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
rm -rf build && mkdir -p build/classes
javac -nowarn --release 8 -classpath "$JAR" -d build/classes src/com/ravi/pixelboy/*.java
dalvik-exchange --dex --min-sdk-version=26 --output="$PWD/build/classes.dex" build/classes
aapt package -f -M AndroidManifest.xml -S res -I "$JAR" -F build/unsigned.apk
(cd build && aapt add unsigned.apk classes.dex >/dev/null)
zipalign -f 4 build/unsigned.apk build/aligned.apk
apksigner sign --ks "$KEYSTORE" --ks-pass env:KEYPASS --out Pixelboy.apk build/aligned.apk
apksigner verify Pixelboy.apk
