# Scientific Calculator

An offline scientific calculator for Android 8.0 and later. This Phase 1 checkpoint contains a launchable Material 3 activity, a standalone Kotlin/JVM math module, test infrastructure and a signed APK release workflow. The launcher currently displays the application name.

## Architecture

The build has one production dependency between modules: `:app` depends on `:math-engine`. The diagram shows the planned runtime flow for Phases 2–4.

```mermaid
flowchart TD
    UI["Compose screens"] -->|User actions| VM["ViewModel"]
    VM -->|StateFlow| UI
    VM -->|Evaluate expression| Parser["Lexer and recursive descent parser"]
    Parser -->|AST| Eval["Evaluator and math domains"]
    Eval -->|MathResult| VM
    VM -->|Save and load calculations| History["History repository"]
    subgraph Android[":app"]
        UI
        VM
        History
    end
    subgraph JVM[":math-engine"]
        Parser
        Eval
    end
```

| Phase | Scope |
| --- | --- |
| 1 • Scaffold | Version catalog, Android launcher, JVM boundary test, Compose launch test, CI and release signing |
| 2 • Core engine | Lexer, AST, parser, DECIMAL128 arithmetic, exact fractions, logs, trig and typed errors |
| 3 • Advanced domains | Complex numbers, vectors, matrices, statistics, regression, distributions, base conversion, bitwise logic, calculus, equations, constants and units |
| 4 • App | Scientific keypad, expression editing, mode navigation, theme support and persisted history |
| 5 • Verification | Full test run, debug APK, final build and usage documentation |

## Build locally

Install JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. Set `JAVA_HOME` to the JDK. Set `ANDROID_HOME` to the SDK or let Android Studio write the SDK path in `local.properties`. Open the folder containing `settings.gradle.kts` as the project root.

```sh
./gradlew test
./gradlew assembleDebug
```

On Windows use `.\gradlew.bat test` and `.\gradlew.bat assembleDebug`. The launchers use curl to retrieve the official Gradle 8.11.1 wrapper JAR on the first build and check its SHA-256 before running it. Gradle verifies the distribution checksum separately. The first build needs network access for the toolchain dependencies. The app requests no network permission.

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. With an authorized device or emulator attached, run `./gradlew :app:installDebug`.

## Tests

| Command | Coverage |
| --- | --- |
| `./gradlew :math-engine:test` | Runs the JUnit 5 / Truth JVM test for the Android-free runtime classpath |
| `./gradlew test` | Runs all local unit tests across the build |
| `./gradlew :app:connectedDebugAndroidTest` | Launches the activity and checks the title with Compose UI Test on a connected API 26+ device |

## GitHub Actions and releases

Pushes and pull requests targeting `main` build the debug APK, run unit tests and compile the instrumented test APK. Download the debug build from the workflow's **Artifacts** section. Run the instrumented test locally with an emulator or device.

For releases, retain one Android signing key across versions and configure these GitHub Actions repository secrets:

| Secret | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64 encoding of the release keystore file |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | Signing key alias |
| `ANDROID_KEY_PASSWORD` | Signing key password |

Push a version tag such as `v0.1.0` to run verification, assemble the release APK, sign it and verify its signature before attaching `scientific-calculator.apk` to the GitHub Release. The tag without its leading `v` supplies the Android version name. The workflow run number supplies an increasing version code for new release runs.

## License

[MIT](LICENSE)
