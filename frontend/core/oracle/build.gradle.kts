plugins {
    id("iching.kmp.feature")
}

// What the ways of asking share: the casting stage, the reading's parts, follow-up chat, the pre-cast sheet,
// the Siam Si slip and cylinder, the prayer and the share cards.
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.platform)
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
