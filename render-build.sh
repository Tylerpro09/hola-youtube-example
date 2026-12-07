#!/usr/bin/env bash
set -euo pipefail
mkdir -p "$HOME/.jdk" "$HOME/android-sdk/cmdline-tools/latest" "$HOME/gradle" dist
echo "Installing JDK 17..."
curl --fail --location --retry 3 --silent --show-error "https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse" -o /tmp/rayo-jdk.tar.gz
tar -xzf /tmp/rayo-jdk.tar.gz -C "$HOME/.jdk" --strip-components=1
export JAVA_HOME="$HOME/.jdk"
export PATH="$JAVA_HOME/bin:$PATH"
java -version
echo "Installing Android SDK..."
curl --fail --location --retry 3 --silent --show-error "https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip" -o /tmp/android-tools.zip
mkdir -p /tmp/rayo-android-tools
unzip -q /tmp/android-tools.zip -d /tmp/rayo-android-tools
cp -a /tmp/rayo-android-tools/cmdline-tools/. "$HOME/android-sdk/cmdline-tools/latest/"
export ANDROID_HOME="$HOME/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
yes | sdkmanager --licenses >/dev/null || true
sdkmanager "platforms;android-35" "build-tools;35.0.0"
echo "Installing Gradle..."
curl --fail --location --retry 3 --silent --show-error "https://services.gradle.org/distributions/gradle-8.7-bin.zip" -o /tmp/rayo-gradle.zip
unzip -oq /tmp/rayo-gradle.zip -d "$HOME/gradle"
echo "Compiling APK..."
cd rayo
"$HOME/gradle/gradle-8.7/bin/gradle" :app:assembleDebug --no-daemon --max-workers=2
cd ..
cp rayo/app/build/outputs/apk/debug/app-debug.apk dist/RayoBrowser-debug.apk
unzip -tq dist/RayoBrowser-debug.apk
sha256sum dist/RayoBrowser-debug.apk
echo "Rayo APK built and validated"
