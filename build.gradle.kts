plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.compose.multiplatform) apply false
}

// 坐标 io.github.dzhz:ui、io.github.dzhz:markdown；别的工程用 includeBuild 引源码时也按它对上
allprojects {
    group = "io.github.dzhz"
    version = "0.1.0-alpha01"
}
