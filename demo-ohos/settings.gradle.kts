// 鸿蒙单独一个工程：官方的 Kotlin、Compose 不支持鸿蒙，这里用 CPF-KMP-CMP 的移植版（对应 Compose 1.12），
// 和其他平台的版本不能放在一起。库和演示的源码直接从上级目录引，不复制。
pluginManagement {
    repositories {
        maven("https://maven.eazytec-cloud.com/nexus/repository/maven-public/")
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    // 团队的两个仓库发布的是 OHOS KLIB。只允许这些模块使用本地仓库。
    val repo = providers.gradleProperty("teamRepository").orNull
    repositories {
        exclusiveContent {
            forRepository {
                if (repo == "mavenLocal") mavenLocal()
                else maven { url = uri(repo ?: "build/team-maven") }
            }
            filter {
                for (suffix in listOf("", "-ohosarm64", "-ohosx64")) {
                    includeModule("io.github.xjtu-dzhz", "material-color-utilities$suffix")
                    for (module in listOf("nav", "core", "squircle", "material")) {
                        includeModule("io.github.jimmywang0417", "miuix-$module$suffix")
                    }
                }
            }
        }
        maven("https://maven.eazytec-cloud.com/nexus/repository/maven-public/")
        mavenCentral()
    }
}
rootProject.name = "dzhz-ui-ohos"
include(":client")
include(":ui")
include(":rive")
project(":rive").projectDir = file("../rive/ohos")
project(":ui").projectDir = file("../ui/ohos")
