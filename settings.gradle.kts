rootProject.name = "half-half-hour-tracker"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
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

include(":core:model")
include(":core:calc")
include(":core:data")
include(":core:testing")
include(":core:db")
include(":composeApp")
include(":androidApp")
