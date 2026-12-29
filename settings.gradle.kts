pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Yavka"

include(":app")
include(":shared")
include(":widget")
include(":core:engine")
include(":core:data")
include(":core:audio")
include(":core:design")
include(":feature:home")
include(":feature:session")
include(":feature:games")
include(":feature:field")
