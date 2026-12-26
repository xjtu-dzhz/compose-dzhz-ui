// 演示和展示应用：一份代码，官网里嵌的、安卓、iOS、桌面上装的都是它。
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    jvmToolchain(21)
    android {
        namespace = "io.github.dzhz.ui.demo"
        compileSdk { version = release(37) { minorApiLevel = 2 } }
        minSdk = 31
    }
    jvm()
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName = "demo"
        browser { commonWebpackConfig { outputFileName = "demo.js" } }
        binaries.executable()
    }
    listOf(iosArm64(), iosSimulatorArm64()).forEach { it.binaries.framework { baseName = "DemoKit"; isStatic = true } }

    sourceSets {
        commonMain.dependencies {
            api(project(":ui"))
            api(project(":markdown"))
            implementation(libs.compose.material.icons.extended)
            implementation(libs.kotlinx.coroutines.core)
        }
        jvmMain.dependencies { implementation(compose.desktop.currentOs) }
        wasmJsMain.dependencies { implementation(libs.kotlinx.browser) }
    }
}

compose.desktop {
    application { mainClass = "io.github.dzhz.ui.demo.MainKt" }
}
