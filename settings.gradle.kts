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

rootProject.name = "Tawakkul"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(":app")
include(":benchmarks")
include(":widgets")

include(":core:alarms")
include(":core:audio")
include(":core:data")
include(":core:database")
include(":core:datastore")
include(":core:designsystem")
include(":core:model")
include(":core:navigation")
include(":core:prayertimes")
include(":core:quran")
include(":core:testing")

include(":feature:adhkar")
include(":feature:calendar")
include(":feature:contents-search")
include(":feature:hub")
include(":feature:names")
include(":feature:onboarding")
include(":feature:player")
include(":feature:prayer")
include(":feature:reader")
include(":feature:reciters")
include(":feature:settings")
