---
title: Getting started
order: 1
---

# Getting started

dzhz-ui is a component library written in Compose Multiplatform. It is not on Maven yet and the API is still changing. For now, add the source to your own project.

## Platforms

| Platform | Requirements |
| --- | --- |
| Android | 12 (API 31) or later. Glass and light effects need 15; earlier versions get a plain blur or solid color |
| Desktop | JVM on Windows, macOS and Linux |
| Web | Wasm. Glass needs a browser with hardware-accelerated WebGL 2 |
| iOS | arm64 devices and simulators |
| HarmonyOS | HarmonyOS 5.0.5 and later on ARM64 devices and x86_64 emulators. See the [HarmonyOS toolchain](#harmonyos). |

All five compile, and the automated tests run on desktop. Android has been used on real devices. The HarmonyOS demo has run on an x86_64 emulator (API 24). Testing on ARM64 hardware is still pending.

The library is built with Kotlin 2.4.20, Compose Multiplatform 1.13.0, AGP 9.4.1, Gradle 9.6.1 and JDK 21. Keep the Kotlin and Compose versions of your app as close to these as you can.

## Adding the source

Clone the repository next to your app:

```bash
git clone https://github.com/xjtu-dzhz/compose-dzhz-ui.git
```

### Composite build

This is the recommended way. The library keeps its own plugins and version catalog, and your build scripts stay as they are.

In the `settings.gradle.kts` of your app:

```kotlin
includeBuild("../compose-dzhz-ui")
```

Then declare it like any other dependency. Gradle matches the coordinates and uses the local source:

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.dzhz:ui:0.1.0-alpha01")
            // Only for Markdown, formulas and code
            implementation("io.github.dzhz:markdown:0.1.0-alpha01")
        }
    }
}
```

The library contains Android modules, so the build has to find the Android SDK. Set the `ANDROID_HOME` environment variable, or put a `local.properties` with `sdk.dir` in the root of the library.

### Subproject

You can also make `ui` a module of your app:

```kotlin
include(":ui")
project(":ui").projectDir = file("../compose-dzhz-ui/ui")
```

```kotlin
commonMain.dependencies { implementation(project(":ui")) }
```

The build script of the library now runs inside your project, which takes two more steps:

- In your root `build.gradle.kts`, declare the plugins the library uses with `apply false`. Copy them from the `build.gradle.kts` in the root of the library.
- Every `libs.*` used in `ui/build.gradle.kts` needs an entry with the same name in your `gradle/libs.versions.toml`.

If you also need `markdown`, add `:markdown` in the same way. It depends on `:ui`, so that name has to stay.

## The two outer layers

```kotlin
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.glass.GlassWindow
import io.github.dzhz.ui.glass.live.glassEffectsSupported
import io.github.dzhz.ui.theme.DzhzTheme

@Composable
fun App(dynamicColor: Boolean = false) = DzhzTheme(dynamicColor = dynamicColor) {
    GlassWindow(glass = glassEffectsSupported) {
        var taps by remember { mutableIntStateOf(0) }
        Box(Modifier.fillMaxSize().background(DzhzTheme.colors.page).padding(24.dp), Alignment.Center) {
            PillButton(if (taps == 0) "Tap me" else "Tapped $taps times", { taps++ }, primary = true)
        }
    }
}
```

- `DzhzTheme` provides colors, fonts, haptics and press feedback. See [Theme](/en/guide/theme).
- `GlassWindow` is the root of the window. Dialogs, sheets and menus are drawn inside it, and the frosted glass of menus samples it. Use one per window.

`glass` decides whether pages use glass top bars. `glassEffectsSupported` tells whether the device can draw them.

The built-in text is Chinese by default. See [Built-in text](/en/guide/theme#built-in-text) to switch it to English.

## Entry points

Android:

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { App() }
    }
}
```

Desktop, with an extra dependency on `compose.desktop.currentOs`:

```kotlin
fun main() = singleWindowApplication(title = "Sample") { App() }
```

On desktop the library assumes there is no GPU acceleration and draws no glass. Your app has to report whether the window is rendered by the GPU or in software, and report again when that changes at runtime:

```kotlin
fun main() = singleWindowApplication(title = "Sample") {
    LaunchedEffect(window) {
        fun sync() {
            DesktopGraphics.accelerated = window.renderApi !in
                setOf(GraphicsApi.UNKNOWN, GraphicsApi.SOFTWARE_FAST, GraphicsApi.SOFTWARE_COMPAT)
        }
        window.onRenderApiChanged(::sync)
        sync()
    }
    App()
}
```

