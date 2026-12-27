// 鸿蒙单独一个工程：官方的 Kotlin、Compose 不支持鸿蒙，这里用 CPF-KMP-CMP 的移植版（对应 Compose 1.12），
// 和其他平台的版本不能放在一起。库和演示的源码直接从上级目录引，不复制。
pluginManagement {
    repositories {
        maven("https://maven.eazytec-cloud.com/nexus/repository/maven-public/")
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        mavenCentral {
            content {
                includeGroup("top.yukonga.miuix.kmp")
                includeGroup("com.materialkolor")
            }
        }
        maven("https://maven.eazytec-cloud.com/nexus/repository/maven-public/")
        mavenCentral()
    }
}
rootProject.name = "dzhz-ui-ohos"
include(":client")
include(":ui")
project(":ui").projectDir = file("../ui/ohos")
