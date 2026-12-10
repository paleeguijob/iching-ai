plugins {
    id("iching.kmp.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.data)
            implementation(projects.core.session)
            implementation(projects.feature.paywall)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}
