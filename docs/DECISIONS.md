# Decisions & Assumptions — Nexus

This log tracks architectural decision records (ADRs), working assumptions, and unresolved questions.

## Recorded Decisions

### ADR-0001: Namespace and Application ID
- **Date**: 2026-12-30
- **Status**: Accepted (provisional before first device install)
- **Decision**: Use `com.nexus.personal` for both `namespace` and `applicationId`.
- **Rationale**: Clean, private, non-conflicting identifier appropriate for a single-user app. Should be finalized before accumulating long-lived personal data on a physical device.

### ADR-0002: `minSdk 26`, `compileSdk 36`, `targetSdk 36`, `buildToolsVersion 36.0.0`
- **Date**: 2026-12-30
- **Status**: Accepted
- **Decision**: Use `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, and `buildToolsVersion = "36.0.0"`.
- **Rationale**:
  - `minSdk 26` (Android 8.0) gives native `java.time` APIs without desugaring and modern Android Keystore support, matching the product brief assumption.
  - The local development machine currently has only `platforms/android-36` and `build-tools/36.0.0` (plus `36.1.0-rc1`) installed in `C:\Android\Sdk`. Setting `buildToolsVersion = "36.0.0"` prevents AGP 8.9.1 from downloading Build-Tools `35.0.0` and builds against the installed stable SDK.

### ADR-0003: Build Toolchain & Stable Dependency Set
- **Date**: 2026-12-30
- **Status**: Accepted
- **Decision**:
  - Gradle `8.12` (already cached locally)
  - Android Gradle Plugin `8.9.1` (cached locally; supports API 36)
  - Kotlin `2.1.0` with `org.jetbrains.kotlin.plugin.compose` `2.1.0`
  - Compose BOM `2025.02.00` (stable Compose 1.7.x / Material 3 1.3.x)
  - `core-ktx` `1.15.0`, `lifecycle-runtime-ktx` `2.8.7`, `activity-compose` `1.10.1`
  - JVM bytecode target `17`
- **Rationale**: All versions are stable (non-preview), mutually compatible, and align with the locally installed JDK 22 and cached Gradle/AGP/Kotlin artifacts.

### ADR-0004: Disable Android Auto Backup from Phase 00
- **Date**: 2026-12-30
- **Status**: Accepted
- **Decision**: Set `android:allowBackup="false"` in `AndroidManifest.xml`.
- **Rationale**: Nexus requires encrypted, user-controlled backups rather than silent OS cloud backups.

### ADR-0005: Defer Feature Dependencies Until Needed
- **Date**: 2026-12-30
- **Status**: Accepted
- **Decision**: Do not add Room, KSP, Navigation Compose, DataStore, WorkManager, serialization, HTTP, or crypto dependencies in Phase 00.
- **Rationale**: Keeps the Phase 00 foundation minimal, fast to build, and strictly scoped. Each dependency will be added in the phase that implements and tests it.

### ADR-0006: Default `dynamicColor = false` in `NexusTheme`
- **Date**: 2026-12-30
- **Status**: Provisional
- **Decision**: Support dynamic color on Android 12+ via `NexusTheme(dynamicColor = ...)`, defaulting to `false` so the custom light/dark palette renders consistently across devices.
- **Rationale**: Preserves a calm, consistent brand feel; exposed as a toggle in Phase 01 Settings UI.

### ADR-0007: Editorial Dark Default & Controlled Green Palette
- **Date**: 2026-12-30
- **Status**: Accepted
- **Decision**: Default `NexusTheme` to `ThemeMode.Dark` (deep neutral charcoal `#0E100F` / `#141715` with controlled botanical green `#58B982`), with `ThemeMode.Light` (warm paper `#F6F6F3` / `#FFFFFF` with forest green `#1F6F4A`) and `ThemeMode.System` as first-class options.
- **Rationale**: Matches the calm, editorial, non-generic design direction while keeping both themes crisp and high-contrast.

### ADR-0008: Minimal Custom Vector Icons & Lightweight Phase 01 Navigation
- **Date**: 2026-12-30
- **Status**: Accepted (revisit navigation library in Phase 02+)
- **Decision**:
  - Define the small set of 24dp outline UI icons in `NexusIcons.kt` instead of adding `material-icons-extended`.
  - Use a type-safe state-based tab + Settings navigation shell (`NexusApp.kt` with `Crossfade` and `BackHandler`) in Phase 01 rather than adding Navigation Compose before routes need arguments, deep links, or saved-state back stacks.
- **Rationale**: Avoids unnecessary large design dependencies and slow downloads while keeping the UI shell clean, native, and easy to swap later.

## Open Questions / Unresolved Choices (For Upcoming Phases)
1. **Room database encryption**: Decide whether to integrate SQLCipher (plus Android Keystore key wrapping) in the persistence phase or rely initially on Android's file-based encryption + encrypted backups. (Until SQLCipher is integrated and tested, docs/UI must NOT claim the DB file itself is encrypted.)
2. **DI approach**: Choose between lightweight manual constructor/AppContainer DI (often ideal for single-user small/medium apps) vs. Hilt/Koin.
3. **AI provider(s) & runtime key storage**: Choose initial cloud AI provider adapter (e.g., OpenAI-compatible HTTPS API, Gemini API, or Anthropic API) and confirm on-device key storage strategy (EncryptedSharedPreferences/Keystore wrapper vs. future private HTTPS proxy).
4. **Backup encryption parameters**: Finalize KDF (Argon2id vs. PBKDF2-HMAC-SHA256) and backup envelope versioning before implementing Phase Backup.
5. **Version control initialization**: Resolved — initialized on `main` and connected to `https://github.com/Zebulunlot/NEXUS.git`. Workflow: work on feature/task branches (or task commits) and push/merge to `main` after each completed task.
6. **Target physical device API level**: Confirm owner's Android phone API version to validate `minSdk 26` and `targetSdk 36` compatibility and UI insets.
7. **Quarterly planning UX**: Define how optional quarterly grouping is shown/hidden in the Goals screen without adding friction.
