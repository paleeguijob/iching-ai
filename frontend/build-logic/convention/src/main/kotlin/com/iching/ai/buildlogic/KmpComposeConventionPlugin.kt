package com.iching.ai.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project

/** Compose Multiplatform and its compiler plugin, for modules with UI or Compose resources. */
class KmpComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.compose")
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
    }
}