`DesktopGraphics` is in `io.github.dzhz.ui.glass.live` and `GraphicsApi` in `org.jetbrains.skiko`.

Web:

```kotlin
@OptIn(ExperimentalComposeUiApi::class)
fun main() = ComposeViewport(document.body!!) { App() }
```

`document` comes from `kotlinx.browser`, which needs a dependency on `org.jetbrains.kotlinx:kotlinx-browser`.

iOS:

```kotlin
fun MainViewController() = ComposeUIViewController { App() }
```

## Remembering settings

The library reads and writes a few settings of its own, such as whether haptics are on. By default they are kept in memory and lost on restart. At startup, before using any component, connect `UiStore.open` to your own storage:

```kotlin
UiStore.open = { name ->
    object : UiStore {
        override fun getBoolean(key: String, default: Boolean) = settings.getBoolean("$name.$key", default)
        override fun putBoolean(key: String, value: Boolean) = settings.putBoolean("$name.$key", value)
    }
}
```

Replace `settings` with the key-value storage of your app. `UiStore` is in `io.github.dzhz.ui.platform`. See [Text, dates and settings](/en/guide/words) for more.

## License

The library is released under GPL-3.0, and the directories `ui/glass/live` and `ui/glass/menu` under MPL 2.0. Check that this suits your app before using it.

## HarmonyOS

