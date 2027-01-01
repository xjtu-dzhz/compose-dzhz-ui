# dzhz-ui

Compose Multiplatform 控件库。安卓、iOS、鸿蒙、桌面和网页用同一份代码，按钮、列表、弹窗、图表、周表、页面转场都有，外观和手感统一。

A Compose Multiplatform component library for Android, iOS, HarmonyOS, desktop and web. [English docs](https://xjtu-dzhz.github.io/compose-dzhz-ui/en/)

> 目前是 `0.1.0-alpha01`，还没有发布到 Maven，接口仍会调整。

## 有什么

| | |
| --- | --- |
| 按钮与选择 | 按钮、开关、滑杆、分段切换、胶囊、日期、取色、投票、点赞 |
| 输入 | 输入框、搜索、消息输入条、按住说话 |
| 列表 | 设置行、消息行、日程行、排名、站点线、左滑、拖动排序、多选、周表 |
| 弹窗与菜单 | 底部面板、对话框、下拉菜单、长按预览、消息条，都能从点的地方长出来 |
| 页面 | 页面骨架、主列表、底栏和侧栏、卡片放大成页面、跟手返回、宽屏分栏 |
| 玻璃 | 底栏、顶栏、菜单和卡片的玻璃材质，画不动的设备自动换成实底 |
| 图表与媒体 | 走势图、圆环、热力格、看大图、二维码板、视频控制 |
| 卡片板 | 能拖动、改大小、分组的主页卡片 |
| 动效与主题 | 内容替换、流光、逐字出现、明暗切换、整套换肤 |

每个控件都有说明和可以直接操作的演示，见[官网](https://xjtu-dzhz.github.io/compose-dzhz-ui/)。设计上的取舍写在[设计原则](docs/guide/design.md)。

用 AI 助手审查界面时，可以引用 [`skills/ui-review`](skills/ui-review/SKILL.md)。

## 开始使用

鸿蒙应用用独立的 [`ui/ohos` 模块](docs/guide/getting-started.md#鸿蒙)。其他平台把源码放到应用旁边，在应用的 `settings.gradle.kts` 里：

```kotlin
includeBuild("../compose-dzhz-ui")
```

然后像普通依赖一样写：

```kotlin
commonMain.dependencies {
    implementation("io.github.dzhz:ui:0.1.0-alpha01")
    implementation("io.github.dzhz:rive:0.1.0-alpha01") // 需要播放 Rive 动画时
    implementation("io.github.dzhz:markdown:0.1.0-alpha01") // 要显示 Markdown、公式、代码时
}
```

最外面包两层就能用：

```kotlin
@Composable
fun App() = DzhzTheme {
    GlassWindow(glass = glassEffectsSupported) {
        PageScaffold("行李清单") { page ->
            PageList(contentPadding = PaddingValues(top = page.top, bottom = 24.dp)) { … }
        }
    }
}
```

其他接法和各平台入口见[开始使用](docs/guide/getting-started.md)。

## 平台

| 平台 | 要求 | 验证情况 |
| --- | --- | --- |
| 安卓 | 12（API 31）起，玻璃和光效从 15 起 | 真机使用中 |
| 桌面 | JVM 21，Windows、macOS、Linux | 自动测试在这里跑 |
| 网页 | Wasm，玻璃需要硬件加速的 WebGL 2 | 官网演示 |
| iOS | arm64 真机和模拟器 | 能编译，还没有在真机上用过 |
| 鸿蒙 | HarmonyOS 5.0.5 起，用 [CPF-KMP-CMP](https://gitcode.com/CPF-KMP-CMP) 编译 | 展示应用已在 x86_64 模拟器（API 24）运行，ARM64 已打包，待真机验证 |

## 展示应用

`demo` 是一份完整的示例应用：首页卡片板、行程、控件目录、设置，几个平台用同一份界面。各平台的安装包在[发布页](https://github.com/xjtu-dzhz/compose-dzhz-ui/releases)下载，也可以自己编：

```bash
./gradlew :demo:run                          # 桌面
./gradlew :demo-android:installDebug         # 安卓
./gradlew :demo:wasmJsBrowserDevelopmentRun  # 网页
cd demo-ios && xcodegen && open DzhzDemo.xcodeproj  # iOS，需要 Mac
bash demo-ohos/tools/build.sh                # 鸿蒙 ARM64，需要 Linux x64 和 JDK 21
bash demo-ohos/tools/build.sh --simulator    # 鸿蒙 x86_64 模拟器，构建环境同上
```

<details>
<summary>Linux 没有 KVM 时，在无界面的 Android 模拟器里检查展示应用</summary>

用 JDK 21 和 Android SDK。先装好项目要求的编译平台、Build Tools、Platform Tools、Emulator、命令行工具以及 Android 13 的 x86_64 默认系统镜像。以下命令使用专门的测试设备和空闲的 5554 端口。

```bash
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH"
# 第一次创建，后续直接启动
echo no | avdmanager create avd -n dzhz33 -k 'system-images;android-33;default;x86_64' --device pixel_2
sed -i -E 's/^hw.lcd.width *=.*/hw.lcd.width=400/;s/^hw.lcd.height *=.*/hw.lcd.height=800/;s/^hw.lcd.density *=.*/hw.lcd.density=160/' \
  "${ANDROID_AVD_HOME:-${ANDROID_USER_HOME:-$HOME/.android}/avd}/dzhz33.avd/config.ini"
```

在仓库根目录启动模拟器并安装应用。

```bash
ANDROID_I_WANT_MY_TCG=yes emulator @dzhz33 -accel off -gpu swiftshader \
  -no-window -no-audio -no-snapshot -no-boot-anim -camera-back none -camera-front none \
  -cores 1 -memory 2560 -feature -Vulkan -port 5554 -no-sim \
  -qemu -icount shift=0,sleep=on &
export ANDROID_SERIAL=emulator-5554
./gradlew :demo-android:assembleDebug
adb wait-for-device
until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]; do sleep 5; done
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
until adb shell cmd activity get-started-user-state 0 | grep -q RUNNING_UNLOCKED; do sleep 5; done
adb install -r demo-android/build/outputs/apk/debug/demo-android-debug.apk
adb shell am start -n io.github.dzhz.ui.demo/.MainActivity
```

查看前台窗口，等 `MainActivity` 有焦点后取图。如果截图还是启动画面，稍等再取。检查完毕后用 `adb emu kill` 关闭这台模拟器。

```bash
adb shell dumpsys window | grep mCurrentFocus
mkdir -p build
adb exec-out screencap -p > build/demo-android.png
```

模拟器的 [CPU 软件模拟模式](https://developer.android.com/studio/run/emulator-commandline)没有官方支持。这里搭配 [SwiftShader](https://developer.android.com/studio/run/emulator-acceleration) 检查安装、交互和布局。`-qemu` 及其后的[虚拟时钟参数](https://www.qemu.org/docs/master/system/invocation.html)放在命令末尾。用 Emulator 37.3.10 实测冷启动约 10 分钟，ADB 连上后还要等系统就绪。系统服务可能超时或重启，可用 `adb logcat -b system -b crash` 查看出错的进程。

此镜像走 Android 13 的兼容路径。要检查浮层玻璃光效，可将上述设备名 `dzhz33` 换成 `dzhz35`，镜像改为 `system-images;android-35;default;x86_64`。两台同时运行时要分别指定不同的偶数端口和对应的 `ANDROID_SERIAL`。

实测 Android 15 上点击大字号确认按钮时，模拟器进程曾两次退出。把 `-gpu swiftshader` 换成 `-gpu lavapipe` 后，日志显示 OpenGL ES 走 ANGLE，点击和后续绘制都通过了检查。软件模拟时可能跳过很多帧，短按也可能超出系统长按阈值。逐帧比较动效用 `./gradlew :ui:jvmTest` 的虚拟时钟，帧耗时需要在真机上测。

</details>

鸿蒙模拟器的调试包在 `demo-ohos/build/simulator/`，ARM64 包在 `demo-ohos/build/artifacts/`。用 `hdc list targets` 找到已运行的 x86_64 模拟器，将下面的 `目标地址` 换成对应的地址。

```bash
hdc -t 目标地址 install -r demo-ohos/build/simulator/*-x86_64-unsigned.hap
hdc -t 目标地址 shell aa start -b io.github.dzhz.ui.demo -a EntryAbility
```

官网推到 `main` 后自动更新，在本机看：

```bash
./gradlew :demo:wasmJsBrowserDistribution
cd docs && npm install && npm run demo && npm run dev
```

## 目录

- `ui/`：主库，包名 `io.github.dzhz.ui`
- [`rive/`](rive/README.md) 可选的 Rive 播放与数据绑定，素材由应用提供
- `markdown/`：Markdown、公式、代码高亮，单独引用
- `demo/`、`demo-android/`、`demo-ios/`、`demo-ohos/`：展示应用和官网里的演示
- `docs/`：官网，中英文
- `CHANGELOG.md`：每一版改了什么
- `TODO.md`：接下来做什么

## 参与

提问题和建议用 [Issues](https://github.com/xjtu-dzhz/compose-dzhz-ui/issues)。改控件前先看[设计原则](docs/guide/design.md)，新增控件要同时有演示和中英文说明，写法见 [docs/WRITING.md](docs/WRITING.md)。测试用 `./gradlew :ui:jvmTest`。

发版：改根目录 `build.gradle.kts` 里的版本号，在 `CHANGELOG.md` 写上同名的一节，再推标签 `v版本号`，安装包会自动打好放到发布页。

## 致谢

这个库是从[岱宗盒子](https://github.com/xjtu-dzhz/dzhz)里长出来的，很多控件在成为独立的库以前，已经由盒子的开发者做过一遍又一遍：

- **小心超人**（[@Ckarefulon](https://github.com/Ckarefulon)）：最早提出并做出首页卡片组，网格吸附、跨组拖动、拖动时实时预览落点，以及卡片上的液态玻璃，都从那时开始，后来成为这里的卡片板。取色器「色相条加方块」的形式也出自小心超人（[#312](https://github.com/xjtu-dzhz/dzhz/pull/312)、[#342](https://github.com/xjtu-dzhz/dzhz/pull/342)、[#362](https://github.com/xjtu-dzhz/dzhz/pull/362)、[#381](https://github.com/xjtu-dzhz/dzhz/pull/381)）。
- **Xu Guochao**（[@Guochaoo](https://github.com/Guochaoo)）：把 COUI 的玻璃材质带进盒子，顶栏、底栏、搜索、分段标签和菜单陆续换了过去。
- **qiang guo**（[@guoqiang-sourse](https://github.com/guoqiang-sourse)）：平板和折叠屏上的竖向玻璃导航，以及避开折痕的规则（[#1318](https://github.com/xjtu-dzhz/dzhz/pull/1318)）。
- **Jimmy Wang**（[@JimmyWang0417](https://github.com/JimmyWang0417)）：鸿蒙移植、Rive 播放模块，以及卡片转场和手势的大量打磨。
- **Hz6826**（[@Hz6826](https://github.com/Hz6826)）：搭起盒子的整套多语言，并让控件跟着应用切换语言（[#1286](https://github.com/xjtu-dzhz/dzhz/pull/1286)、[#1347](https://github.com/xjtu-dzhz/dzhz/pull/1347)、[#1432](https://github.com/xjtu-dzhz/dzhz/pull/1432)）；为此设计了文字装饰接口（[#7](https://github.com/xjtu-dzhz/compose-dzhz-ui/pull/7)），还提出了可翻译的内容控件（[#4](https://github.com/xjtu-dzhz/compose-dzhz-ui/issues/4)）。代码块上色、块级公式和背景图的模糊与亮度调节，在盒子里也出自 Hz6826（[#800](https://github.com/xjtu-dzhz/dzhz/pull/800)、[#303](https://github.com/xjtu-dzhz/dzhz/pull/303)）。

也感谢每一位提过问题和建议的人。来自其他开源项目的部分见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

## 许可证

Copyright © 2026–2027 compose-dzhz-ui 贡献者

以 [MPL 2.0](LICENSE) 发布，闭源应用也可以使用。分发应用时，需要告知用户本库的源码从哪里取得；改动了本库的文件，改动后的这些文件也要以 MPL 2.0 公开。应用自己的代码不受影响。

移植自其他项目的部分仍保留原来的许可证，见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
