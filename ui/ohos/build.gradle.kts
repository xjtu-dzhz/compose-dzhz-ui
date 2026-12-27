// 鸿蒙应用可以直接引入此模块。只编译库和它的依赖，不需要展示应用或 ArkTS 宿主。

plugins {
    kotlin("multiplatform")
    kotlin("plugin.compose")
    id("org.jetbrains.compose")
}

val cmp = "1.12.0-0.1.0"

kotlin {
    ohosArm64()
    ohosX64()
    applyDefaultHierarchyTemplate()
    sourceSets {
        commonMain {
            kotlin.srcDir("../src/commonMain/kotlin")

            dependencies {
                api("org.jetbrains.compose.foundation:foundation:$cmp")
                api("org.jetbrains.kotlinx:kotlinx-datetime:0.8.0-0.1.0")
                // PageStack 的公开类型用到 NavKey 和 NavBackStack，使用者也需要导航依赖。
                api("io.github.jimmywang0417:miuix-nav:0.9.5-ohos.1-SNAPSHOT")
                implementation("io.github.xjtu-dzhz:material-color-utilities:6.1.0-ohos.1")
                implementation("org.jetbrains.compose.ui:ui-backhandler:$cmp")
                // Material 3 也会引入这份 KLIB，同名源码不能再编一次。
                implementation("org.jetbrains.androidx.graphics:graphics-shapes:1.1.0-0.1.0")
                implementation("org.jetbrains.androidx.navigationevent:navigationevent-compose:$cmp")
                implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.11.0-0.1.0")
                implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0-0.1.0")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0-0.1.0")
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0-0.1.0")
            }
        }
        val skikoMain = create("skikoMain") {
            dependsOn(commonMain.get())
            kotlin.srcDir("../src/skikoMain/kotlin")
        }
        ohosMain {
            dependsOn(skikoMain)
            kotlin.srcDir("../src/ohosMain/kotlin")
        }
    }
}
