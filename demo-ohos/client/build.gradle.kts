// 做法参考 xjtu-dzhz/dzhz 的鸿蒙移植（JimmyWang0417，GPL-3.0）。
import org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType

plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    kotlin("plugin.compose")
    id("org.jetbrains.compose")
}

val cmp = "1.12.0-0.1.0"
val latex = "1.4.7-0.1.0"
val repo = rootDir.parentFile

val weatherPressMode = providers.gradleProperty("weatherPress").orElse("off").get().also {
    require(it in setOf("off", "now", "one", "two")) {
        "Invalid -PweatherPress=$it. Expected one of: off, now, one, two"
    }
}
val boardPreDrawMode = when (val raw = providers.gradleProperty("boardPreDraw").orElse("off").get()) {
    "off", "false" -> "off"
    "single", "true" -> "single"
    "minimal4" -> "minimal4"
    "minimal6" -> "minimal6"
    "minimal8" -> "minimal8"
    else -> error("Invalid -PboardPreDraw=$raw. Expected one of: off, false, true, single, minimal4, minimal6, minimal8")
}
val coldLaunchHoldMs = providers.gradleProperty("coldLaunchHoldMs").orElse("0").get().toIntOrNull()?.also {
    require(it in setOf(0, 250, 400, 600, 1200, 1500, 2000, 2500)) {
        "Invalid -PcoldLaunchHoldMs=$it. Expected one of: 0, 250, 400, 600, 1200, 1500, 2000, 2500"
    }
} ?: error("Invalid -PcoldLaunchHoldMs: must be an integer")
val xcompFrameRateEnabled = when (val raw = providers.gradleProperty("xcompFrameRate").orElse("off").get()) {
    "off", "false" -> false
    "on", "true" -> true
    else -> error("Invalid -PxcompFrameRate=$raw. Expected one of: off, false, on, true")
}
val openFirstFrameSeedEnabled = when (val raw = providers.gradleProperty("openFirstFrameSeed").orElse("off").get()) {
    "off", "false" -> false
    "on", "true" -> true
    else -> error("Invalid -PopenFirstFrameSeed=$raw. Expected one of: off, false, on, true")
}
val detailStagedEnabled = when (val raw = providers.gradleProperty("detailStaged").orElse("off").get()) {
    "off", "false" -> false
    "on", "true" -> true
    else -> error("Invalid -PdetailStaged=$raw. Expected one of: off, false, on, true")
}
val coldCardWarmupMode = when (val raw = providers.gradleProperty("coldCardWarmup").orElse("off").get()) {
    "off", "false" -> "off"
    "on", "true", "cold" -> "cold"
    "always" -> "always"
    "real" -> "real"
    "real_always" -> "real_always"
    else -> error("Invalid -PcoldCardWarmup=$raw. Expected one of: off, false, on, true, cold, always, real, real_always")
}
val warmLaunchHoldMs = providers.gradleProperty("warmLaunchHoldMs").orElse("0").get().toIntOrNull()?.also {
    require(it in setOf(0, 200, 350, 500, 1000, 1200)) {
        "Invalid -PwarmLaunchHoldMs=$it. Expected one of: 0, 200, 350, 500, 1000, 1200"
    }
} ?: error("Invalid -PwarmLaunchHoldMs: must be an integer")
val blurQuantizeEnabled = when (val raw = providers.gradleProperty("blurQuantize").orElse("off").get()) {
    "off", "false" -> false
    "on", "true" -> true
    else -> error("Invalid -PblurQuantize=$raw. Expected one of: off, false, on, true")
}
val frameSchedulerMode = when (val raw = providers.gradleProperty("frameScheduler").orElse("off").get()) {
    "off", "false" -> "off"
    "seq", "sequential" -> "seq"
    "heavy", "heavyfirst", "heavy_first" -> "heavy"
    else -> error("Invalid -PframeScheduler=$raw. Expected one of: off, seq, heavy")
}
val detailAsyncDelayMs = providers.gradleProperty("detailAsyncDelayMs").orElse("0").get().toIntOrNull()?.also {
    require(it in setOf(0, 50)) {
        "Invalid -PdetailAsyncDelayMs=$it. Expected one of: 0, 50"
    }
} ?: error("Invalid -PdetailAsyncDelayMs: must be an integer")
val skipPopOffscreenEnabled = when (val raw = providers.gradleProperty("skipPopOffscreen").orElse("off").get()) {
    "off", "false" -> false
    "on", "true" -> true
    else -> error("Invalid -PskipPopOffscreen=$raw. Expected one of: off, false, on, true")
}
val cachePopBehindEnabled = when (val raw = providers.gradleProperty("cachePopBehind").orElse("off").get()) {
    "off", "false" -> false
    "on", "true" -> true
    else -> error("Invalid -PcachePopBehind=$raw. Expected one of: off, false, on, true")
}
val preblurBehindEnabled = when (val raw = providers.gradleProperty("preblurBehind").orElse("off").get()) {
    "off", "false" -> false
    "on", "true" -> true
    else -> error("Invalid -PpreblurBehind=$raw. Expected one of: off, false, on, true")
}
val preblurDownscale = when (val raw = providers.gradleProperty("preblurDownscale").orElse("0.25").get()) {
    "quarter", "0.25" -> "0.25"
    "eighth", "0.125" -> "0.125"
    else -> error("Invalid -PpreblurDownscale=$raw. Expected one of: quarter, 0.25, eighth, 0.125")
}
val generatedTrialConfigDir = layout.buildDirectory.dir("generated/trialConfig/kotlin")
val generateTrialConfig = tasks.register("generateTrialConfig") {
    inputs.property("weatherPressMode", weatherPressMode)
    inputs.property("boardPreDrawMode", boardPreDrawMode)
    inputs.property("coldLaunchHoldMs", coldLaunchHoldMs)
    inputs.property("xcompFrameRateEnabled", xcompFrameRateEnabled)
    inputs.property("openFirstFrameSeedEnabled", openFirstFrameSeedEnabled)
    inputs.property("detailStagedEnabled", detailStagedEnabled)
    inputs.property("coldCardWarmupMode", coldCardWarmupMode)
    inputs.property("warmLaunchHoldMs", warmLaunchHoldMs)
    inputs.property("blurQuantizeEnabled", blurQuantizeEnabled)
    inputs.property("frameSchedulerMode", frameSchedulerMode)
    inputs.property("detailAsyncDelayMs", detailAsyncDelayMs)
    inputs.property("skipPopOffscreenEnabled", skipPopOffscreenEnabled)
    inputs.property("cachePopBehindEnabled", cachePopBehindEnabled)
    inputs.property("preblurBehindEnabled", preblurBehindEnabled)
    inputs.property("preblurDownscale", preblurDownscale)
    outputs.dir(generatedTrialConfigDir)
    doLast {
        val dir = generatedTrialConfigDir.get().asFile.resolve("io/github/dzhz/ui/demo")
        dir.mkdirs()
        dir.resolve("TrialConfig.kt").writeText(
            """
            |package io.github.dzhz.ui.demo
            |
            |internal const val WEATHER_PRESS_MODE: String = "$weatherPressMode"
            |internal const val BOARD_PRE_DRAW_MODE: String = "$boardPreDrawMode"
            |internal const val COLD_LAUNCH_HOLD_MS: Int = $coldLaunchHoldMs
            |internal const val XCOMP_FRAME_RATE_ENABLED: Boolean = $xcompFrameRateEnabled
            |internal const val OPEN_FIRST_FRAME_SEED: Boolean = $openFirstFrameSeedEnabled
            |internal const val DETAIL_STAGED_ENABLED: Boolean = $detailStagedEnabled
            |internal const val COLD_CARD_WARMUP_MODE: String = "$coldCardWarmupMode"
            |internal const val WARM_LAUNCH_HOLD_MS: Int = $warmLaunchHoldMs
            |internal const val BLUR_QUANTIZE_ENABLED: Boolean = $blurQuantizeEnabled
            |internal const val FRAME_SCHEDULER_MODE: String = "$frameSchedulerMode"
            |internal const val DETAIL_ASYNC_DELAY_MS: Int = $detailAsyncDelayMs
            |internal const val SKIP_POP_OFFSCREEN: Boolean = $skipPopOffscreenEnabled
            |internal const val CACHE_POP_BEHIND: Boolean = $cachePopBehindEnabled
            |internal const val PREBLUR_BEHIND: Boolean = $preblurBehindEnabled
            |internal const val PREBLUR_DOWNSCALE: Float = ${preblurDownscale}f
            |""".trimMargin() + "\n",
        )
    }
}

