# Third-party software

Been a While is licensed under GPL-3.0-or-later (see `LICENSE`).
It uses the following software by others. The app's "About and licences" screen
lists every library inside the app, including the ones these pull in. The `licences/`
folder holds the full licence texts and goes into the app as it is.

## Inside the app

| Name | Version | Licence | Link |
|---|---|---|---|
| Kotlin standard library | 2.5.0 | Apache 2.0 | https://github.com/JetBrains/kotlin |
| AndroidX Core KTX | 1.20.0 | Apache 2.0 | https://developer.android.com/jetpack/androidx/releases/core |
| AndroidX Lifecycle Runtime KTX | 2.11.1 | Apache 2.0 | https://developer.android.com/jetpack/androidx/releases/lifecycle |
| AndroidX Activity Compose | 1.13.1 | Apache 2.0 | https://developer.android.com/jetpack/androidx/releases/activity |
| Jetpack Compose UI (ui, ui-graphics, ui-tooling-preview) | 1.13.1 (BOM 2026.12.00) | Apache 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-ui |
| Compose Material 3 | 1.5.0 (BOM 2026.12.00) | Apache 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-material3 |
| AndroidX Lifecycle (runtime-compose, viewmodel-compose, viewmodel-navigation3) | 2.11.1 | Apache 2.0 | https://developer.android.com/jetpack/androidx/releases/lifecycle |
| Navigation 3 (navigation3-runtime, navigation3-ui) | 1.2.2 | Apache 2.0 | https://developer.android.com/jetpack/androidx/releases/navigation3 |
| Room 3 (room3-runtime) | 3.0.3 | Apache 2.0 | https://developer.android.com/jetpack/androidx/releases/room3 |
| AndroidX SQLite (sqlite-framework) | 2.7.1 | Apache 2.0 | https://developer.android.com/jetpack/androidx/releases/sqlite |
| kotlinx.serialization (core, json) | 1.13.0 | Apache 2.0 | https://github.com/Kotlin/kotlinx.serialization |
| DataStore Preferences (datastore-preferences) | 1.3.0 | Apache 2.0 | https://developer.android.com/jetpack/androidx/releases/datastore |
| Protocol Buffers, a copy bundled by DataStore (datastore-preferences-external-protobuf) | 1.3.0 | BSD 3-Clause (`licences/Protobuf-BSD-3-Clause.txt`, the text shipped inside the library; it asks for this notice in binary copies) | https://github.com/protocolbuffers/protobuf |
| Aptabase Kotlin SDK (aptabase-kotlin), Copyright (c) 2023 Sumbit Labs Ltd. | 0.1.0 | MIT (`licences/Aptabase-MIT.txt`; it asks for this notice in copies) | https://github.com/aptabase/aptabase-kotlin |

## Fonts inside the app

Unchanged variable fonts from https://github.com/google/fonts, downloaded 3 Dec 2026 (Figtree 14 Dec 2026).
The fonts stay under their own licence, not the app's. Full texts are in `licences/`.

| Name | Version | Licence | Link |
|---|---|---|---|
| Quicksand (`app/src/main/res/font/quicksand.ttf`), by Andrew Paglinawan | 3.006 | SIL Open Font License 1.1, Reserved Font Name "Quicksand" (`licences/Quicksand-OFL.txt`) | https://fonts.google.com/specimen/Quicksand |
| Figtree (`app/src/main/res/font/figtree.ttf`), by Erik Kennedy | 2.002 | SIL Open Font License 1.1 (`licences/Figtree-OFL.txt`) | https://fonts.google.com/specimen/Figtree |
| Caveat (`app/src/main/res/font/caveat.ttf`), by Impallari Type | 2.000 | SIL Open Font License 1.1 (`licences/Caveat-OFL.txt`) | https://fonts.google.com/specimen/Caveat |

## Icons inside the app

| Name | Version | Licence | Link |
|---|---|---|---|
| Tabler Icons, by Paweł Kuna (sun, heart, chart-pie, each also filled; circle-minus, trash, user, address-book, arrow-left, check, plus, search, sparkles, user-plus, users, x, phone, brand-whatsapp, arrow-back-up, heart-handshake, seedling, heart-plus, star, calendar-heart, confetti, phone-outgoing, building-bridge, settings, calendar-repeat, battery-2, sun-moon, chevron-right, alarm, arrows-shuffle, bell-off, bell-ringing, calendar-event, clock, coffee, minus, moon-stars, pencil, share, sunset-2, trending-up, alert-circle, cloud-upload, file-export, file-import, brand-github, chart-line, eye-off, license, lock, message, shield-lock, link), turned into Android vector drawables in `app/src/main/res/drawable/ic_*.xml`, outline stroke width changed from 2 to 1.9 as in the design spec | 3.55.0 | MIT (`licences/Tabler-Icons-MIT.txt`) | https://github.com/tabler/tabler-icons |

