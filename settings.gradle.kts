pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "TVORA"

include(":app")
include(":tvlauncher")
include(":core:model")
include(":core:adb")
include(":core:discovery")
include(":core:security")
include(":core:compatibility")
include(":core:analyzer")
include(":core:database")
