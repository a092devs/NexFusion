pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        maven(url = "https://maven-central.storage-download.googleapis.com/maven2/")
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        flatDir {
            dirs(rootDir.resolve("libs"))
        }
        google()
        mavenCentral()
        maven(url = "https://maven-central.storage-download.googleapis.com/maven2/")
        maven(url = "https://api.xposed.info")
    }
}

plugins {
    id("com.android.settings") version ("9.2.1")
}

android {
    compileSdk = 37
    minSdk = 27
}

rootProject.name = "NexFusion"

// The module: loads patch bundles into apps and manages patch sources.
include(":app")
// The API patch bundles are compiled against.
include(":patcher")
