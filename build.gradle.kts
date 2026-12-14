// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room3) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.aboutlibraries) apply false
    alias(libs.plugins.spotless)
}

spotless {
    kotlin {
        target("app/src/**/*.kt")
        ktlint(libs.versions.ktlint.get())
        licenseHeader(
            "// SPDX-FileCopyrightText: 2026 Romit Raj Sahu\n// SPDX-License-Identifier: GPL-3.0-or-later\n\n"
        )
    }
    kotlinGradle {
        target("*.gradle.kts", "app/*.gradle.kts")
        ktlint(libs.versions.ktlint.get())
        // The header goes above the first line that is neither the header nor blank.
        licenseHeader(
            "// SPDX-FileCopyrightText: 2026 Romit Raj Sahu\n// SPDX-License-Identifier: GPL-3.0-or-later\n\n",
            "^(?!// SPDX-|$)"
        )
    }
}
