# Nexus

Private, single-user, local-first Android personal app built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

> **Current stage:** Phase 00 — Foundation & Documentation. No feature screens, database, networking, or AI integration are implemented yet.

See [`AGENTS.md`](AGENTS.md) and [`docs/`](docs/) for product scope, architecture, privacy rules, design direction, roadmap, and decisions.

## Prerequisites
- **JDK**: Java 17+ (this workspace was verified with JDK 22)
- **Android SDK**: Platform `android-36` and Build-Tools `36.0.0` (e.g., at `C:\Android\Sdk`)
- **Gradle**: Uses the project Gradle Wrapper (`gradlew` / `gradlew.bat`, configured for Gradle `8.12`)

## Local Setup
1. Ensure `local.properties` exists at the repository root (it is gitignored) and points to your Android SDK:
   ```properties
   sdk.dir=C:\\Android\\Sdk
   ```
   *(Adjust the path if your SDK is installed elsewhere, or set `ANDROID_HOME`.)*
2. Do **not** commit API keys, keystores, `local.properties`, `secrets.properties`, or exported backups.

## Build & Test Commands

### Windows (PowerShell)
```powershell
# Debug build
.\gradlew.bat assembleDebug

# Local JVM unit tests
.\gradlew.bat testDebugUnitTest
```

### macOS / Linux
```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

### Instrumented Tests (requires connected device or emulator)
```powershell
.\gradlew.bat connectedDebugAndroidTest
```

## Key Project Documents
- [`docs/PRODUCT_OVERVIEW.md`](docs/PRODUCT_OVERVIEW.md)
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md)
- [`docs/ROADMAP.md`](docs/ROADMAP.md)
- [`docs/DATA_AND_PRIVACY.md`](docs/DATA_AND_PRIVACY.md)
- [`docs/DESIGN_DIRECTION.md`](docs/DESIGN_DIRECTION.md)
- [`docs/DECISIONS.md`](docs/DECISIONS.md)
