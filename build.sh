#!/bin/bash
# Build APK Multiakun AI (native, tanpa Gradle). Butuh JDK 17 + Android SDK build-tools 34 + platform 34.
# Contoh: JAVA_HOME=/path/jdk17 ANDROID_HOME=/path/sdk ./build.sh
set -e
cd "$(dirname "$0")"
BT=${ANDROID_HOME:?set ANDROID_HOME}/build-tools/34.0.0
AJ=$ANDROID_HOME/platforms/android-34/android.jar
rm -rf build && mkdir -p build/classes build/dex
$BT/aapt2 compile --dir app/res -o build/res.zip
$BT/aapt2 link -o build/unsigned.apk -I $AJ --manifest app/AndroidManifest.xml build/res.zip --min-sdk-version 26 --target-sdk-version 34
find app/src -name '*.java' > build/sources.txt
$JAVA_HOME/bin/javac -encoding UTF-8 -source 8 -target 8 -cp $AJ -d build/classes @build/sources.txt
$BT/d8 --lib $AJ --min-api 26 --output build/dex $(find build/classes -name '*.class')
cd build/dex && zip -q ../unsigned.apk classes.dex && cd ../..
$BT/zipalign -p -f 4 build/unsigned.apk build/aligned.apk
if [ ! -f keystore.jks ]; then $JAVA_HOME/bin/keytool -genkeypair -keystore keystore.jks -alias multiakun -keyalg RSA -keysize 2048 -validity 10000 -storepass multiakunai -keypass multiakunai -dname "CN=airyaazetlist"; fi
$BT/apksigner sign --v2-signing-enabled true --v3-signing-enabled true --ks keystore.jks --ks-pass pass:multiakunai --key-pass pass:multiakunai --out MultiakunAI.apk build/aligned.apk
$BT/apksigner verify --verbose MultiakunAI.apk | head -6
ls -la MultiakunAI.apk
