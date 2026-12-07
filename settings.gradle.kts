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

rootProject.name = "Dronegcs"
include(":app")
include(":domain:model")
include(":domain:port")
include(":core:video")
include(":data:video")
include(":core:ai")
include(":data:detection")
include(":domain:port-ui")
include(":core:testing")
include(":core:ui")
include(":feature:flight")
include(":feature:diagnostics")
include(":core:mavlink")
include(":data:vehicle")
