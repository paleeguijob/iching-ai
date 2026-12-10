plugins {
    id("iching.kmp.android.library")
}

// Fakes of the native bridges, the API and the repositories, shared by every module's tests.
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.domain)
            api(projects.core.platform)
            api(projects.core.strings)
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