Use a separate [CPF-KMP-CMP](https://gitcode.com/CPF-KMP-CMP) build with Kotlin `2.4.21-0.1.0`, Compose `1.12.0-0.1.0` and Skia. See `demo-ohos/build.gradle.kts` and `demo-ohos/settings.gradle.kts` for plugin and repository setup.

### Add the UI module

In the HarmonyOS project's `settings.gradle.kts`, adjust the path to your checkout.

```kotlin
include(":dzhz-ui")
project(":dzhz-ui").projectDir = file("../compose-dzhz-ui/ui/ohos")
```

Add `implementation(project(":dzhz-ui"))` to the app's `commonMain.dependencies`. This module builds the UI library for `ohosArm64` and `ohosX64`. The sample app handles Markdown, math fonts and icons separately in `demo-ohos/client`.

Link the host's `libentry.so` against `librawfile.z.so` for the resource APIs that Compose calls during startup. If your linker drops indirect dependencies, see `demo-ohos/host/entry/src/main/cpp/CMakeLists.txt` for how to keep this library. Run `bash demo-ohos/tools/build.sh --simulator` to build the x86_64 debug HAP.

| Dependency | HarmonyOS build |
| --- | --- |
| `miuix-nav` | [Team build](https://github.com/xjtu-dzhz/miuix-ohos/tree/92c24e224920736d0bb9805f5eb9396f57c92dc0/harmony) of `io.github.jimmywang0417:miuix-nav:0.9.5-ohos.1-SNAPSHOT`, including its core, material and squircle dependencies |
| `material-color-utilities` | [Team build](https://github.com/xjtu-dzhz/material-color-utilities-ohos/tree/3a8f0a7fe34d6e9ad4ec01e2b5ec63d7f3eadb6d/harmony) of `io.github.xjtu-dzhz:material-color-utilities:6.1.0-ohos.1` for color calculations |
| `graphics-shapes` | Shares the CPF `org.jetbrains.androidx.graphics:graphics-shapes:1.1.0-0.1.0` KLIB with Material 3 |

By default, `demo-ohos/tools/link.sh` runs `team-libs.py` to build both architectures from pinned commits in the two team repositories. The script publishes the artifacts to `demo-ohos/build/team-maven`. Before invoking Gradle directly, set `CPF_KOTLIN_NATIVE_HOME` and run `python3 demo-ohos/tools/team-libs.py` from the repository root. Repeat this step if you clean the Maven directory.

For a separate host, copy the `exclusiveContent` filter from `demo-ohos/settings.gradle.kts` and point it at this Maven directory. Keep the filters for the root and platform modules. If you already have the same artifacts, use `-PteamRepository=<path-or-URL>` or `-PteamRepository=mavenLocal`. With the shell scripts, set `ORG_GRADLE_PROJECT_teamRepository` to skip building the team dependencies.

### Hosts that already compile these dependencies

If the host already supplies all three, skip the module above and add the UI sources to its existing source sets. Compile each dependency once to avoid Kotlin/Native `already bound` errors.

```kotlin
val ui = rootProject.file("../compose-dzhz-ui/ui/src")
kotlin.sourceSets {
    for (name in listOf("commonMain", "skikoMain", "ohosMain")) {
        getByName(name).kotlin.srcDir(ui.resolve("$name/kotlin"))
    }
}
```

Keep `skikoMain` and `ohosMain` separate for platform declarations and implementations. The former depends on `commonMain`, the latter on `skikoMain`. See `ui/ohos/build.gradle.kts` for other dependencies.

### Markdown, math and syntax highlighting

The sample resolves the following KLIBs from the CPF Maven repository. Gradle selects the architecture. See `demo-ohos/client/build.gradle.kts` and the [CPF 2.4 library list](https://gitcode.com/CPF-KMP-CMP/docs/blob/main-2.4/zh-cn/深入开发/三方库.md).

| Module | Use |
| --- | --- |
| `org.jetbrains:markdown:0.7.7-0.1.0` | Parse GFM blocks including headings, fences and tables |
| `org.jetbrains.kotlinx:kotlinx-collections-immutable:0.5.0-0.1.0` | Store parsed blocks in a persistent list |
| `io.github.huarangmeng:latex-renderer:1.4.7-0.1.0` | Parse, measure and lay out formulas |
| `dev.snipme:highlights:1.1.0-0.1.0-01` | Highlight code blocks |

When including `markdown/src/commonMain/kotlin`, exclude `DefaultMarkdownBackend.kt` and add `markdown/src/ohosMain/kotlin` to the same source set. Compose handles inline styles, links, images and streaming updates. The HarmonyOS adapter converts the measured formula size to a placeholder using the current window density.

The link task calls `copyLatexFonts` to extract the renderer resources for the same version and architecture. The packaging script copies `composeResources` into `resources/rawfile` and checks the paths and contents of all 21 fonts. Review those checks when upgrading the renderer. Only Material icon sources remain in `demo-ohos/sources.lock`.

### Connect the window

Pass the main window's `getWindowProperties().id` from ArkTS to the Compose entry point. See `demo-ohos/host` and `Main.ohos.kt` for a working example.

```kotlin
import io.github.dzhz.ui.platform.ProvideOhosWindow

// Inside ComposeArkUIViewController
ProvideOhosWindow(windowId) {
    App()
}
```

Declare `ohos.permission.VIBRATE` in `module.json5` to use `LocalHapticFeedback`. The sample host uses system presets for ticks, frequent ticks, context clicks, confirmation and rejection, with short vibrations as a fallback. It skips vibration while muted, in the background or without a vibrator.

Status bar icons follow the theme, with a temporary light override for dark headers. `KeepScreenOn(true)` pauses in the background and releases the request when its last owner leaves. Apps with their own window implementation can continue to supply `LocalSkikoWindow`.

For display and input changes, follow the host in `demo-ohos/host/entry/src/main/ets/pages`. Register listeners on the current window and remove them when it closes.

```kotlin
import io.github.dzhz.ui.platform.OhosWindowEnvironment
import io.github.dzhz.ui.platform.ProvideOhosWindow

ProvideOhosWindow(
    windowId = windowId,
    refreshRate = refreshRate,          // Display.refreshRate in Hz
    displayShortSideDp = shortSideDp,    // Short side in pixels divided by densityPixels
    touchExploration = touchExploration,
    environment = OhosWindowEnvironment(
        seed = brandColor,
        creasePx = crease,               // IntRect? in window coordinates
        pointer = hasPointer,
        fontWeightScale = weightScale,
    ),
) {
    App(dynamicColor = true)
}
```

The single-argument overload assumes 60 Hz, a 412 dp short side and touch exploration off. Both overloads forward active frame rate requests to CPF. Mesh gradients request 30 fps and silk light requests 60 fps. The requests end with the animation. The system chooses the actual rate.

`WindowEnvironment.ets` reads the ArkUI brand color and clips the crease to the window. When dynamic color is enabled, explicit and wallpaper seeds take precedence over the system color. A two-pane layout follows a crease spanning the layout when both sides have at least 180 dp. Vertical creases separate columns and horizontal creases separate rows.

`InteractionSettings.ets` monitors peripherals and system settings. A mouse, touchpad or full keyboard selects the pointer profile by default. Glass top bar titles follow system font weight. Body text uses the Compose font settings.

Set `OHOS_SDK_HOME` to the SDK's `openharmony` directory and run `node --test demo-ohos/tools/test-host.cjs` from the repository root to test event handling and listener cleanup with mock events.

### Sensitive content

Use one `ProvideOhosWindow` per window. By default, `privacy = null` leaves the system privacy switch entirely under host control. The library cannot observe external changes to that switch, so menus always use an opaque background. Wait for the system to confirm protection before showing sensitive content.

To delegate the switch, declare and obtain `ohos.permission.PRIVACY_WINDOW` first. Create one `WindowHost` per native window on the UI thread. Pass its `environment` to the display overload above. Reuse the same owner when recreating the page or Compose controller. Call `close()` only after the native window is destroyed. Use `request()` for all host requests while delegated.

```kotlin
import io.github.dzhz.ui.platform.OhosWindowEnvironment
import io.github.dzhz.ui.platform.OhosWindowPrivacy

class WindowHost(windowId: Int) {
    val privacy = OhosWindowPrivacy(windowId)
    val environment = OhosWindowEnvironment(privacy = privacy)

    fun protectWindow(enabled: Boolean) = privacy.request(enabled)
    fun retry() = privacy.sync()
    fun onWindowStageDestroy() = privacy.close()
}
```

- Use the default `false` or call `privacy.request(false)` to request protection only for `Modifier.sensitive()`. These components skip drawing their content until protection is confirmed. Other regular page components remain visible. The demo uses non-sensitive examples and only requests vibration permission.
- Call `privacy.request(true)` to protect the entire window. The children of `ProvideOhosWindow` enter composition only after system confirmation. Keep the request state and any failure message outside the provider so they survive content removal.
- `OhosWindowEnvironment.onPrivacyProtectionChanged` reports an `OhosPrivacyStatus`. Only `Protected` confirms system protection. `EnablePending` and `ReleasePending` indicate that enabling or releasing protection still needs confirmation. `Idle` means the library has no pending request. Both operations get three delayed retries and a new check on foreground entry. After the retries, call `privacy.sync()` on the UI thread to retry without changing the request.

Overlays can draw outside the sensitive node. While activation is pending, the library also suspends drawing its overlays, notices, menus and separate dialogs for the window. Existing layers stay in composition and can resume drawing after confirmation. For custom popups, wait for `Protected` before composing sensitive content. With the default CPF Compose UI `1.12.0-0.1.0` configuration, `Dialog` and `Popup` draw on the same native window through `CanvasLayersComposeScene`. Check system protection separately for each additional native window.

Any protection request disables menu snapshots. The library only releases protection it enabled, and only after the host and the last sensitive component release their requests. A pre-existing privacy setting is preserved.

### Images and menus

The decoder rejects images over 64 million pixels. On API 18 and later, Image Kit handles ordinary JPEGs of at least one megapixel when both target dimensions are at most half the original. Skia handles orientation changes, non-sRGB images, transparency, decoding errors and mismatched output dimensions.

Wallpaper requests share a decode for the same image and window size. Call `setOhosLowMemory(true)` on the UI thread during memory pressure to clear wallpaper caches and lower the default bitmap budget from 32 MiB to 8 MiB. The default image cache shrinks on its next read or write. Visible pages retain their images. Call `setOhosLowMemory(false)` on returning to the foreground. Use `clearWallpaperCaches()` to release just the wallpaper caches.

In delegated mode, `AppDropdownMenu` captures the current window once on opening and uses Skia to blur a thumbnail at roughly one tenth of the width and height. The snapshot is discarded on dismissal, resize or sensitive content. The menu uses an opaque background on API 17, in privacy mode, with reduced effects or if capture fails.

### In-app transitions

Compose draws both pages and the transition. Call `rememberZoomOrigin` and place `zoom.modifier` after the outer padding and before the background. Call `zoom.open(route) { push(route) }` on tap. In `push`, call `ExpandOrigins.onPush` before adding the route to the stack. On return, `PageHost` locates the original card. Nested hosts share one overlay. See `ShowApp.kt` and `PageDemos.kt`.

For a full-width header at the top of the destination, use `rememberHeaderZoomOrigin(shape, height)` as in the album in `TripPage.kt`. Pass the destination header height and draw the cover using progress from the card (0) to the header (1). The cover fades once the image and title align.

A `RoundDialog` opened directly from a cover card or timetable cell shares its origin and title. Dialogs opened later or without an origin appear in the center.

See `WindowMotion.ets` and `Main.ohos.kt` for providing `LocalWindowCornerRadiusPx` and `LocalReducedEffects` outside the theme. On API 23 and later, the host monitors the window, display and system reduced motion setting. Only full-screen windows use the physical display radius in pixels. Use zero in split screen, on older versions and when the radius is unavailable. Reduced motion skips card expansion and dialog morphing. These transitions run within the app and require no cross-app protocol.
