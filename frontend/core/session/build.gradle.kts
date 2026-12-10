plugins {
    id("iching.kmp.android.library")
    alias(libs.plugins.kotlinxSerialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.domain)
            api(projects.core.platform)
            // FirebaseApiSession implements data's ApiSession, so whoever builds one sees that type.
            api(projects.core.data)
            implementation(projects.core.strings)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}
