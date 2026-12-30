# AGENTS.md — Global Rules for Nexus

You are working on **Nexus**, a private, single-user, local-first native Android application built with Kotlin, Jetpack Compose, and Material 3.

Read these rules before making any change.

## 1. Inspect docs first
Before starting any task or phase, inspect the relevant files in `/docs/`:
- `docs/PRODUCT_OVERVIEW.md` — confirmed product brief, scope, and non-goals
- `docs/ARCHITECTURE.md` — layers, packages, tech stack, and boundaries
- `docs/ROADMAP.md` — phased plan, dependencies, and current status
- `docs/DATA_AND_PRIVACY.md` — local-first rules, PKR/paisa integrity, AI privacy, and backup principles
- `docs/DESIGN_DIRECTION.md` — visual system, navigation, themes, and accessibility
- `docs/DECISIONS.md` — recorded ADRs, assumptions, and open choices

## 2. Phase scope control
- Work strictly within the current phase objective.
- Do not implement future-phase features "for convenience" or speculatively scaffold unused databases, network stacks, or screens.
- Do not add Firebase, Supabase, analytics SDKs, ad SDKs, multi-user auth, subscriptions, social features, or a cloud database.

## 3. No secrets in code or git
- Never hard-code API keys, tokens, passwords, keystores, or personal data in source files, resources, docs, or tests.
- Keep `local.properties`, `secrets.properties`, `*.keystore`, `*.jks`, and exported backups gitignored.
- Any user-supplied AI API key must be handled through explicit settings/keystore mechanisms and never logged or committed.

## 4. No fake test claims
- Only report builds, tests, lint checks, or device runs that you actually executed.
- Paste or accurately summarize the exact command and observed result.
- If a test cannot run (e.g., no emulator/device attached), state that clearly rather than implying it passed.

## 5. Preserve data & correctness invariants
- **Money**: Store currency strictly as integer paisa (`Long`, 1 PKR = 100 paisa). Never use `Float` or `Double` for financial storage or arithmetic.
- **Accounting**: Internal transfers between the user's own accounts are **not** income or expense. Debt principal movements (borrowed/repaid) are separate from normal income/expense.
- **AI safety**: AI proposes; the user previews and approves. AI must never silently mutate goals, approved tasks, or finance records. AI never performs financial arithmetic.
- **Migrations**: Once Room schemas exist, always preserve user data with explicit, tested migrations—never use silent destructive fallbacks in production builds.
- **Encryption honesty**: Never claim the local Room database file is encrypted unless an encrypted Room-compatible implementation (e.g., SQLCipher) is actually integrated and tested.

## 6. Document decisions
- Do not silently guess on ambiguous product or architecture choices.
- Record assumptions, trade-offs, and unresolved questions in `docs/DECISIONS.md` as `ADR-XXXX` entries or open items.
- Update `docs/ROADMAP.md` when completing or revising a phase.

## 7. Native UI quality
- Build idiomatic Jetpack Compose + Material 3 UI with edge-to-edge layout, adaptive light/dark themes, accessible contrast, and responsive spacing.
- Five top-level destinations when navigation is introduced: **Home**, **Goals**, **Today**, **Finance**, **Assistant**.
- Keep planning friction low: annual goals and monthly objectives are user-chosen; quarterly planning is optional.

## 8. Stop safely on blockers
- If blocked by missing SDK components, incompatible dependencies, failing tests, or unclear requirements, stop and report the exact blocker, evidence, and options.
- Do not bypass permissions, disable security checks, or fabricate workarounds to hide a failure.
