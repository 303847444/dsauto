# 多闪自动回复 · 打包 & 安装说明

零侵入：只用「通知监听 + 无障碍」，不改 APK、不碰协议、不用 root。

## 一、目录

```
DuoshanAuto/
├── build.gradle              模块级（已就位）
├── build.gradle.root         根目录 build.gradle —— 用前重命名/复制成 build.gradle 放到「项目根」
│                             （注意：本压缩包里模块级占了 build.gradle 这个名字，
│                              真正 Gradle 项目要两层：根 build.gradle + app/build.gradle，
│                              见下方「标准两层结构」）
├── settings.gradle
├── gradle.properties
├── build_apk.sh              一键脚本
└── src/main/
    ├── AndroidManifest.xml
    ├── java/com/spy/dsauto/{Bus,AutoReplyService,ReplyAccessibility,MainActivity}.java
    └── res/{xml/accessibility_config.xml, values/strings.xml}
```

> ⚠️ 结构提醒：Gradle 安卓工程标准是「根 project」里套「:app 模块」。
> 本目录为了轻，把模块文件放在了根。构建前二选一：
> **A（最快）** 用 Android Studio：File → New → New Project → Empty Views Activity，
> 建好后把 `src/main/*` 覆盖进去，把两个 build.gradle 按下面「标准两层」填，Sync 后直接 Run。
> **B** 按下面手工摆两层，再跑 `build_apk.sh`。

### 标准两层结构（手工）

```
DsRoot/
├── build.gradle            ← 内容 = 本包 build.gradle.root
├── settings.gradle         ← 内容 = include ':app'
├── gradle.properties       ← 本包 gradle.properties
└── app/
    ├── build.gradle        ← 内容 = 本包 build.gradle
    └── src/main/...        ← 整个拷进去
```

`settings.gradle` 改成一行：
```groovy
include ':app'
```

## 二、出包（命令行）

```bash
# 1) 装 SDK（没装过的话，用 cmdline-tools）
sdkmanager --sdk_root=$ANDROID_HOME \
  "platform-tools" "platforms;android-34" "build-tools;34.0.0"

# 2) 指路
export ANDROID_HOME=$HOME/Android/Sdk      # 改成你的

# 3) 构建
bash build_apk.sh
# 产物 app/build/outputs/apk/debug/app-debug.apk
```

或者干脆 **Android Studio 打开 → 点 ▶ Run**，最省心。

## 三、安装

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

手机上打开 App：

1. 点 **① 开通知使用权** → 列表里勾「多闪自动回复」
2. 点 **② 开无障碍服务** → 找到「多闪自动回复」打开
3. 顶上两个都变 ✅ 后，打开**自动回复总开关**
4. 「你自己的多闪昵称」务必填 —— 不填会把自己发的 111 又接住，死循环
5. 多闪本身的消息通知要开着，否则正文读不到，全靠无障碍兜底（慢一拍）

> 侧载 App 开不了无障碍？设置 → 应用 → 多闪自动回复 → 右上角⋮ → **允许受限设置**，回来再开。
> 电池里设成「不受限制」，不然后台被杀就哑了。

## 四、看日志

```bash
adb logcat -s DS_AUTO:I
```

App 界面里也有实时日志面板，不连电脑也能看监听到啥。

## 五、调试按钮对不上的情况

多闪聊天页「发送」按钮若不是文字「发送」（比如纯图标），
用 `adb shell uiautomator dump && adb pull /sdcard/window_dump.xml`
看真实文案/content-desc，把 `ReplyAccessibility.java` 里 `findText(root, "发送")`
那行换成你 dump 到的值即可。

## 六、默认行为

- 回复内容 `111`，随机延迟 **3～8 秒**（别改 0，秒回必被风控盯）
- 只回多闪（`my.maya.android`），别的不碰
- 开关默认 **关**，先确认监听到了再开
```

## 七、签名（发 release 才要）

debug 包已用自动调试签名，自己装完全够。要发 release：

```bash
keytool -genkeypair -v -keystore ds.keystore -keyalg RSA -keysize 2048 -validity 10000 -alias ds
# 然后在 app/build.gradle 里加 signingConfigs，跑 :app:assembleRelease
```

## 八、丑话

- 这版读的是**通知栏那行字**，拿不到卡片结构，但「监听 + 回 111」够用。
- 拿小号试，别挂主号。自动回复属平台高风险行为，勿群发引流。
