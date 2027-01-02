# AI Architecture — Nexus (Phase 06)

## Design Principles
- **User-initiated only**: Zero background AI calls, zero autonomous agent loops.
- **Provider abstraction**: `AiProvider` interface decouples `AssistantController` and UI from any specific vendor SDK.
- **Zero bloated SDKs**: Concrete adapter `HttpsOpenAiCompatibleProvider` uses standard `HttpsURLConnection` + pure-Kotlin `SimpleJson`.
- **AI proposes; user approves**: Structured plan proposals are staged separately from Room `tasks` until the user explicitly chooses **Accept all** or **Accept selected**. Rejecting a draft saves **zero** tasks.
- **No LLM arithmetic**: Financial totals are always computed deterministically in Kotlin (`FinanceCalculator` / `Paisa`). AI receives read-only aggregates only when opted in and confirmed.

## Components (`com.nexus.personal.ai/`)
- `AiModels.kt` — `AiAction` (Chat + 7 dedicated actions), `AiConfig`, `AiRequest`, typed `AiResult` error states (`MissingApiKey`, `Offline`, `Timeout`, `QuotaExceeded`, `Unauthorized`, `InvalidResponse`, `HttpError`, `Cancelled`), and versioned `PlanProposalDto` (`schemaVersion = 1`).
- `AiSecretStore.kt` — `AndroidKeystoreSecretStore` encrypts the user-supplied API key using an `AndroidKeyStore` AES-256-GCM key before persisting IV + ciphertext in private preferences. Never logged, committed, or placed in `BuildConfig`.
- `SharedPrefsAiSettingsStore` — Configurable HTTPS endpoint URL, model name, and `allowFinanceContext` (strictly **`false`** by default).
- `AiProvider.kt` — `HttpsOpenAiCompatibleProvider` enforces HTTPS-only, connect/read timeouts, cooperative coroutine cancellation, bounded retries on transient errors (`Timeout` / HTTP `5xx`), max request character cap (`24,000`), and zero logging of prompts/keys/responses.
- `AiContextBuilder.kt` — Builds minimal, request-specific payloads wrapped in `<data_context>` delimiters (user notes treated as data, never instructions). **Planning actions NEVER include finance data.** `REVIEW_SPENDING` requires BOTH `allowFinanceContext == true` AND point-of-use confirmation.
- `PlanProposalValidator.kt` — Parses schema v1 JSON, filters unknown `goalId`/`objectiveId`, invalid dates, duplicates, invalid durations (`1..480` min), and excessive counts (`> 40` tasks). Compares proposed + existing minutes against manually entered `WeeklyAvailability` and flags over-capacity warnings.
- `SimpleJson.kt` — Minimal pure-Kotlin JSON parser/escaper shared identically across Android runtime and JVM unit tests.

## Security Trade-Off (Honesty Rule)
Direct mobile-to-provider HTTPS calls with a user-supplied API key do **not** offer the same secret isolation as a private backend proxy. A rooted or compromised device can still inspect runtime memory. This is an explicit, documented personal-use MVP trade-off; migrating to a private HTTPS proxy remains a future option.

## Dedicated Actions
1. Generate monthly plan *(proposal gate)*
2. Generate this week's plan *(proposal gate)*
3. Build today's task list *(proposal gate)*
4. Adjust this week *(proposal gate; preserves completed tasks)*
5. Review my week *(read-only summary)*
6. Explain goal progress *(read-only summary)*
7. Review spending *(read-only PKR aggregates; separate opt-in + confirmation required)*
