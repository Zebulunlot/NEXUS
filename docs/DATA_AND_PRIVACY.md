# Data and Privacy — Nexus

## Local-First Principle
All user records—annual goals, monthly objectives, optional quarterly plans, tasks, habits, PKR finance accounts/transactions/debts, and reviews—live **on the device** in Room/SQLite. There is no cloud database in v1.

## Database Encryption Status (Honesty Rule)
- **Current status (Phase 02)**: `NexusDatabase` (`nexus.db`, Room `2.6.1`, schema v1) is implemented for planning & execution data only. **The SQLite database file is NOT currently encrypted at the application layer (SQLCipher is not integrated yet).** Data relies on Android OS file-based encryption at rest and `android:allowBackup="false"` to prevent unencrypted OS cloud backup.
- **Do not claim the database file is encrypted** unless an encrypted Room-compatible engine (e.g., SQLCipher via `SupportFactory`) has been integrated, key-wrapped via Android Keystore, and verified by tests.
- **No destructive migrations**: `fallbackToDestructiveMigration()` is intentionally omitted; all schema changes require explicit versioned migrations.
- **History protection**: Parent entities (`goals`, `monthly_objectives`, `habits`) use archive timestamps rather than destructive deletes, and foreign keys use `RESTRICT` or `SET_NULL` to prevent accidental cascade deletion of history.

## Finance Correctness Rules
- **Currency**: Pakistani Rupee (PKR).
- **Storage unit**: Integer **paisa** (`Long`), where `100L` paisa = `1` PKR. `Float` and `Double` are prohibited for monetary storage or calculations.
- **Formatting**: Formatting to `PKR` strings happens strictly at the UI presentation layer.
- **Transfers**: Moving funds between the user's own accounts creates paired transfer records (or a linked transfer entity) and **must not** be counted as income or expense in cash-flow totals.
- **Debt principal**: Borrowing money, lending money, and repaying principal are tracked separately from normal income and expense. (Interest/fees, if ever tracked, must be modeled explicitly as expense/income rather than mixed into principal.)
- **Deterministic math**: All balances, budgets, savings totals, and net worth summaries are computed strictly in deterministic Kotlin code and covered by unit tests. LLMs never calculate money.

## AI Privacy Rules (Phase 06 — Implemented)
- **User-initiated only**: No background or automatic calls to cloud AI services.
- **Minimal request-specific context**: Send only the data strictly needed for the current action (`AiContextBuilder`), wrapped inside `<data_context>` delimiters so notes cannot override system instructions.
- **Finance sharing OFF by default**: Planning calls **never** include finance data. `REVIEW_SPENDING` requires **both** the Settings opt-in toggle (`allowFinanceContext`) **and** point-of-use confirmation, and sends read-only PKR aggregates only.
- **Approval gate**: AI plan proposals are staged separately and never saved to Room `tasks` until the user explicitly accepts them.
- **Secrets**: User-supplied API keys are encrypted with an Android Keystore AES-256-GCM key (`AndroidKeystoreSecretStore`), never committed, logged, or placed in `BuildConfig`. Direct mobile API calls do not offer backend-proxy secret isolation.
- **Conversation clearing**: Users can clear local conversation history and pending drafts at any time from Assistant or Settings.

## Backup & Restore Principles
- `android:allowBackup="false"` is configured in `AndroidManifest.xml` to disable unencrypted Android Auto Backup / device-to-device cleartext copy.
- Backups will be **user-initiated, encrypted, and portable** (exported via Storage Access Framework to a location the user chooses).
- Format goals: authenticated encryption (e.g., AES-GCM with passphrase-derived key via a strong KDF such as Argon2id or PBKDF2-HMAC-SHA256 with high iteration count), schema version header, integrity check before restore, and atomic restore with rollback on failure.
- Exported backup files (`*.nexusbackup`, `*.db`, `backups/`, `exports/`) are gitignored.

## Telemetry & Third-Party SDKs
- Zero analytics SDKs.
- Zero advertising SDKs.
- Zero third-party auth/cloud-database SDKs.
