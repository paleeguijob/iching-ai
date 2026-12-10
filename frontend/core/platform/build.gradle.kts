plugins {
    id("iching.kmp.android.library")
    id("iching.kmp.compose")
}

// The bridges to the native apps (ads, sign-in, purchases, push, review), sharing, sound and speech.
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.domain)
            implementation(projects.core.resources)
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
            implementation(libs.koin.core)
            implementation(libs.kotlinx.datetime)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.koin.android)
        }
    }
}
