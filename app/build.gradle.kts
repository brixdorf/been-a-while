// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room3)
    alias(libs.plugins.roborazzi)
    alias(libs.plugins.aboutlibraries)
}

android {
    namespace = "app.brixdorf.beenawhile"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "app.brixdorf.beenawhile"
        minSdk = 33
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
        }
        // Release settings, signed with the debug key and installed beside the debug app, for
        // measuring speed on the phone (and for Macrobenchmark later). Uses the debug sample data.
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".benchmark"
            matchingFallbacks += "release"
        }
    }
    // The licences of what the app contains, for its About screen.
    sourceSets.getByName("main").assets.directories += "$rootDir/licences"
    sourceSets.getByName("benchmark").kotlin.directories += "src/debug/java"
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        // The About screen already shows these licences, and nothing in the app reads Kotlin's
        // reflection data or the coroutine debugger's file.
        resources.excludes += listOf(
            "META-INF/androidx/**/LICENSE.txt",
            "kotlin/**",
            "DebugProbesKt.bin"
        )
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    lint {
        warningsAsErrors = true
        // targetSdk stays at 36 on purpose: Google Play restricts READ_CONTACTS for apps targeting 37.
        disable += "OldTargetApi"
    }
}

aboutLibraries {
    // Everything needed is on this computer, so builds never ask GitHub.
    offlineMode = true
}

room3 {
    // Each database version's schema is saved here, to check future migrations against.
    schemaDirectory("$projectDir/schemas")
}

roborazzi {
    // The approved screenshots, kept in git so every check compares against them.
    outputDir.set(file("src/test/screenshots"))
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.room3.runtime)
    implementation(libs.androidx.sqlite.framework)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.aptabase) {
        // A test library it lists by mistake and never uses.
        exclude(group = "androidx.test")
    }
    ksp(libs.androidx.room3.compiler)
    testImplementation(libs.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.roborazzi)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
