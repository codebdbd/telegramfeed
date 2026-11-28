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
        // Local TDLib .aar
        flatDir {
            dirs("libs")
        }
    }
}

rootProject.name = "TelegramFeed"

// Application
include(":app")

// Core modules
include(":core:model")
include(":core:database")
include(":core:telegram")
include(":core:security")
include(":core:sync")
include(":core:media")
include(":core:translation")
include(":core:export")
include(":core:designsystem")

// Feature modules
include(":feature:auth")
include(":feature:feed")
include(":feature:sources")
include(":feature:groups")
include(":feature:comments")
include(":feature:search")
include(":feature:bookmarks")
include(":feature:statistics")
include(":feature:settings")
include(":feature:diagnostics")
