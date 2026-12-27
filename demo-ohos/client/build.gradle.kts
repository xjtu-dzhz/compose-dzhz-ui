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
val deps = rootDir.resolve(".deps")

kotlin {
    val simulator = providers.gradleProperty("ohosSimulator").orNull == "true"
    val target = if (simulator) ohosX64() else ohosArm64()
    val mode = if (simulator) NativeBuildType.DEBUG else NativeBuildType.RELEASE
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
            // 整程序优化要十几 GB 内存，CI 的机器放不下
            freeCompilerArgs += listOf(
                "-Xbinary=smallBinary=true",
                "-Xbinary=codesizeOpt=true",
                "-Xbinary=llvmOptimizationLevel=Os",
                "-Xbinary=runtimeAssertionsMode=ignore",
                "-Xoverride-konan-properties=clangOptFlags.ohos_arm64=-O1 -ffunction-sections -fdata-sections",
                "-Xbackend-threads=1",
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
            kotlin.srcDir(deps.resolve("icons"))
            dependencies {
                implementation(project(":ui"))
                implementation("io.github.huarangmeng:latex-renderer:$latex")
                implementation("org.jetbrains.kotlinx:kotlinx-collections-immutable:0.5.0-0.1.0")
                implementation("org.jetbrains:markdown:0.7.7-0.1.0")
                implementation("dev.snipme:highlights:1.1.0-0.1.0-01")
                implementation("org.jetbrains.compose.material3:material3:$cmp") // 只有公式库用
                implementation("org.jetbrains.compose.components:components-resources:$cmp")
                implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.11.0-0.1.0")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0-0.1.0")
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0-0.1.0")
            }
        }
        ohosMain {
            dependencies {
                api("org.jetbrains.compose.export:export:$cmp")
            }
        }
    }
}
