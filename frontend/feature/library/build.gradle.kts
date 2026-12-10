plugins {
    id("iching.kmp.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.oracle)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}
