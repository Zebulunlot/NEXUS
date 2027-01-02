# Roadmap — Nexus

Phased incremental plan. Each phase must be buildable and verified before starting the next.

| Phase | Name | Status | Depends On | Summary |
| --- | --- | --- | --- | --- |
| 00 | Foundation & Docs | **Completed** | — | Kotlin/Compose/Material 3 scaffold, version catalog, `.gitignore`, `AGENTS.md`, `/docs/*`, `README.md`, debug build & unit test verified. |
| 01 | Design System & Navigable UI Shell | **Completed** | 00 | Dark/Light editorial design tokens, reusable Compose components, minimal custom vector icon set, 5-destination shell (`Home`, `Goals`, `Today`, `Finance`, `Assistant`) + `Settings`, illustrative & empty-state previews. No DB/AI/DataStore yet. |
| 02 | Core Domain & Local Persistence (Room) | **Completed** | 01 | Room `2.6.1` + KSP, schema v1 export, explicit converters, planning entities/DAOs/repositories, `RESTRICT`/`SET_NULL` FK rules, `UNIQUE(habit_id, log_date)`, JVM unit tests, compiled `androidTest` DAO tests. (DataStore prefs deferred to UI wiring / Phase 03; SQLCipher decision still open.) |
| 03 | Goals & Monthly Objectives | **Completed** | 02 | Full Room-backed annual goals & monthly objectives, optional milestones, manual progress logs (`MIGRATION_1_2`, schema v2), lifecycle (`ACTIVE`/`PAUSED`/`COMPLETED`/`ABANDONED`/`ARCHIVED`) with confirmation & undo, validators, and controller tests. |
| 04 | Personal Finance (PKR) | **Completed** | 02 | Integer paisa (`Long`) engine, Room v3 (`MIGRATION_2_3`), transactional repositories, accounts/transactions/transfers/refunds/budgets/savings/debts/net-worth reports, and comprehensive unit & migration tests. |
| 05 | Today: Tasks, Habits & Availability | **Completed** | 02, 03 | Room-backed Today execution, task filters/complete/skip/reschedule/undo, date-based habits with non-punitive 7-day consistency view, manual weekly availability with template/copy-previous and capacity warnings (reused Room v3, no migration needed). |
| 06 | Cloud AI Assistant | **Completed** | 03, 04, 05 | Provider abstraction + HTTPS adapter, Android Keystore API key encryption, minimal context builder (finance OFF by default + point-of-use confirm), schema v1 plan proposal validator & approval UI, 7 dedicated actions + chat, error/cancel/retry states, fake-provider tests. |
| 07 | Reviews (Weekly / Monthly / Annual) | Planned | 03, 04, 05 | Structured review templates grounded in deterministic local summaries. |
| 08 | Encrypted Backup & Restore | Planned | 02–06 | User-controlled SAF export/import with authenticated encryption, integrity validation, and safe restore/rollback tests. |
| 09 | Polish & Personal Release Hardening | Planned | 01–08 | Accessibility pass, dark/light polish, R8/ProGuard verification, signed personal APK workflow, full regression checklist. |

## Phase 00 Status Note
- **Status**: Completed (2026-12-30).
- **Verification**: `.\gradlew.bat assembleDebug testDebugUnitTest --no-daemon` passed (`BUILD SUCCESSFUL in 14m 21s`, 43 actionable tasks: 42 executed, 1 from cache). Instrumented tests were not run (no device/emulator run requested or attached in Phase 00).
- **Deliverables**:
  - Clean Gradle Kotlin DSL project with `gradle/libs.versions.toml` and Gradle `8.12` wrapper
  - `com.nexus.personal` namespace, `minSdk 26`, `compileSdk 36`, `targetSdk 36`, `buildToolsVersion "36.0.0"`
  - Material 3 adaptive light/dark theme (`NexusTheme`) + minimal `MainActivity` shell
  - `android:allowBackup="false"`
  - `AGENTS.md`, `README.md`, `.gitignore`, and all 6 `/docs/*.md` files
  - No features, no secrets, no analytics/ads/backend

