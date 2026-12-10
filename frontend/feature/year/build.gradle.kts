plugins {
    id("iching.kmp.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.oracle)
            implementation(projects.core.session)
            implementation(projects.feature.campaign)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}
