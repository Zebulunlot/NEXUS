# Architecture — Nexus

## High-Level Direction
Nexus is a native, single-module (initially) Android application structured for clean separation of concerns:

- **Language & Build**: Kotlin with Gradle Kotlin DSL (`*.gradle.kts`) and a centralized version catalog (`gradle/libs.versions.toml`).
- **UI**: Jetpack Compose with Material 3, edge-to-edge display, and adaptive light/dark themes (`NexusTheme`).
- **Presentation**: MVVM (`ViewModel` + immutable UI state via `StateFlow`) consuming repositories.
- **Domain / Core Rules**: Pure Kotlin business logic (especially PKR/paisa arithmetic, transfer/debt accounting, and proposal validation) that is fast and easy to unit test on the JVM without Android dependencies.
- **Data**: Local-first persistence with Room/SQLite (planned for Phase 01+). Non-secret preferences in DataStore (Preferences).
- **Background Work**: WorkManager **only** where strictly appropriate (e.g., local reminder scheduling or user-requested backup tasks), never for silent cloud sync.
- **AI Integration**: Provider-agnostic HTTPS adapter interface (planned for later phase). Only user-initiated requests leave the device.
- **Backups**: Encrypted, user-controlled export/import (e.g., Android Storage Access Framework + authenticated encryption). `android:allowBackup="false"` is set from Phase 00 so unencrypted OS cloud backup is disabled.

## Current Phase 00 Structure
```text
Nexus/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/nexus/personal/
│       │   │   ├── MainActivity.kt
│       │   │   └── ui/theme/
│       │   │       ├── Color.kt
│       │   │       ├── Theme.kt
│       │   │       └── Type.kt
│       │   └── res/
│       ├── test/java/com/nexus/personal/
│       │   └── FoundationSanityTest.kt
│       └── androidTest/java/com/nexus/personal/
│           └── ExampleInstrumentedTest.kt
├── docs/
│   ├── ARCHITECTURE.md
│   ├── DATA_AND_PRIVACY.md
│   ├── DECISIONS.md
│   ├── DESIGN_DIRECTION.md
│   ├── PRODUCT_OVERVIEW.md
│   └── ROADMAP.md
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── AGENTS.md
├── build.gradle.kts
├── gradle.properties
├── gradlew / gradlew.bat
├── README.md
└── settings.gradle.kts
```

## Planned Package Layout (Future Phases)
Packages will be added incrementally as each phase begins:
- `com.nexus.personal.core.money` — `Paisa` value type / arithmetic helpers, PKR formatting
- `com.nexus.personal.data.local` — Room database, DAOs, entities, migrations
- `com.nexus.personal.data.preferences` — DataStore non-secret preferences
- `com.nexus.personal.data.repository` — Repository implementations
- `com.nexus.personal.ai` — Provider abstraction, request/context builder, HTTPS adapter, proposal parser
- `com.nexus.personal.backup` — Encrypted export/import format and verification
- `com.nexus.personal.feature.{home,goals,today,finance,assistant,reviews,settings}` — Feature screens and ViewModels

## AI Provider Abstraction & API Key Trade-off
- Nexus will define a small `AiProvider` interface so providers/models can be swapped without touching feature code.
- For the single-user personal MVP, a **user-supplied API key** entered at runtime (stored securely on-device, never committed or baked into `BuildConfig`) is acceptable.
- **Trade-off**: Any key stored and used directly on a client device can potentially be extracted at runtime on a rooted/compromised device or via memory inspection/proxying. Because Nexus is a private, single-user app on the owner's device, this is a pragmatic v1 trade-off.
- **Future option**: Route requests through a private user-owned HTTPS proxy so no long-lived provider key resides on the phone.

## Local Persistence Foundation (Phase 02 — Implemented)
- **Database**: `NexusDatabase` (`nexus.db`, Room `2.6.1`, KSP `2.1.0-1.0.29`, schema version **`3`**, `exportSchema = true`).
- **Exported Schemas**: `app/schemas/com.nexus.personal.data.local.NexusDatabase/{1,2,3}.json` (tracked in git; exposed to `androidTest` assets for `MigrationTestHelper` tests).
- **Migrations**: `NexusMigrations.ALL` includes explicit `MIGRATION_1_2` (`goal_progress_logs`) and `MIGRATION_2_3` (personal finance tables). **No** `fallbackToDestructiveMigration()` is used.
- **Type Converters (`NexusConverters`)**:
  - `LocalDate` ↔ ISO-8601 `String` (`yyyy-MM-dd`) — timezone-independent calendar dates.
  - `Instant` ↔ UTC epoch millis `Long`.
  - All planning enums ↔ explicit `.name` `String` (strict `valueOf` on read).
