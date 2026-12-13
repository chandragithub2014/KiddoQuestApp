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

rootProject.name = "KiddoQuest"

include(":app")
include(":core:common")
include(":core:ui")
include(":core:database")
include(":core:datastore")
include(":core:audio")
include(":core:game")
include(":domain")
include(":data")
include(":feature:home")
include(":feature:adventure")
include(":feature:education")
include(":feature:arcade")
include(":feature:puzzle")
include(":feature:racing")
include(":feature:coloring")
include(":feature:rewards")
include(":feature:parental")
