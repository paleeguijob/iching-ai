package com.iching.ai.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * A screen module: Android and iOS, Compose, and what every screen uses — the domain, the design system and its
 * strings, view models and Koin. A module adds only the other projects and libraries it needs.
 */
class KmpFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("iching.kmp.android.library")
        pluginManager.apply("iching.kmp.compose")
        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.getByName("commonMain").dependencies {
                implementation(project(":core:domain"))
                implementation(project(":core:strings"))
                implementation(project(":core:designsystem"))
                listOf(
                    "compose-runtime", "compose-foundation", "compose-material3", "compose-ui", "compose-uiToolingPreview",
                    "androidx-lifecycle-runtimeCompose", "androidx-lifecycle-viewmodelCompose",
                    "koin-core", "koin-compose-viewmodel", "kotlinx-datetime",
                ).forEach { implementation(libs.library(it)) }
            }
        }
    }
}
