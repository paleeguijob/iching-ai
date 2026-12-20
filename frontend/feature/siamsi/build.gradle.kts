plugins {
    id("iching.kmp.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.data)
            implementation(projects.core.oracle)
            implementation(projects.core.navigation)
            implementation(projects.core.session)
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
