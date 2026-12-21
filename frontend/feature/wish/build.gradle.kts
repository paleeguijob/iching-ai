plugins {
    id("iching.kmp.feature")
}

// The wish rite: offerings, incense, the wish and its vow, the moon blocks, a free cast and the sage's reading.
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.data)
            implementation(projects.core.oracle)
            implementation(projects.core.navigation)
            implementation(projects.core.session)
            implementation(projects.core.resources)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
        // Compose UI tests run on the iOS simulator; Android host tests have no window to draw in.
        iosTest.dependencies {
            implementation(libs.compose.uiTest)
        }
    }
}
