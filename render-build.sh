#!/usr/bin/env bash
set -euo pipefail
export JAVA_HOME="${JAVA_HOME:-/opt/render/project/.jdk}"
if ! command -v java >/dev/null; then
  echo 'ERROR: Java 17+ is required' >&2
  exit 1
fi
mkdir -p "$HOME/android-sdk/cmdline-tools" "$HOME/gradle" dist
curl -fsSL https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip -o /tmp/android-tools.zip
mkdir -p "$HOME/android-sdk/cmdline-tools/latest"
unzip -q /tmp/android-tools.zip -d /tmp/android-tools
cp -a /tmp/android-tools/cmdline-tools/. "$HOME/android-sdk/cmdline-tools/latest/"
export ANDROID_HOME="$HOME/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
yes | sdkmanager --licenses >/dev/null || true
sdkmanager 'platforms;android-35' 'build-tools;35.0.0'
curl -fsSL https://services.gradle.org/distributions/gradle-8.7-bin.zip -o /tmp/gradle.zip
unzip -q /tmp/gradle.zip -d "$HOME/gradle"
cd rayo
"$HOME/gradle/gradle-8.7/bin/gradle" :app:assembleDebug --no-daemon
cd ..
cp rayo/app/build/outputs/apk/debug/app-debug.apk dist/RayoBrowser-debug.apk
unzip -tq dist/RayoBrowser-debug.apk
