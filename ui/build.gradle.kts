plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    jvmToolchain(21)
    android {
        namespace = "io.github.dzhz.ui"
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
            api(libs.jb.compose.ui)
            api(libs.jb.compose.foundation)
            api(compose.animation)
            // 只有 nav 包碰它，见 PageStack.kt；类型从那里转出去，所以是 api
            api(libs.miuix.nav.kmp)
            implementation(libs.material.color.utilities)
            api(libs.kotlinx.datetime)
            implementation(libs.compose.ui.backhandler)
            implementation(libs.jb.lifecycle.runtime.compose)
            implementation(libs.navigationevent.compose)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.androidx.graphics.shapes)
        }
        androidMain.dependencies {
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.activity.compose)
        }
        wasmJsMain.dependencies { implementation(libs.kotlinx.browser) }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
        jvmTest.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.compose.material.icons.extended)
        }
    }
}

tasks.withType<Test>().configureEach { maxParallelForks = 3 }
