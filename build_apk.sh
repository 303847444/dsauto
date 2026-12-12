#!/usr/bin/env bash
# ============================================================
#  多闪自动回复 —— 一键打 APK
#  用法：
#    1) 装好 Android SDK（cmdline-tools + platform-34 + build-tools 34）
#    2) export ANDROID_HOME=/你的/sdk/路径      （或写进 ~/.bashrc）
#    3) cd 到本目录，执行   bash build_apk.sh
#  产物： app/build/outputs/apk/debug/app-debug.apk
# ============================================================
set -e

# ---- 0. 把根目录 build.gradle.root 就位 ----
if [ -f build.gradle.root ] && [ ! -f root_build.gradle ]; then
    cp build.gradle.root root_build.gradle
fi
echo "[0/5] 工程就位：$(pwd)"

# ---- 1. 校验 SDK ----
: "${ANDROID_HOME:?❌ 请先 export ANDROID_HOME 指向 Android SDK}"
[ -d "$ANDROID_HOME/platforms" ] || { echo "❌ 缺 platforms，去 sdkmanager 装 platform-34"; exit 1; }
[ -d "$ANDROID_HOME/build-tools" ] || { echo "❌ 缺 build-tools，装 build-tools;34.0.0"; exit 1; }
echo "[1/5] SDK OK -> $ANDROID_HOME"

# ---- 2. 生成 local.properties ----
echo "sdk.dir=$ANDROID_HOME" > local.properties
echo "[2/5] local.properties 已写"

# ---- 3. 组件/资源自检 ----
echo "[3/5] 自检组件声明 ..."
for c in MainActivity AutoReplyService ReplyAccessibility; do
    grep -q "\.$c\"" src/main/AndroidManifest.xml \
        && [ -f "src/main/java/com/spy/dsauto/$c.java" ] \
        && echo "      $c ✅" || { echo "      $c ❌"; exit 1; }
done

# ---- 4. gradle ----
echo "[4/5] 开始构建 ..."
if [ -x ./gradlew ]; then
    ./gradlew :app:assembleDebug --no-daemon
else
    command -v gradle >/dev/null || { echo "❌ 没 gradle 也没 gradlew，先装 gradle 8.x"; exit 1; }
    gradle assembleDebug --no-daemon
fi

# ---- 5. 找产物 ----
APK=$(find . -name 'app-debug.apk' -path '*outputs*' | head -1)
if [ -n "$APK" ]; then
    echo "[5/5] ✅ 出包：$APK"
    ls -lh "$APK"
    echo
    echo "装手机：  adb install -r $APK"
else
    echo "❌ 没找到 apk，看上面 gradle 报错"
    exit 1
fi