## Pictures inside the app

| Name | By | Licence | Link |
|---|---|---|---|
| Welcome picture (`app/src/main/res/drawable/illustration_welcome.xml`, with a dark mode copy in `drawable-night/` where the pale ground is a soft shadow, the pale leaves are green and hair is dark brown), from Humaaans, turned into an Android vector drawable | Pablo Stanley | CC0 (no credit needed) | https://www.humaaans.com |
| Empty circle picture (`app/src/main/res/drawable/illustration_empty_circle.xml`, with a dark mode copy in `drawable-night/` where the pale ground is a soft shadow and the pale leaves are green), from Humaaans, turned into an Android vector drawable | Pablo Stanley | CC0 (no credit needed) | https://www.humaaans.com |
| Empty stats picture (`app/src/main/res/drawable/illustration_empty_stats.xml`, with a dark mode copy in `drawable-night/` where the pale ground is a soft shadow and hair is dark brown), from Humaaans, turned into an Android vector drawable | Pablo Stanley | CC0 (no credit needed) | https://www.humaaans.com |
| Share picture (`app/src/main/res/drawable/illustration_share.xml`, with a dark mode copy in `drawable-night/` where the pale ground is a soft shadow, the pale leaves are green, hair and shoes are dark brown and the pen blue marks are lighter), from Humaaans, turned into an Android vector drawable | Pablo Stanley | CC0 (no credit needed) | https://www.humaaans.com |
| Welcome back picture (`app/src/main/res/drawable/illustration_welcome_back.xml`, with a dark mode copy in `drawable-night/` where the pen blue marks are lighter), from Humaaans, turned into an Android vector drawable | Pablo Stanley | CC0 (no credit needed) | https://www.humaaans.com |
| Milestone picture (`app/src/main/res/drawable/illustration_milestone.xml`, with a dark mode copy in `drawable-night/` where the pen blue marks are lighter), from Humaaans, turned into an Android vector drawable | Pablo Stanley | CC0 (no credit needed) | https://www.humaaans.com |

## Build and test tools only (not inside the app)

| Name | Version | Licence | Link |
|---|---|---|---|
| Gradle (and the wrapper in `gradle/wrapper`) | 9.9.4 | Apache 2.0 | https://github.com/gradle/gradle |
| Android Gradle Plugin | 9.5.3 | Apache 2.0 | https://developer.android.com/build/releases/gradle-plugin |
| Foojay Toolchains Plugin | 1.0.0 | Apache 2.0 | https://github.com/gradle/foojay-toolchains |
| KSP (Kotlin Symbol Processing) | 2.3.15 | Apache 2.0 | https://github.com/google/ksp |
| Room 3 compiler and Gradle plugin | 3.0.3 | Apache 2.0 | https://developer.android.com/jetpack/androidx/releases/room3 |
| Kotlin serialization compiler plugin | 2.5.0 | Apache 2.0 | https://github.com/JetBrains/kotlin |
| Spotless | 8.12.0 | Apache 2.0 | https://github.com/diffplug/spotless |
| ktlint | 1.8.0 | MIT | https://github.com/pinterest/ktlint |
| JUnit 4 | 4.13.2 | Eclipse Public License 1.0 | https://github.com/junit-team/junit4 |
| AndroidX Test (ext-junit, Espresso) | 1.3.0, 3.7.0 | Apache 2.0 | https://github.com/android/android-test |
| Compose UI Test (ui-test-junit4, ui-test-manifest, ui-tooling) | 1.13.1 (BOM 2026.12.00) | Apache 2.0 | https://developer.android.com/jetpack/androidx/releases/compose-ui |
| Robolectric | 4.18.1 | MIT | https://github.com/robolectric/robolectric |
| kotlinx.coroutines test | 1.11.0 | Apache 2.0 | https://github.com/Kotlin/kotlinx.coroutines |
| AboutLibraries (Gradle plugin, which lists the libraries inside the app for its "About and licences" screen) | 15.3.0 | Apache 2.0 | https://github.com/mikepenz/AboutLibraries |
| Roborazzi (Gradle plugin and library) | 1.82.0 | Apache 2.0 | https://github.com/takahirom/roborazzi |

## Pictures in this repository only (not inside the app)

| Name | By | Licence | Link |
|---|---|---|---|
| GPLv3 logo with "Free as in Freedom" (`docs/gplv3-logo.svg`, red version only, trimmed to fit) | Free Software Foundation (drawn by José Obed) | Public domain | https://www.gnu.org/graphics/license-logos.html |
| Tabler Icons, by Paweł Kuna (users, bell-ringing, phone, heart-handshake), on coloured circles in `docs/icon-*.svg` | Paweł Kuna | MIT (`licences/Tabler-Icons-MIT.txt`) | https://github.com/tabler/tabler-icons |
