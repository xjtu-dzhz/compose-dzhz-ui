// 做法参考 xjtu-dzhz/dzhz 的鸿蒙移植（JimmyWang0417，GPL-3.0）。
import org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType

plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    kotlin("plugin.compose")
    id("org.jetbrains.compose")
}

val cmp = "1.12.0-0.1.0"
val repo = rootDir.parentFile
val deps = rootDir.resolve(".deps")

/** 没有鸿蒙版的依赖，拿发布的源码一起编；由 tools/sources.sh 下载并核对哈希。 */
val portedSources = tasks.register<Sync>("portedSources") {
    inputs.file(buildFile)
    into(layout.buildDirectory.dir("ported"))
    duplicatesStrategy = DuplicatesStrategy.FAIL
    for (jar in listOf("highlights", "latex-base", "latex-parser", "latex-renderer", "collections")) {
        from(zipTree(deps.resolve("$jar.jar"))) {
            include("commonMain/**/*.kt", "nativeMain/**/*.kt")
            if (jar == "latex-renderer") include("appleMain/**/*.kt")
        }
    }
    // 资源清单和平台名在公式库里各端各写一份，JVM 那份不含 Java 接口，可以直接用
    from(zipTree(deps.resolve("latex-renderer-jvm.jar"))) { include("jvmMain/**/Platform.jvm.kt", "jvmMain/**/ActualResourceCollectors.kt") }
    from(deps.resolve("icons")) { into("commonMain") }
}

fun ported(set: String) = portedSources.map { it.destinationDir.resolve(set) }

kotlin {
    compilerOptions { freeCompilerArgs.add("-Xreturn-value-checker=check") } // kotlinx-collections-immutable 的源码要开着它编
    val simulator = providers.gradleProperty("ohosSimulator").orNull == "true"
    val target = if (simulator) ohosX64() else ohosArm64()
    val mode = if (simulator) NativeBuildType.DEBUG else NativeBuildType.RELEASE
    target.binaries.sharedLib(listOf(mode)) {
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
            kotlin.srcDir(ported("commonMain"))
            dependencies {
                implementation(project(":ui"))
                implementation("org.jetbrains.compose.material3:material3:$cmp") // 只有公式库用
                implementation("org.jetbrains.compose.components:components-resources:$cmp")
                implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.11.0-0.1.0")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0-0.1.0")
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0-0.1.0")
            }
        }
        ohosMain {
            for (set in listOf("nativeMain", "appleMain", "jvmMain")) kotlin.srcDir(ported(set))
            dependencies {
                implementation("org.jetbrains.kotlinx:atomicfu:0.33.0-0.1.0")
                api("org.jetbrains.compose.export:export:$cmp")
            }
        }
    }
}
