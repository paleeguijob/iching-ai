plugins {
    id("iching.kmp.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.data)
            implementation(projects.core.session)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}
