package com.iching.ai.buildlogic

import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

/** One JVM level for every Android and JVM compilation in the build. */
internal val JAVA_VERSION = JavaVersion.VERSION_17
internal val JVM_TARGET = JvmTarget.JVM_17

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.version(alias: String): String = findVersion(alias).get().requiredVersion

internal fun VersionCatalog.library(alias: String) = findLibrary(alias).get()

/**
 * A build setting from `-Pname=...` or, failing that, the root `local.properties` (kept out of git).
 * Read through providers so the configuration cache notices when the file changes.
 */
fun Project.localProperty(name: String): String? {
    (findProperty(name) as String?)?.let { return it }
    val text = providers.fileContents(rootProject.layout.projectDirectory.file("local.properties")).asText.orNull
        ?: return null
    return Properties().apply { load(text.reader()) }.getProperty(name)
}
