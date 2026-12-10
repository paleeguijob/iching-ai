plugins {
    id("iching.kmp.android.library")
    id("iching.kmp.compose")
    alias(libs.plugins.kotlinxSerialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.designsystem)
            api(libs.navigation.compose)
            implementation(libs.compose.runtime)
            implementation(libs.kotlinx.serialization.json)
        }
    }
}