kotlin {
    val simulator = providers.gradleProperty("ohosSimulator").orNull == "true"
    val ohosBuildType = providers.gradleProperty("ohosBuildType").orElse("release").get().also {
        require(it in setOf("release", "debug")) {
            "Invalid -PohosBuildType=$it. Expected one of: release, debug"
        }
    }
    val ohosBackendThreads = providers.gradleProperty("ohosBackendThreads").orElse("1").get().toIntOrNull()?.also {
        require(it in 1..8) {
            "Invalid -PohosBackendThreads=$it. Expected integer in 1..8"
        }
    } ?: error("Invalid -PohosBackendThreads: must be an integer")
    val target = if (simulator) ohosX64() else ohosArm64()
    val mode = if (simulator || ohosBuildType == "debug") NativeBuildType.DEBUG else NativeBuildType.RELEASE
    // 外壳用 hvigor 打包，必须把同一架构、同版 renderer 发布的字体交给它。
    val renderer = "latex-renderer-${target.name.lowercase()}"
    val fonts = configurations.detachedConfiguration(
        dependencies.create("io.github.huarangmeng:$renderer:$latex:kotlin_resources.kotlin_resources@zip"),
    ).apply { isTransitive = false }
    val copyFonts = tasks.register<Sync>("copyLatexFonts") {
        from(provider { zipTree(fonts.singleFile) })
        include("composeResources/*/font/*.ttf", "composeResources/*/font/*.otf")
        into(layout.buildDirectory.dir("latexFonts/${target.name}"))
    }
    target.binaries.sharedLib(listOf(mode)) {
        linkTaskProvider.configure { dependsOn(copyFonts) }
        baseName = "kn"
        export("org.jetbrains.compose.export:export:$cmp")
        linkerOpts("--icf=safe", "--build-id")
        freeCompilerArgs += listOf("-Xbinary=cExportEntryPointsPath=${file("c_export_entry_points.txt").absolutePath}")
        if (buildType == NativeBuildType.RELEASE) {
            // 整程序优化要十几 GB 内存，CI 默认单线程；本机可通过 -PohosBackendThreads=4 放开多核
            freeCompilerArgs += listOf(
                "-Xbinary=smallBinary=true",
                "-Xbinary=codesizeOpt=true",
                "-Xbinary=llvmOptimizationLevel=Os",
                "-Xbinary=runtimeAssertionsMode=ignore",
                "-Xoverride-konan-properties=clangOptFlags.ohos_arm64=-O1 -ffunction-sections -fdata-sections",
                "-Xbackend-threads=$ohosBackendThreads",
                "-Xdisable-phases=GHAPhase,BuildDFG,DevirtualizationAnalysis,PreCodegenInliner,DCEPhase,Devirtualization,EscapeAnalysis,RemoveRedundantCallsToStaticInitializersPhase",
                "-Xllvm-lto-passes=internalize,globaldce",
            )
        }
    }
    sourceSets {
        commonMain {
            for (module in listOf("markdown", "demo")) kotlin.srcDir(repo.resolve("$module/src/commonMain/kotlin"))
            kotlin.exclude("**/DefaultMarkdownBackend.kt")
            kotlin.srcDir(repo.resolve("markdown/src/ohosMain/kotlin"))
            dependencies {
                implementation(project(":ui"))
                implementation("io.github.huarangmeng:latex-renderer:$latex")
                implementation("dev.snipme:highlights:1.1.0-0.1.0-01")
                implementation("org.jetbrains.compose.material3:material3:$cmp") // 只有公式库用
                implementation("org.jetbrains.compose.components:components-resources:$cmp")
                implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.11.0-0.1.0")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0-0.1.0")
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0-0.1.0")
            }
        }
        ohosMain {
            kotlin.srcDir(generateTrialConfig)
            dependencies {
                api("org.jetbrains.compose.export:export:$cmp")
            }
        }
    }
}
