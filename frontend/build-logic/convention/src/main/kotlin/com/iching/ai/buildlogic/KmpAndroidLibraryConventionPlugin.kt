package com.iching.ai.buildlogic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * [KmpLibraryConventionPlugin] plus an Android target with the app's SDK levels and host tests.
 * The namespace follows the project path (`:feature:home` → `com.iching.ai.feature.home`); a module can still set
 * its own inside `kotlin { android { } }`.
 */
class KmpAndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("iching.kmp.library")
        pluginManager.apply("com.android.kotlin.multiplatform.library")
        extensions.configure<KotlinMultiplatformExtension> {
            (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
                namespace = "com.iching.ai" + path.replace(':', '.').replace("-", "")
                compileSdk {
                    version = release(libs.version("android-compileSdk").toInt()) {
                        minorApiLevel = libs.version("android-compileSdkMinor").toInt()
                    }
                }
                minSdk = libs.version("android-minSdk").toInt()
                compilerOptions { jvmTarget.set(JVM_TARGET) }
                withHostTestBuilder {}
            }
        }
    }
}
