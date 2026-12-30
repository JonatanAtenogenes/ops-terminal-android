# Ops Terminal Android

![CI](https://github.com/JonatanAtenogenes/ops-terminal-android/actions/workflows/ci.yml/badge.svg)

Android client for [Ops Terminal](https://github.com/JonatanAtenogenes/ops-terminal), a single-user project tracker. It answers two questions when it opens: which project has been left alone the longest, and where to pick it back up. Logging progress takes one tap.

The app reads and writes through the [Ops Terminal API](https://github.com/JonatanAtenogenes/ops-terminal-api), which owns the data and calculates progress, streaks and order.

| Clean, Mojave | Project detail | Terminal, Phosphor | Terminal, LCD |
| ------------- | -------------- | ------------------ | ------------- |
| ![Project list in Clean style](docs/screenshots/clean.png) | ![Project detail with tasks](docs/screenshots/detail.png) | ![Project list in Terminal style with the Phosphor theme](docs/screenshots/terminal.png) | ![Project list in Terminal style with the LCD theme](docs/screenshots/lcd.png) |

## Features

- **Active projects, most forgotten first**, with streaks, the last 7 days and progress.
- **One-tap check-in** from the list.
- **Check-in with a note**, and a "Left off at" line for each project. That line can be saved without logging a check-in.
- **Projects:** add, pause, archive, restore and delete.
- **Tasks:** add with priority and due date, complete and delete. Completing one also logs the check-in of the day.
- **Report** with overdue tasks and tasks due today across every active project.
- **On-time stats** for the finished tasks of each project.
- **Two styles, Clean and Terminal, and four themes:** Phosphor, Mojave, LCD and Bone. Tap the title to choose.
- **Pull to refresh** on every list.

## Stack

- Kotlin, Jetpack Compose, Material 3
- MVVM with ViewModel, StateFlow and Coroutines
- Hilt with KSP
- Retrofit, OkHttp, kotlinx.serialization
- JUnit, coroutines-test, MockWebServer
- GitHub Actions
- Android 8.0 or later (`minSdk 26`)

## Design decisions

- **The logic lives in the API.** The app does not calculate streaks, progress or the order of projects and tasks. After a change it asks for the data again.
- **One ViewModel, two styles.** Clean and Terminal receive the same state and the same actions; only the drawing changes.
- **Screens ask the theme for every color, font and shape.** Colors are named by purpose (`accent`, `onAccent`, `alert`), so adding a theme does not touch the screens. A test checks the text contrast of every theme.
- **Days follow the phone's time zone.** Every request sends it in `X-Timezone`, so a check-in at night belongs to the right day.
- **Failures keep what is on screen.** A failed refresh says so and leaves the last data, and a failed save leaves the form open with its text.
- **What cannot be undone asks first.** Completing and deleting need a confirmation; pausing and archiving do not, because they can be reverted.
- **No offline mode.** The app needs a connection to load and save.

## Project structure

```text
app/src/main/java/com/opsterminal/app/
├── data/            Repository backed by the API, and the saved appearance
│   └── remote/      Retrofit client, DTOs, headers and errors
├── di/              Hilt modules
├── domain/          Models and the repository interface
└── ui/
    ├── appearance/  Style and theme picker
    ├── projects/    List, detail, report, inactive projects and forms
    └── theme/       Colors, typography and shapes
```

## Getting started

The app needs a running [Ops Terminal API](https://github.com/JonatanAtenogenes/ops-terminal-api), `v1.1.0` or later, and its key.

1. Clone the repository and open it in Android Studio.
2. Add the key to `local.properties`, which is not committed:

   ```properties
   OPS_API_KEY=your-api-key
   ```

3. To use your own server, change `OPS_API_URL` in `app/build.gradle.kts`. It must use HTTPS and end with `/`.
4. Run the `app` configuration.

Debug builds install as **Ops Terminal Dev**, next to the release version. Both use the same API, so changes made in either one are real.

To run the same checks as CI:

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
```

The tests use a fake repository and a local mock server. They never call the real API.

## Release build

Release builds are signed with a keystore kept outside the repository. Add its values to `local.properties`:

```properties
OPS_KEYSTORE_FILE=/absolute/path/to/ops-terminal.jks
OPS_KEYSTORE_PASSWORD=your-password
OPS_KEY_ALIAS=ops-terminal
```

Increase `versionCode` in `app/build.gradle.kts`, then build and install:

```bash
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

> The API key is stored inside the APK and can be extracted from it. The app is meant for personal use: do not publish or share the APK.

## Workflow

- `feature/*`, `fix/*`, `chore/*` and `docs/*` branches merge into `develop` through pull requests.
- `develop` merges into `main` for releases, each with a version tag.
- CI builds the app and runs the tests and lint on every push and pull request to `develop` and `main`.
- Commits follow [Conventional Commits](https://www.conventionalcommits.org/).

## Fonts

[Figtree](https://github.com/erikdkennedy/figtree) and [JetBrains Mono](https://github.com/JetBrains/JetBrainsMono) are bundled under the SIL Open Font License. The license texts are in [`licenses/`](licenses).