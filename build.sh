#!/bin/bash
set -e
cd "$(dirname "$0")"
export JAVA_HOME=$PWD/tools/jdk-17.0.21.1+2
export PATH=$JAVA_HOME/bin:$PATH
BT=$PWD/tools/sdk/build-tools/android-14
AJ=$PWD/tools/sdk/platforms/android-34/android.jar
chmod +x $BT/* 2>/dev/null || true
rm -rf build && mkdir -p build/classes build/dex
$BT/aapt2 compile --dir app/res -o build/res.zip
$BT/aapt2 link -o build/unsigned.apk -I $AJ --manifest app/AndroidManifest.xml -A app/assets build/res.zip --min-sdk-version 26 --target-sdk-version 34
$JAVA_HOME/bin/javac -source 17 -target 17 -cp $AJ -d build/classes app/src/com/airyaazetlist/multiakunai/MainActivity.java
$BT/d8 --lib $AJ --min-api 26 --output build/dex build/classes/com/airyaazetlist/multiakunai/*.class
cd build/dex && zip -q ../unsigned.apk classes.dex && cd ../..
$BT/zipalign -p -f 4 build/unsigned.apk build/aligned.apk
if [ ! -f keystore.jks ]; then $JAVA_HOME/bin/keytool -genkeypair -keystore keystore.jks -alias multiakun -keyalg RSA -keysize 2048 -validity 10000 -storepass multiakunai -keypass multiakunai -dname "CN=airyaazetlist"; fi
$BT/apksigner sign --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --ks keystore.jks --ks-pass pass:multiakunai --key-pass pass:multiakunai --out MultiakunAI-v1.0.1.apk build/aligned.apk
$BT/apksigner verify --verbose MultiakunAI-v1.0.1.apk | head -5
$BT/aapt dump badging MultiakunAI-v1.0.1.apk | head -8
ls -la MultiakunAI-v1.0.1.apk