## Phase 01 Status Note
- **Status**: Completed (2026-12-30).
- **Verification**: `.\gradlew.bat assembleDebug testDebugUnitTest --no-daemon` passed under Gradle `9.7.1` (`BUILD SUCCESSFUL in 4m 20s`, 43 actionable tasks: 22 executed, 1 from cache, 20 up-to-date). `FoundationSanityTest`: `tests="1" skipped="0" failures="0" errors="0"`. Compose `@Preview`s compiled as part of debug sources. Visual screenshot rendering / device run was not performed (no emulator/device attached).
- **Deliverables**:
  - Design tokens (`Color.kt`, `Tokens.kt`, `Type.kt`, `Theme.kt`) with dark editorial default and first-class light/system parity
  - Reusable Compose component library (`ui/components/`) and minimal custom vector icon set (`NexusIcons.kt`)
  - Five-destination navigation shell (`Home`, `Goals`, `Today`, `Finance`, `Assistant`) + `Settings` route with `BackHandler`
  - Empty and clearly labeled illustrative preview states (`IllustrativePreviewData.kt`) plus multi-size / large-text `@Preview`s (`NexusScreenPreviews.kt`)
  - No database, no fake repositories, no network calls, no AI logic, no DataStore yet

## Phase 02 Status Note
- **Status**: Completed (2026-12-30).
- **Schema**: `NexusDatabase` version `1`, exported to `app/schemas/com.nexus.personal.data.local.NexusDatabase/1.json`.
- **Verification**: `.\gradlew.bat assembleDebug assembleDebugAndroidTest testDebugUnitTest --no-daemon` passed (`BUILD SUCCESSFUL in 7m 18s`, 74 actionable tasks: 68 executed, 6 from cache). `connectedDebugAndroidTest` was **not** executed because no Android device or emulator is attached.
- **Scope kept clean**: No finance entities, no AI features, no review/plan draft tables yet (planned/deferred notes recorded in `ARCHITECTURE.md`). UI screens remain preserved on Phase 01 prototypes pending Phase 03/04 integration.

## Phase 03 Status Note
- **Status**: Completed (2026-12-30).
- **Schema**: `NexusDatabase` bumped to version **`2`** with explicit `MIGRATION_1_2` (`goal_progress_logs`), exported to `app/schemas/com.nexus.personal.data.local.NexusDatabase/2.json`.
- **Verification**: `.\gradlew.bat assembleDebug assembleDebugAndroidTest testDebugUnitTest --no-daemon` passed (`BUILD SUCCESSFUL in 3m 36s`, 74 actionable tasks: 20 executed, 54 up-to-date). JVM unit tests passed (including `GoalsControllerAndValidatorTest`). On-device interactive walkthrough and `connectedDebugAndroidTest` (including `migrate1To2`) were **not** executed because no Android device or emulator is attached.
- **Scope kept clean**: No AI-generated plans, no finance implementation.

## Phase 04 Status Note
- **Status**: Completed (2027-01-02).
- **Schema**: `NexusDatabase` bumped to version **`3`** with explicit `MIGRATION_2_3` adding all 6 finance tables, exported to `app/schemas/com.nexus.personal.data.local.NexusDatabase/3.json`.
- **Verification**: `.\gradlew.bat assembleDebug assembleDebugAndroidTest testDebugUnitTest --no-daemon` passed (`BUILD SUCCESSFUL in 6m 13s`, 74 actionable tasks: 20 executed, 54 up-to-date). JVM unit tests passed (`24/24`, including `PaisaTest` and `FinanceCalculatorTest`). `connectedDebugAndroidTest` (including `migrate2To3`) was compiled but **not** executed (no device/emulator attached).
- **Scope kept clean**: No AI integration, no bank APIs, no automatic imports.

## Phase 05 Status Note
- **Status**: Completed (2027-01-02).
- **Schema**: Reused `NexusDatabase` version **`3`** (no schema migration required; added one read-only range query on `habit_logs`).
- **Verification**: `.\gradlew.bat assembleDebug assembleDebugAndroidTest testDebugUnitTest --no-daemon` passed (`BUILD SUCCESSFUL in 5m 19s`, 74 actionable tasks: 17 executed, 57 up-to-date). JVM unit tests passed (`29/29`, including `ExecutionCalculatorTest`). `connectedDebugAndroidTest` compiled cleanly but was **not** executed (no device/emulator attached).
- **Scope kept clean**: No cloud AI calls, no Google Calendar integration.

## Phase 06 Status Note
- **Status**: Completed (2027-01-02).
- **Verification**: `.\gradlew.bat assembleDebug assembleDebugAndroidTest testDebugUnitTest --no-daemon` passed (`BUILD SUCCESSFUL in 4m 13s`, 74 actionable tasks: 19 executed, 55 up-to-date). JVM unit tests passed (`33/33`, including `AiLayerAndAssistantTest`). Live cloud AI calls were **not** executed (no API key supplied, tests use deterministic mocks).
- **Docs**: Created `docs/AI_ARCHITECTURE.md` and updated `docs/DATA_AND_PRIVACY.md` and `docs/ROADMAP.md`.
