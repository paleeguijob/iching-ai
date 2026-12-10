import com.iching.ai.buildlogic.localProperty

plugins {
    id("iching.kmp.android.library")
    id("iching.kmp.compose")
    alias(libs.plugins.kotlinxSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

// Base URL of the `api` Cloud Function, from local.properties or -PICHING_API_BASE_URL=...
// e.g. https://asia-southeast1-<project-id>.cloudfunctions.net/api
val apiBaseUrl: String = localProperty("ICHING_API_BASE_URL")
    ?: "https://asia-southeast1-YOUR_FIREBASE_PROJECT_ID.cloudfunctions.net/api"
// Firebase Hosting site with the privacy policy / terms / delete-account pages.
val webBaseUrl: String = localProperty("ICHING_WEB_BASE_URL")
    ?: "https://YOUR_FIREBASE_PROJECT_ID.web.app"
val generatedConfigDir = layout.buildDirectory.dir("generated/buildconfig/commonMain/kotlin")
val generateBuildConfig = tasks.register("generateBuildConfig") {
    val url = apiBaseUrl.trimEnd('/')
    val web = webBaseUrl.trimEnd('/')
    val outDir = generatedConfigDir
    inputs.property("url", url)
    inputs.property("web", web)
    outputs.dir(outDir)
    doLast {
        val file = outDir.get().file("com/iching/ai/data/BuildConfig.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            |package com.iching.ai.data
            |
            |object BuildConfig {
            |    const val API_BASE_URL: String = "${url.replace("\"", "")}"
            |    const val WEB_BASE_URL: String = "${web.replace("\"", "")}"
            |}
            |""".trimMargin()
        )
    }
}

kotlin {
    // Room's generated database constructor is an expect/actual object.
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    android {
        namespace = "com.iching.ai.data"
        androidResources {
            enable = true
        }
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(generateBuildConfig)
            dependencies {
                api(projects.core.domain)
                implementation(libs.compose.runtime)
                implementation(libs.compose.components.resources)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.ktor.client.core)
                implementation(libs.room.runtime)
                implementation(libs.sqlite.bundled)
                implementation(libs.datastore.preferences)
                implementation(libs.koin.core)
            }
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            implementation(libs.koin.android)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        commonTest.dependencies {
            implementation(libs.ktor.client.mock)
        }
    }
}

compose.resources {
    packageOfResClass = "com.iching.ai.data.resources"
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    add("kspAndroid", libs.room.compiler)
    add("kspIosArm64", libs.room.compiler)
    add("kspIosSimulatorArm64", libs.room.compiler)
}
