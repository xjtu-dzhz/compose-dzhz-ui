// 小网页：只编 PartDemos 这批，从上往下铺在一页上，改样子时用它看，比整套演示快得多。
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    jvmToolchain(21)
    jvm()
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName = "lite"
        browser { commonWebpackConfig { outputFileName = "demo.js" } }
        binaries.executable()
    }

    sourceSets {
        commonMain {
            kotlin.srcDir("../demo/src/commonMain/kotlin")
            kotlin.include("**/Demo.kt", "**/DemoPlaces.kt", "**/PartDemos.kt", "**/LastDemos.kt", "**/NewDemos.kt", "**/Gallery.kt")
        }
        commonMain.dependencies {
            implementation(project(":ui"))
            implementation(libs.kotlinx.coroutines.core)
        }
        wasmJsMain {
            kotlin.srcDir("../demo/src/wasmJsMain/kotlin")
            kotlin.include("**/DemoFont.kt", "**/LiteMain.kt")
            resources.srcDir("../demo/src/wasmJsMain/resources")
        }
        wasmJsMain.dependencies { implementation(libs.kotlinx.browser) }
    }
}
