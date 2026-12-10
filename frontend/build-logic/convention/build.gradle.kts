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
        register("androidApplication") {
            id = "iching.android.application"
            implementationClass = "com.iching.ai.buildlogic.AndroidApplicationConventionPlugin"
        }
    }
}
