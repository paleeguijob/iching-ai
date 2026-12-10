plugins {
    id("iching.kmp.android.library")
    id("iching.kmp.compose")
}

// Fonts, illustrations and sounds every module reads through one public `Res`.
kotlin {
    android {
        androidResources {
            enable = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.compose.components.resources)
            implementation(libs.compose.runtime)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.iching.ai.resources"
}
