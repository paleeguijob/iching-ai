plugins {
    id("iching.kmp.android.library")
    id("iching.kmp.compose")
    alias(libs.plugins.kotlinxSerialization)
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
            // Swift calls the native bridges (platform) and hands push taps to PendingNavigation (navigation).
            export(projects.core.platform)
            export(projects.core.navigation)
        }
    }

    android {
        namespace = "com.iching.ai.app"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.domain)
            implementation(projects.core.data)
            api(projects.core.platform)
            api(projects.core.navigation)
            api(projects.core.strings)
            api(projects.core.designsystem)
            implementation(projects.core.session)
            implementation(projects.core.oracle)
            implementation(projects.feature.campaign)
            implementation(projects.feature.daily)
            implementation(projects.feature.divination)
            implementation(projects.feature.home)
            implementation(projects.feature.journal)
            implementation(projects.feature.library)
            implementation(projects.feature.onboarding)
            implementation(projects.feature.paywall)
            implementation(projects.feature.settings)
            implementation(projects.feature.siamsi)
            implementation(projects.feature.wish)
            implementation(projects.feature.year)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.navigation3.runtime)
            implementation(libs.navigation3.ui)
            implementation(libs.androidx.lifecycle.viewmodel.navigation3)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.koin.core)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.window)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}
