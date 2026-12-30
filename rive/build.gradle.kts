plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

// 桌面安装包在目标平台构建。仅带本机的原生运行时。
val riveHost = run {
    val os = System.getProperty("os.name").lowercase()
    val system = when {
        "mac" in os || "darwin" in os -> "macos"
        "win" in os -> "windows"
        else -> "linux"
    }
    val arch = if (System.getProperty("os.arch").lowercase() in setOf("aarch64", "arm64")) "arm64" else "x64"
    "$system-$arch"
}

kotlin {
    jvmToolchain(21)
    android {
        namespace = "io.github.dzhz.ui.rive"
        compileSdk { version = release(37) { minorApiLevel = 2 } }
        minSdk = 31
    }
    jvm()
    iosArm64()
    iosSimulatorArm64()
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs { browser() }

    sourceSets {
        commonMain.dependencies {
            api(project(":ui"))
            implementation(libs.jb.lifecycle.runtime.compose)
            implementation(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies { api(libs.rive.android) }
        jvmMain.dependencies {
            // Rive-CMP 只借用 C++ 绑定，排除自带的 Compose 控件和其他架构。
            implementation(libs.rive.cmp.jvm.get().toString()) { isTransitive = false }
            runtimeOnly("dev.muazkadan:rive-cmp-runtime-$riveHost:${libs.versions.riveCmp.get()}")
        }
        wasmJsMain.dependencies {
            implementation(npm("@rive-app/canvas-advanced", libs.versions.riveWeb.get()))
            implementation(libs.kotlinx.browser)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
        jvmTest.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.jb.lifecycle.runtime.compose)
        }
    }
}

// 本地可用宿主的素材做集成验收，避免沿用没有素材时的测试结果。
tasks.withType<Test>().configureEach {
    val asset = providers.environmentVariable("DZHZ_RIVE_TEST_ASSET")
    if (asset.isPresent) inputs.file(asset).withPathSensitivity(PathSensitivity.NONE)
}
