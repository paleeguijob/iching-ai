plugins {
    id("iching.kmp.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.oracle)
            implementation(projects.core.navigation)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}
