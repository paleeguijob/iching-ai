plugins {
    id("iching.kmp.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.data)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}
