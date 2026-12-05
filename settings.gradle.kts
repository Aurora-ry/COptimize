pluginManagement {
    repositories {
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
        maven("https://jitpack.io")
        maven("https://api.xposed.info")
        maven("https://raw.githubusercontent.com/HighCapable/maven-repository/main/repository/releases")
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/public")
        google()
        mavenCentral()
        maven("https://jitpack.io")
        maven("https://api.xposed.info")
        maven("https://raw.githubusercontent.com/HighCapable/maven-repository/main/repository/releases")
    }
}

rootProject.name = "COptimize"
include(":app")
include(":core-c17")
include(":core-onext")
include(":core-lucky")
include(":hidden-api-stub")

listOf("core", "shader", "squircle", "ui", "preference", "icons", "blur", "navigation3-ui")
    .forEach { component ->
        val module = "coui-$component"
        include(":$module")
        project(":$module").projectDir = file("third_party/coui/$module")
    }
