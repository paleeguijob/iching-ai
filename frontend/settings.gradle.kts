rootProject.name = "IChingAI"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":core:domain")
include(":core:data")
include(":core:resources")
include(":core:strings")
include(":core:designsystem")
include(":core:platform")
include(":core:session")
include(":core:navigation")
include(":core:oracle")
include(":core:testing")
include(":feature:campaign")
include(":feature:paywall")
include(":feature:settings")
include(":feature:onboarding")
include(":feature:library")
include(":feature:journal")
include(":feature:daily")
include(":feature:divination")
include(":feature:siamsi")
include(":feature:wish")
include(":feature:year")
include(":feature:home")
include(":composeApp")
include(":androidApp")
include(":baselineprofile")
