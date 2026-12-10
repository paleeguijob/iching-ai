plugins {
    `kotlin-dsl`
}

group = "com.iching.ai.buildlogic"

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "iching.kmp.library"
            implementationClass = "com.iching.ai.buildlogic.KmpLibraryConventionPlugin"
        }
        register("kmpAndroidLibrary") {
            id = "iching.kmp.android.library"
            implementationClass = "com.iching.ai.buildlogic.KmpAndroidLibraryConventionPlugin"
        }
        register("kmpCompose") {
            id = "iching.kmp.compose"
            implementationClass = "com.iching.ai.buildlogic.KmpComposeConventionPlugin"
        }
        register("kmpFeature") {
            id = "iching.kmp.feature"
            implementationClass = "com.iching.ai.buildlogic.KmpFeatureConventionPlugin"
        }
        register("androidApplication") {
            id = "iching.android.application"
            implementationClass = "com.iching.ai.buildlogic.AndroidApplicationConventionPlugin"
        }
    }
}
