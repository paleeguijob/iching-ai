import com.iching.ai.buildlogic.localProperty
import java.util.Properties

plugins {
    id("iching.android.application")
    alias(libs.plugins.androidxBaselineprofile)
    alias(libs.plugins.googleServices)
    alias(libs.plugins.firebaseCrashlytics)
}

// Keys live in local.properties (not committed). Release falls back to Google's public AdMob *test* ids.
fun prop(name: String, default: String) = localProperty(name) ?: default

val admobTestAppId = "ca-app-pub-3940256099942544~3347511713"
val admobTestRewarded = "ca-app-pub-3940256099942544/5224354917"

// RevenueCat crashes a release build on purpose if it finds a Test Store key, so that key is debug-only.
val revenueCatKey = prop("REVENUECAT_ANDROID_KEY", "")
val revenueCatTestKey = prop("REVENUECAT_ANDROID_TEST_KEY", "")
require(!revenueCatKey.startsWith("test_")) {
    "REVENUECAT_ANDROID_KEY must be the goog_ key; put the test_ key in REVENUECAT_ANDROID_TEST_KEY"
}

// App Check debug token shared by every debug install (emulators and phones), so a fresh install needs no new
// registration. Register it once in Firebase console → App Check → Apps → Android → Manage debug tokens.
// Empty = the debug provider makes a random token per install, as before. The SDK ignores it in a non-debuggable build.
val appCheckDebugToken = prop("APPCHECK_DEBUG_TOKEN", "")
require(appCheckDebugToken.isBlank() || appCheckDebugToken.matches(Regex("[0-9A-Fa-f-]{36}"))) {
    "APPCHECK_DEBUG_TOKEN must be a UUID like the ones Firebase prints"
}

// Release signing: create keystore.properties at the root (storeFile, storePassword, keyAlias, keyPassword).
val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use(::load)
}

dependencies {
    implementation(projects.composeApp)
    implementation(projects.core.domain)
    implementation(projects.core.session)
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.foundation)
    implementation(libs.koin.android)

    implementation(project.dependencies.platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.appcheck.playintegrity)
    debugImplementation(libs.firebase.appcheck.debug)
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.messaging)
    implementation(libs.revenuecat.purchases)
    implementation(libs.play.services.ads)
    implementation(libs.ump)
    implementation(libs.play.review)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.playServices)
    implementation(libs.googleid)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)
    implementation(libs.work.runtime.ktx)
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":baselineprofile"))

    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

android {
    namespace = "com.iching.ai"

    defaultConfig {
        applicationId = "com.iching.ai"
        versionCode = 211
        versionName = "2.1.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures {
        buildConfig = true
        resValues = true
    }
    signingConfigs {
        if (keystoreProps.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("debug") {
            buildConfigField("String", "REVENUECAT_ANDROID_KEY", "\"${revenueCatTestKey.ifBlank { revenueCatKey }}\"")
            // Debug always serves Google's test ads, so clicking our own ads can't get the AdMob account flagged.
            buildConfigField("String", "ADMOB_REWARDED_ANDROID", "\"$admobTestRewarded\"")
            manifestPlaceholders["admobAppId"] = admobTestAppId
            // Debug only: release and benchmark keep the library's empty default, so the token never ships.
            if (appCheckDebugToken.isNotBlank()) resValue("string", "firebase_app_check_debug_token", appCheckDebugToken)
        }
        getByName("release") {
            buildConfigField("String", "REVENUECAT_ANDROID_KEY", "\"$revenueCatKey\"")
            buildConfigField("String", "ADMOB_REWARDED_ANDROID", "\"${prop("ADMOB_REWARDED_ANDROID", admobTestRewarded)}\"")
            manifestPlaceholders["admobAppId"] = prop("ADMOB_APP_ID_ANDROID", admobTestAppId)
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keystoreProps.isNotEmpty()) signingConfig = signingConfigs.getByName("release")
        }
        // Release code (minified, no debug checks) signed with the debug key and serving test ads, so it installs
        // over a debug build without losing its data: for judging how smooth the app really is. RevenueCat's test
        // key refuses to run outside a debug build, so this one has the public key; purchases will not go through.
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            buildConfigField("String", "ADMOB_REWARDED_ANDROID", "\"$admobTestRewarded\"")
            manifestPlaceholders["admobAppId"] = admobTestAppId
        }
    }
}

// Release ships the key inside the app, so it must be RevenueCat's public goog_ key, never a secret sk_ key.
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    // Locals only: the configuration cache can't serialize references to the build script.
    val isPublicKey = revenueCatKey.startsWith("goog_")
    val keyPrefix = revenueCatKey.take(3).ifBlank { "nothing" }
    doFirst {
        require(isPublicKey) { "REVENUECAT_ANDROID_KEY must be the public goog_ key for release builds (found $keyPrefix...)" }
    }
}
