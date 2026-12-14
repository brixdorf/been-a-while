# Been a While

<a href="https://www.gnu.org/licenses/gpl-3.0.html"><img src="docs/gplv3-logo.svg" alt="GNU GPLv3 logo" width="136"></a>

A free Android app, with no ads, that reminds you to call the people you love.
You pick the people. When it is time, it reveals one of them at random and
shows warm stats about how often you reached out.

Status: early development, not on Google Play yet.

## Build and run

You need Android Studio (it brings Java and the Android SDK) and a phone or
emulator with Android 13 or newer.

```sh
git clone https://github.com/brixdorf/been-a-while.git
cd been-a-while
```

Then open the folder in Android Studio and press Run.

To build from a terminal instead, Gradle needs to know where Java and the
Android SDK are. Set `JAVA_HOME` to a JDK 17 or newer (Android Studio's own is
its `jbr` folder) and `ANDROID_HOME` to the SDK folder (shown in Android Studio
under Settings > Languages & Frameworks > Android SDK). Then:

```sh
./gradlew installDebug
```

`installDebug` builds the app and installs it on the connected phone.

## Check

| Command | What it does |
|---|---|
| `./gradlew spotlessCheck check` | Formatting, Android Lint, unit tests and UI tests (on the computer, no phone needed) |
| `./gradlew spotlessApply` | Fixes formatting and adds missing licence lines |
| `./gradlew recordRoborazziDebug` | Saves new screenshots after a change to how a screen looks |
| `./gradlew connectedDebugAndroidTest` | Tests on a connected phone |

UI tests run on the computer with Robolectric and live in `app/src/test`.
Screenshot tests (Roborazzi) compare each screen with the approved images in
`app/src/test/screenshots`, and the check fails if any pixel changes. After a change
to how a screen looks, record new images, look at them, and commit them with the change.
Tests that need a real phone live in `app/src/androidTest`.

## Maintenance

### Update

1. Work on a branch: `git switch -c update-YYYY-MM`.
2. Find the newest stable versions with `android studio version-lookup agp gradle kotlin compose`
   (add any `group:artifact` from `gradle/libs.versions.toml`), or each library's release page.
3. Change versions in `gradle/libs.versions.toml`, one library or small group at a time, and
   run `./gradlew spotlessCheck check` after each. Read the release notes before any major
   version jump. For the Android Gradle Plugin, use Android Studio's AGP Upgrade Assistant.
4. Gradle itself: run this twice, with the checksum from https://gradle.org/release-checksums/

   ```sh
   ./gradlew wrapper --gradle-version <version> --distribution-type bin --gradle-distribution-sha256-sum <checksum>
   ```

5. After any tool that rewrites files, read `git diff` and undo anything unexpected.
6. Update the versions in `THIRD-PARTY.md`. The app's own list of libraries is made by the build;
   a library with a new licence needs its text in `licences/` (a test fails until it is there).
7. Install on a phone and go through the main screens, then merge into `main`.

`targetSdk` stays at 36 on purpose (see the comment in `app/build.gradle.kts`).

### Release

Not set up yet; this section will describe it before the first release.

### What to check after any change

- `./gradlew spotlessCheck check` passes.
- `./gradlew connectedDebugAndroidTest` passes on a phone.
- The app opens on a phone.
- `git status` shows only the files you meant to change.

## Licence

GNU General Public License v3 or later, see `LICENSE`.
Software by others is listed in `THIRD-PARTY.md`.

```text
Been a While
Copyright 2026 Romit Raj Sahu

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with this program.  If not, see <https://www.gnu.org/licenses/>.
```
