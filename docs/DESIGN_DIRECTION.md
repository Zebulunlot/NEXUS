# Design Direction — Nexus

## Personality & Tone
Nexus is a calm, editorial, single-user native Android workspace—quiet, structured, and trustworthy rather than loud, gamified, or card-cluttered. "Nexus" remains a provisional codename.

## Core Navigation (5 Destinations + Settings)
Bottom navigation exposes exactly five destinations:
1. **Home** — Calm editorial overview, highlighted next action, compact monthly snapshot (labeled illustrative in Phase 01), and monthly objective progress.
2. **Goals** — Annual goals and monthly objectives directly, with an **optional** quarter-tag toggle (quarterly planning is never forced).
3. **Today** — Prominent **Next action** hero with one-hand reachable completion button, remaining tasks, and habit check-ins.
4. **Finance** — PKR ledger prioritizing exact tabular numerals and clear visual separation between **Income**, **Expenses**, **Internal transfers** (not income/expense), and **Debt principal** (separate from cash flow).
5. **Assistant** — Dedicated **Quick actions** entry points alongside a conversation area and one-hand reachable composer dock, plus a visible privacy strip ("finance sharing off by default").

**Settings** is accessed from the top-right settings button on every top-level screen (no sixth bottom tab) and supports back navigation via both the top-bar back button and system `BackHandler`.

## Theme & Design Tokens (`ui/theme/`)
- **Starting default**: Dark editorial (`ThemeMode.Dark`).
- **First-class counterparts**: `Light` and `System` are selectable in Settings and validated via Compose previews.
- **Controlled green accent on neutral surfaces**:
  - **Dark (`NexusDarkSemanticColors`)**: Background `#0E100F`, Surface `#141715`, Subtle `#1A1E1C`, Elevated `#202522`, Hairline `#262C29`, Accent `#58B982` (subtle `#14271D`, border `#254B36`), Text `#ECEFED` / `#A7B1AC` / `#7B8680`.
  - **Light (`NexusLightSemanticColors`)**: Background `#F6F6F3`, Surface `#FFFFFF`, Subtle `#EFEEE9`, Hairline `#E2E1DA`, Accent `#1F6F4A` (subtle `#E6F2EC`, border `#B7DAC8`), Text `#171A18` / `#525A55` / `#6B746E`.
  - **Semantic accounting/status colors**: `positive`, `warning`, `destructive`, `transfer`, `debt`.
- **Dynamic color**: Optional toggle in Settings, defaults to `false`.
- **Typography (`Type.kt`)**: Material 3 sans-serif hierarchy plus `NexusTextStyles` (`sectionLabel`, `metricLarge`, `metricMedium`, `amount`, `amountSmall`) with tabular numerals (`fontFeatureSettings = "tnum"`) for exact PKR alignment.
- **Geometry & tokens (`Tokens.kt`)**:
  - Spacing: `4 / 8 / 12 / 16 / 20 (screen horizontal) / 24 / 32 / 48 dp`, `minTouchTarget = 48.dp`.
  - Radius: `6 / 10 / 14 / 20 / 999 (pill) dp`.
  - Borders: `1.dp` hairline separators preferred over repeated card shadows (`flat = 0.dp`).
  - Icon sizes: `14 / 16 / 20 / 24 / 32 dp`.

## Reusable Components (`ui/components/`)
- `NexusButtons.kt` — `NexusPrimaryButton`, `NexusSecondaryButton`, `NexusTextActionButton`
- `NexusSurfaces.kt` — `NexusSectionHeader`, `NexusHairlineDivider`, `NexusCategoryMarker`, `NexusIllustrativeBadge`, `NexusListRow`, `NexusEmptyState`
- `NexusDataDisplay.kt` — `NexusMetricDisplay`, `NexusLinearProgress`, `NexusChartContainer` (labeled deterministic breakdown bars)
- `NexusChrome.kt` — `NexusTopBar`, `NexusBottomBar`, `NexusConfirmationDialog`
- `NexusIcons.kt` — Minimal custom 24dp outline `ImageVector` set (avoids `material-icons-extended` bloat)

## Accessibility & Responsiveness
- Minimum `48 dp` interactive touch targets on buttons, tabs, switches, and icon actions.
- TalkBack semantics: merged row/metric descendants, `heading()` on section headers, `stateDescription` on checkable tasks/habits, `selected` on tabs and theme options, and `ProgressBarRangeInfo` on progress bars.
- Edge-to-edge layout with `statusBarsPadding()` and `navigationBarsPadding()`.
- Compose `@Preview`s cover Dark/Light, Populated/Empty, Small phone (`360×640`), Large phone (`412×915`), and Large text scaling (`fontScale = 1.4f`).

## Phase 01 Visual Prototype Honesty
All populated examples live in `ui/preview/IllustrativePreviewData.kt`, are labeled as illustrative preview data in the UI, and are never persisted or presented as real personal/financial records. Settings includes a toggle to inspect every destination's empty state live.
