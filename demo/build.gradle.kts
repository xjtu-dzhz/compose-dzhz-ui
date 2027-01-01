// 演示和展示应用：一份代码，官网里嵌的、安卓、iOS、桌面上装的都是它。
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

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
            implementation(libs.kotlinx.coroutines.core)
        }
        jvmMain.dependencies { implementation(compose.desktop.currentOs) }
        jvmTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
        wasmJsMain.dependencies { implementation(libs.kotlinx.browser) }
    }
}

val buildNumber = providers.gradleProperty("buildNumber").orElse("0").get()

compose.desktop {
    application {
        mainClass = "io.github.dzhz.ui.demo.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Dmg, TargetFormat.Deb)
            packageName = "dzhz-ui"
            description = "dzhz-ui demo"
            vendor = "xjtu-dzhz"
            // 安装包只认三段数字，末一段用打包序号，新包才能盖掉旧包
            packageVersion = "0.1.$buildNumber"
            modules("jdk.unsupported")
            windows {
                iconFile.set(project.file("icons/windows.ico"))
                menu = true
                shortcut = true
                perUserInstall = true
                upgradeUuid = "6d0a9f0e-5b0b-4a53-9d0c-3c2f7f1b8e41"
            }
            macOS {
                iconFile.set(project.file("icons/macos.icns"))
                bundleID = "io.github.dzhz.ui.demo"
                packageVersion = "1.0.$buildNumber" // macOS 不收 0 开头的版本号
            }
            linux { iconFile.set(project.file("icons/linux.png")) }
        }
    }
}
