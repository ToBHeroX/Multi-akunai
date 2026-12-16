#!/bin/bash
# Workflow build Multiakun AI (lokal):
# 1) JDK 17 + Android SDK 34 di tools/  2) dependensi AndroidX di tools/local-maven
# 3) Gradle 8.7 + AGP 8.5.2 assembleRelease (R8 minify + shrink resources)
# Catatan: GRADLE_OPTS disamakan agar Gradle jalan in-process (daemon putus di VM ini).
set -e
cd "$(dirname "$0")"
export JAVA_HOME="$PWD/tools/jdk-17.0.21.1+2"
export GRADLE_USER_HOME="$PWD/tools/gradle-home2"
export GRADLE_OPTS='-Xmx1200m'
tools/gradle-8.7/bin/gradle assembleRelease --offline --no-daemon --max-workers=1
cp app/build/outputs/apk/release/app-release.apk MultiakunAI-v1.0.apk
ls -la MultiakunAI-v1.0.apk
