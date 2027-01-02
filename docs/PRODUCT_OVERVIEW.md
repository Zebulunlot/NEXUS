# Product Overview — Nexus

> Working codename: **Nexus** (private, single-user Android personal app)

## Product Brief
Nexus is a polished native Android personal app designed for **one user**. It brings together:
1. **Annual goals and monthly objectives** — user-chosen direction without forced bureaucracy.
2. **AI-generated weekly/daily actions** — generated from monthly objectives via user-initiated cloud AI, with mandatory preview and approval.
3. **Daily task and habit tracking** — focused daily execution and consistency tracking.
4. **Personal finance in PKR** — deterministic local accounting with integer paisa precision.
5. **Weekly / monthly / annual reviews** — structured reflection loops grounded in local data.

Availability is entered manually (no calendar sync requirement in v1).

## Core Navigation (v1)
Five primary destinations:
1. **Home** — Calm overview of current priorities, habits, and selected snapshot metrics.
2. **Goals** — Annual goals, monthly objectives, optional quarterly milestones, manual progress logs, and lifecycle states (`ACTIVE`, `PAUSED`, `COMPLETED`, `ABANDONED`, `ARCHIVED`). **Implemented in Phase 03** backed by local Room persistence.
3. **Today** — Approved daily tasks (Today/Upcoming/Overdue/Completed/Unscheduled), skip/reschedule/undo, date-based habits with gentle 7-day consistency tracking, and manual weekly availability with capacity warnings. **Implemented in Phase 05** backed by Room.
4. **Finance** — PKR accounts, income/expense ledger, transfers, debt principal tracking, and deterministic summaries.
5. **Assistant** — User-initiated AI planning/review assistant with explicit context preview and proposal approval.

## Important Product Rules
- **No forced rigid hierarchy**: The user chooses annual goals and monthly objectives. Quarterly planning is **optional**. Do not force `annual → quarterly → monthly → daily` manual planning.
- **Human-in-the-loop AI**: AI proposes weekly and daily tasks; the user previews and approves them before they become active records. AI must never silently alter goals, approved tasks, or finance records.
- **Deterministic finance**: Financial arithmetic is executed exclusively in deterministic Kotlin app code, never by an LLM.
  - Money is stored as integer **paisa** (`Long`, where `100L` paisa = `1` PKR). Never `Float` or `Double`.
  - Transfers between the user's own accounts are **not** income or expense.
  - Debt principal movements (lending, borrowing, repayment of principal) are tracked separately from normal income and expense.
- **Local-first privacy**: Goals, tasks, habits, finance records, and reviews stay on the device. AI receives only request-specific context. **Finance data sharing with AI is OFF by default.**
- **Zero telemetry**: No analytics SDKs, no ad SDKs, no hard-coded API keys or secrets.

## Explicit Non-Goals (v1)
- Public launch or app-store distribution
- Multi-user accounts, authentication, or cloud sync database
- Subscriptions, billing, or monetization
- Social or sharing features
- Automated bank scraping or SMS ingestion (unless separately approved in a future version)
- Background autonomous AI actions
- Analytics, crash-reporting SaaS, or advertising SDKs
