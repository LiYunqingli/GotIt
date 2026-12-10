#!/usr/bin/env bash
# GotIt 一键构建
#   ./run.sh          只编译，产出 APK
#   ./run.sh install  编译 + 装到已连接的设备/模拟器 + 启动
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
TOOLS="${GOTIT_TOOLS:-$HOME/.workbuddy/binaries}"

# 本机自带的便携 JDK / SDK（Android Studio 装好之后会自动走 Studio 的配置）
if [ -z "${JAVA_HOME:-}" ] && [ -d "$TOOLS/jdk17/jdk-17.0.2" ]; then
    export JAVA_HOME="$TOOLS/jdk17/jdk-17.0.2"
fi
if [ -z "${ANDROID_HOME:-}" ] && [ -d "$TOOLS/android-sdk" ]; then
    export ANDROID_HOME="$TOOLS/android-sdk"
    export ANDROID_SDK_ROOT="$ANDROID_HOME"
fi

if [ -z "${JAVA_HOME:-}" ]; then
    echo "找不到 JDK 17。装 Android Studio 或设置 JAVA_HOME 后再试。" >&2
    exit 1
fi
if [ -z "${ANDROID_HOME:-}" ]; then
    echo "找不到 Android SDK。设置 ANDROID_HOME 后再试。" >&2
    exit 1
fi

[ -f "$ROOT/local.properties" ] || echo "sdk.dir=$ANDROID_HOME" > "$ROOT/local.properties"

cd "$ROOT"
APK="app/build/outputs/apk/debug/app-debug.apk"

# 第一个参数是 install 时，别把它当 gradle 参数传下去
MODE="${1:-build}"
shift || true

./gradlew :app:assembleDebug "$@"
echo
echo "APK: $ROOT/$APK  ($(du -h "$APK" | cut -f1))"

if [ "$MODE" = "install" ]; then
    ADB="$ANDROID_HOME/platform-tools/adb"
    if [ ! -x "$ADB" ] && [ -x "$ADB.exe" ]; then ADB="$ADB.exe"; fi
    if ! "$ADB" get-state >/dev/null 2>&1; then
        echo "没有检测到设备。开模拟器或插上手机（打开 USB 调试）后再试。" >&2
        exit 1
    fi
    "$ADB" install -r "$APK"
    "$ADB" shell am start -n com.gotit.app/.MainActivity
    echo "已安装并启动。"
fi
