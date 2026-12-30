plugins {
    kotlin("multiplatform")
    kotlin("plugin.compose")
    id("org.jetbrains.compose")
}

kotlin {
    ohosArm64()
    ohosX64()
    applyDefaultHierarchyTemplate()
    sourceSets {
        commonMain {
            kotlin.srcDir("../src/commonMain/kotlin")
            dependencies {
                api(project(":ui"))
                implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.11.0-0.1.0")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0-0.1.0")
            }
        }
        ohosMain {
            kotlin.srcDir("../src/ohosMain/kotlin")
            dependencies {
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0-0.1.0")
            }
        }
    }
}
