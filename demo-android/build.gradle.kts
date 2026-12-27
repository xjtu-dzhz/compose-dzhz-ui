plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "io.github.dzhz.ui.demo.app"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        applicationId = "io.github.dzhz.ui.demo"
        minSdk = 31
        targetSdk = 37
        versionCode = providers.gradleProperty("buildNumber").orElse("1").get().toInt()
        versionName = project.version.toString()
    }
    signingConfigs {
        // 演示应用的签名，公开放在仓库里：谁打的包都能互相覆盖安装。不要拿它签别的应用
        create("demo") {
            storeFile = file("demo.keystore")
            storePassword = "dzhz-ui-demo"
            keyAlias = "demo"
            keyPassword = "dzhz-ui-demo"
        }
    }
    buildTypes {
        debug { signingConfig = signingConfigs.getByName("demo") }
        release { signingConfig = signingConfigs.getByName("demo") }
    }
    buildFeatures { compose = true }
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":demo"))
    implementation(libs.androidx.activity.compose)
}
