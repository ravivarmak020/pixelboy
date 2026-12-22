#!/bin/sh
# Builds Pixelboy.apk. Needs: aapt, zipalign, apksigner, dx (dalvik-exchange), a JDK and an android.jar.
# Usage: KEYSTORE=/path/pixelboy.keystore KEYPASS=... [VERSION=2] sh build.sh
set -e
cd "$(dirname "$0")"
JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
VERSION=${VERSION:-2}
rm -rf build && mkdir -p build/classes build/assets/fonts
cp ../index.html build/assets/
cp ../fonts/press-start-2p.woff2 build/assets/fonts/
javac -nowarn --release 8 -classpath "$JAR" -d build/classes src/com/ravi/pixelboy/*.java
dalvik-exchange --dex --min-sdk-version=26 --output="$PWD/build/classes.dex" build/classes
aapt package -f -M AndroidManifest.xml -S res -A build/assets --version-code "$VERSION" --version-name "1.$VERSION" -I "$JAR" -F build/unsigned.apk
(cd build && aapt add unsigned.apk classes.dex >/dev/null)
zipalign -f 4 build/unsigned.apk build/aligned.apk
apksigner sign --ks "$KEYSTORE" --ks-pass env:KEYPASS --out Pixelboy.apk build/aligned.apk
apksigner verify Pixelboy.apk
