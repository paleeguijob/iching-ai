plugins {
    id("iching.kmp.library")
}

kotlin {
    // JVM target so the pure rules can be unit-tested on the JVM without a simulator.
    jvm()

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
        }
    }
}
