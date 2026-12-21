rootProject.name = "MyAISkills"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

include(":app")
include(":core:catalogue")
include(":core:common")
include(":core:data")
include(":core:database")
include(":core:designsystem")
include(":core:handover")
include(":core:model")
include(":core:scan")
include(":core:sync")
include(":core:ui")
include(":feature:itemdetail")
include(":feature:library")
include(":feature:sources")
