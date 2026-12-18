pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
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

rootProject.name = "kit-apagon"

include(":app")
include(":core:ui")
include(":core:language")
include(":core:package-format")
include(":core:package-download")
include(":core:documents")
include(":core:mesh")
include(":core:zim")
include(":feature:map")
include(":feature:packages")
include(":feature:guide")
include(":feature:mesh")
include(":feature:wikipedia")
include(":tools:package-generator")
