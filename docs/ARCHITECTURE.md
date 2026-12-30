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

## Toolchain & Versions (Phase 00)
| Component | Version | Notes |
| --- | --- | --- |
| Gradle | `8.12` | Cached locally; stable |
| AGP | `8.9.1` | Supports API 36; stable |
| Kotlin | `2.1.0` | Stable; ships matching Compose compiler plugin |
| Compose BOM | `2025.02.00` | Stable Compose 1.7.x + Material 3 1.3.x |
| `core-ktx` | `1.15.0` | Stable |
| `lifecycle-runtime-ktx` | `2.8.7` | Stable |
| `activity-compose` | `1.10.1` | Stable |
| `minSdk` | `26` | Android 8.0+ (`java.time` built-in, modern Keystore) |
| `compileSdk` / `targetSdk` | `36` | Matches installed local SDK (`android-36`) |
| JVM Target | `17` | Built using installed JDK 22 |

> Dependencies such as Room, KSP, Navigation Compose, DataStore, WorkManager, serialization, and HTTP client are intentionally deferred until the phases that require them.