- **Tables & Foreign Key Rules**:
  - `goals` — annual/long-term goals, explicit measurement type/baseline/target/current value, progress method, archive timestamp.
  - `goal_milestones` — optional milestones linked to `goals(id)` with `ON DELETE RESTRICT` (quarterly labels are optional).
  - `goal_progress_logs` *(added in v2)* — manual progress history entries linked to `goals(id)` with `ON DELETE RESTRICT`.
  - `monthly_objectives` — linked to `goals(id)` with `ON DELETE RESTRICT`, indexed on `(year, month)`.
  - `tasks` — optional links to `monthly_objectives(id)` and `goals(id)` with `ON DELETE SET NULL` so task history survives.
  - `habits` — optional link to `goals(id)` with `ON DELETE SET NULL`.
  - `habit_logs` — linked to `habits(id)` with `ON DELETE RESTRICT` and **`UNIQUE(habit_id, log_date)`** to prevent duplicate daily logs.
  - `weekly_availability` — **`UNIQUE(week_start_date)`** (validated as Monday), per-day available minutes, optional preferred time window, and template flag for "copy previous week / template" without calendar sync.
- **Repositories & DI**: Pure Kotlin interfaces in `data/repository/PlanningRepositories.kt`, Room implementations in `RoomPlanningRepositories.kt` (all suspend writes off main thread on `Dispatchers.IO`, reactive `Flow` reads), manual container in `data/di/PlanningContainer.kt`.
- **Deferred**: Review/plan draft persistence is deferred until Phase 06/07. `Goals`, `Today`, and `Finance` tabs are all wired to real Room repositories (`GoalsFeatureScreen`, `TodayFeatureScreen`, `FinanceFeatureScreen`). `Home` and `Assistant` remain on Phase 01 prototypes pending their phases.

## Personal Finance Module (Phase 04 — Implemented, Room v3)
- **Money type (`core/money/Paisa.kt`)**: All amounts stored strictly as integer paisa (`Long`, `100L` paisa = `1` PKR). Overflow-safe arithmetic (`Math.addExact`/`subtractExact`), exact string parsing (max 2 decimals, no `Float`/`Double`), UI-boundary-only PKR formatting.
- **Tables (`data/local/entity/FinanceEntities.kt`)**:
  - `finance_accounts` — cash/bank/wallet/savings/other, opening balance in `Long` paisa, archive flag.
  - `finance_categories` — income/expense categories, archive flag.
  - `debts` — `I_OWE` liabilities and `OWED_TO_ME` receivables, principal in `Long` paisa, status lifecycle.
  - `finance_transactions` — `INCOME`, `EXPENSE`, `TRANSFER` (canonical row with `destination_account_id` + `transfer_group_id`), `REFUND` (linked to `refund_of_transaction_id`), and `DEBT_BORROW`/`DEBT_LEND`/`DEBT_REPAY_OUT`/`DEBT_REPAY_IN`. All FKs use `ON DELETE RESTRICT`.
  - `category_budgets` — `UNIQUE(category_id, year, month)`, limit in `Long` paisa.
  - `savings_goals` — optional `linked_account_id` (`ON DELETE SET NULL`) so progress derives from actual account balance; manual tracking explicitly labeled as non-cash goal tracking.
- **Transactional Integrity**: `RoomFinanceRepository` executes transfers, refunds (with over-refund guard), budget upserts, and debt movements (with principal/status updates) inside Room `database.withTransaction { ... }`.
- **Deterministic Engine (`domain/finance/FinanceCalculator.kt`)**: Account balance reconciliation, transfer-neutral cash flow, category spend & budgets net of refunds, debt positions, linked/manual savings progress, and labeled estimated net worth (`accounts + receivables - liabilities`).
- **Privacy**: Finance data is completely local and never sent to AI. Zero bank APIs or auto-imports.

## Toolchain & Versions (Phase 02)
| Component | Version | Notes |
| --- | --- | --- |
| Gradle | `9.7.1` | Current `gradle-wrapper.properties` |
| AGP | `8.9.1` | Supports API 36 |
| Kotlin | `2.1.0` | Stable; matching Compose compiler plugin |
| KSP | `2.1.0-1.0.29` | Matches Kotlin `2.1.0` |
| Room | `2.6.1` | Runtime, KTX, KSP compiler, testing; `exportSchema = true` |
| Coroutines Test | `1.9.0` | JVM & instrumentation Flow/suspend testing |
| Compose BOM | `2025.02.00` | Stable Compose 1.7.x + Material 3 1.3.x |
| `core-ktx` | `1.15.0` | Stable |
| `lifecycle-runtime-ktx` | `2.8.7` | Stable |
| `activity-compose` | `1.10.1` | Stable |
| `minSdk` | `26` | Android 8.0+ (`java.time` built-in, modern Keystore) |
| `compileSdk` / `targetSdk` | `36` | Matches installed local SDK (`android-36`, Build-Tools `36.0.0`) |
| JVM Target | `17` | Built using installed JDK 22 |
