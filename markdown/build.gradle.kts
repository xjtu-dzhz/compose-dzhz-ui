// Markdown、公式和代码高亮。公式字体不小，单独一个模块，用不到的应用不必带上。
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    jvmToolchain(21)
    android {
        namespace = "io.github.dzhz.ui.markdown"
        compileSdk { version = release(37) { minorApiLevel = 2 } }
        minSdk = 31
    }
    jvm()
    iosArm64()
    iosSimulatorArm64()
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs { browser() }

    sourceSets {
        // 桌面、网页、iOS 都跑在 Skia 上，共用一份
        val skikoMain = create("skikoMain") { dependsOn(commonMain.get()) }
        jvmMain.get().dependsOn(skikoMain)
        wasmJsMain.get().dependsOn(skikoMain)
        // 手写了 dependsOn，默认层级不再套用，iosMain 要自己建
        val iosMain = create("iosMain") { dependsOn(skikoMain) }
        getByName("iosArm64Main").dependsOn(iosMain)
        getByName("iosSimulatorArm64Main").dependsOn(iosMain)

        commonMain.dependencies {
            api(project(":ui"))
            implementation(libs.latex.renderer)
            implementation(libs.latex.fonts.katex)
            implementation(libs.highlights)
        }
        commonTest.dependencies { implementation(kotlin("test")) }
        jvmTest.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
