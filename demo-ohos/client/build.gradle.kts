// 做法参考 xjtu-dzhz/dzhz 的鸿蒙移植（JimmyWang0417，GPL-3.0）。
import org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType

plugins {
    kotlin("multiplatform") version "2.4.21-0.1.0"
    kotlin("plugin.serialization") version "2.4.21-0.1.0"
    kotlin("plugin.compose") version "2.4.21-0.1.0"
    id("org.jetbrains.compose") version "1.12.0-0.1.0"
}

val cmp = "1.12.0-0.1.0"
val repo = rootDir.parentFile
val deps = rootDir.resolve(".deps")
val nav = "top/yukonga/miuix/kmp"

/** 没有鸿蒙版的依赖，拿发布的源码一起编；由 tools/sources.sh 下载并核对哈希。 */
val portedSources = tasks.register<Sync>("portedSources") {
    inputs.file(buildFile)
    into(layout.buildDirectory.dir("ported"))
    duplicatesStrategy = DuplicatesStrategy.FAIL
    for (jar in listOf("squircle", "material", "nav", "kolor", "highlights", "latex-base", "latex-parser", "latex-renderer", "collections")) {
        from(zipTree(deps.resolve("$jar.jar"))) {
            include("commonMain/**/*.kt", "skikoMain/**/*.kt", "nativeMain/**/*.kt")
            if (jar == "latex-renderer") include("appleMain/**/*.kt")
        }
    }
    // 资源清单和平台名在公式库里各端各写一份，JVM 那份不含 Java 接口，可以直接用
    from(zipTree(deps.resolve("latex-renderer-jvm.jar"))) { include("jvmMain/**/Platform.jvm.kt", "jvmMain/**/ActualResourceCollectors.kt") }
    from(deps.resolve("icons")) { into("commonMain") }
    // 1.12 的鸿蒙移植还没有 computedStateOf，和 derivedStateOf 用法一样
    eachFile {
        if (path.startsWith("commonMain/$nav/")) {
            filter { line: String ->
                if (line == "import androidx.compose.runtime.computedStateOf") "import androidx.compose.runtime.derivedStateOf as computedStateOf" else line
            }
        }
    }
    // 取色库靠 Poko 插件生成 equals，这里换成 data class
    for ((path, kind) in mapOf(
        "dynamiccolor/DynamicColor.kt" to "data", "dynamiccolor/ToneDeltaPair.kt" to "data", "palettes/CorePalettes.kt" to "data",
        "hct/Cam16.kt" to "@ConsistentCopyVisibility data", "hct/ViewingConditions.kt" to "@ConsistentCopyVisibility data",
    )) filesMatching("commonMain/$path") {
        filter { line: String ->
            when (line) {
                "import dev.drewhamilton.poko.Poko" -> ""
                "@Poko" -> kind
                else -> line
            }
        }
    }
    // data class 自带 copy，删掉手写的
    filesMatching("commonMain/dynamiccolor/DynamicColor.kt") {
        var inCopy = false
        filter { line: String ->
            when {
                line == "  internal fun copy(" -> { inCopy = true; "" }
                inCopy -> { if (line == "  )") inCopy = false; "" }
                else -> line
            }
        }
    }
    // 数组换成列表，相等才按内容比
    filesMatching("commonMain/hct/ViewingConditions.kt") {
        filter { line: String ->
            when (line) {
                "  @Poko.ReadArrayContent internal val rgbD: DoubleArray," -> "  internal val rgbD: List<Double>,"
                "      return ViewingConditions(n, aw, nbb, ncb, c, nc, rgbD, fl, fl.pow(0.25), z)" ->
                    "      return ViewingConditions(n, aw, nbb, ncb, c, nc, rgbD.toList(), fl, fl.pow(0.25), z)"
                else -> line
            }
        }
    }
}

fun ported(set: String) = portedSources.map { it.destinationDir.resolve(set) }

kotlin {
    compilerOptions { freeCompilerArgs.add("-Xreturn-value-checker=check") } // kotlinx-collections-immutable 的源码要开着它编
    ohosArm64 {
        binaries.sharedLib(listOf(NativeBuildType.RELEASE)) {
            baseName = "kn"
            export("org.jetbrains.compose.export:export:$cmp")
            linkerOpts("--icf=safe", "--build-id")
            // 整程序优化要十几 GB 内存，CI 的机器放不下
            freeCompilerArgs += listOf(
                "-Xbinary=cExportEntryPointsPath=${file("c_export_entry_points.txt").absolutePath}",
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
            for (module in listOf("ui", "markdown", "demo")) kotlin.srcDir(repo.resolve("$module/src/commonMain/kotlin"))
            kotlin.srcDir(ported("commonMain"))
            dependencies {
                implementation("org.jetbrains.compose.foundation:foundation:$cmp")
                implementation("org.jetbrains.compose.material3:material3:$cmp") // 只有公式库用
                implementation("org.jetbrains.compose.ui:ui-backhandler:$cmp")
                implementation("org.jetbrains.compose.components:components-resources:$cmp")
                implementation("org.jetbrains.androidx.graphics:graphics-shapes:1.1.0-0.1.0")
                implementation("org.jetbrains.androidx.navigationevent:navigationevent-compose:$cmp")
                implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.11.0-0.1.0")
                implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0-0.1.0")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0-0.1.0")
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0-0.1.0")
                implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.8.0-0.1.0")
            }
        }
        val skikoMain by creating {
            dependsOn(commonMain.get())
            kotlin.srcDir(repo.resolve("ui/src/skikoMain/kotlin"))
            kotlin.srcDir(ported("skikoMain"))
        }
        ohosMain {
            dependsOn(skikoMain)
            dependsOn(nativeMain.get())
            kotlin.srcDir(repo.resolve("ui/src/ohosMain/kotlin"))
            for (set in listOf("nativeMain", "appleMain", "jvmMain")) kotlin.srcDir(ported(set))
            dependencies {
                implementation("org.jetbrains.kotlinx:atomicfu:0.33.0-0.1.0")
                api("org.jetbrains.compose.export:export:$cmp")
            }
        }
        ohosArm64Main { dependsOn(ohosMain.get()) }
    }
}
