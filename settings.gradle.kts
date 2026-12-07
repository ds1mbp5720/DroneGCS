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
include(":feature:flight", ":feature:connection", ":feature:diagnostics")
include(":domain:model", ":domain:port", ":domain:port-ui")
include(":data:vehicle", ":data:video", ":data:detection")
include(":core:mavlink", ":core:video", ":core:ai", ":core:ui", ":core:testing")
