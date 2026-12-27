// 鸿蒙应用可以直接引入此模块。只编译库和它的依赖，不需要展示应用或 ArkTS 宿主。
import java.security.MessageDigest

plugins {
    kotlin("multiplatform")
    kotlin("plugin.compose")
    id("org.jetbrains.compose")
}

val cmp = "1.12.0-0.1.0"
val miuix = "0.9.5-rc03"
val nav = "top/yukonga/miuix/kmp"

// 这两套库的发布物没有 OHOS 变体。只取导航所需的三个模块和配色算法，校验后再展开。
val pins = mapOf(
    "top.yukonga.miuix.kmp:miuix-squircle:$miuix" to "ab1bcfa3b2010d94f536adcacc613fc4a112102d433b765db6210f779962a663",
    "top.yukonga.miuix.kmp:miuix-material:$miuix" to "90e7a28f03b2e291cd4a5ee818221e8d68252ae116d53d7ca748759acfebd9cc",
    "top.yukonga.miuix.kmp:miuix-nav:$miuix" to "880ad7bf475c3c916326f6553bc907ecbd3704ae34d9e3aa9ff858e103d65324",
    "com.materialkolor:material-color-utilities:6.1.0" to "ab1118cf96022aa0f4d4b8be5a3708df04712a1e9a01b15f824ddb9ae753b180",
)
val sources = configurations.create("ohosSources") {
    isCanBeConsumed = false
    isTransitive = false
}
dependencies {
    for (module in pins.keys) add(sources.name, "$module:sources@jar")
}

val portedSources = tasks.register<Sync>("portedSources") {
    inputs.file(buildFile)
    inputs.files(sources)
    into(layout.buildDirectory.dir("ported"))
    duplicatesStrategy = DuplicatesStrategy.FAIL
    doFirst {
        for (artifact in sources.resolvedConfiguration.resolvedArtifacts) {
            val id = artifact.moduleVersion.id
            val sha = MessageDigest.getInstance("SHA-256").digest(artifact.file.readBytes()).toHexString()
            check(pins.getValue("$id") == sha) { "鸿蒙依赖源码校验失败：$id" }
        }
    }
    from(sources.elements.map { files -> files.map { zipTree(it.asFile) } }) {
        include("commonMain/**/*.kt", "skikoMain/**/*.kt")
    }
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

kotlin {
    ohosArm64()
    ohosX64()
    applyDefaultHierarchyTemplate()
    sourceSets {
        commonMain {
            kotlin.srcDir("../src/commonMain/kotlin")
            kotlin.srcDir(portedSources.map { it.destinationDir.resolve("commonMain") })
            dependencies {
                api("org.jetbrains.compose.foundation:foundation:$cmp")
                api("org.jetbrains.kotlinx:kotlinx-datetime:0.8.0-0.1.0")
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
            kotlin.srcDir(portedSources.map { it.destinationDir.resolve("skikoMain") })
        }
        ohosMain {
            dependsOn(skikoMain)
            kotlin.srcDir("../src/ohosMain/kotlin")
        }
    }
}
