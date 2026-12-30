package com.nexus.personal.ui.preview

/**
 * STRICTLY ILLUSTRATIVE UI PREVIEW DATA for Phase 01 visual prototypes.
 *
 * Not persisted, not backed by a database or repository, and must NOT be
 * treated as real financial or personal records.
 */
object IllustrativePreviewData {

    data class PreviewGoal(
        val id: String,
        val title: String,
        val horizon: String,
        val quarterOptional: String?,
        val progress: Float,
        val statusNote: String
    )

    data class PreviewTask(
        val id: String,
        val title: String,
        val objective: String,
        val durationLabel: String,
        val completed: Boolean
    )

    data class PreviewHabit(
        val id: String,
        val title: String,
        val cadence: String,
        val doneToday: Boolean
    )

    enum class LedgerKind {
        Income,
        Expense,
        Transfer,
        DebtPrincipal
    }

    data class PreviewLedgerEntry(
        val id: String,
        val title: String,
        val detail: String,
        val amountDisplay: String,
        val kind: LedgerKind
    )

    data class PreviewAssistantMessage(
        val id: String,
        val fromUser: Boolean,
        val text: String
    )

    val annualGoals = listOf(
        PreviewGoal(
            id = "g1",
            title = "Build a calm, reliable savings buffer",
            horizon = "Annual · Finance",
            quarterOptional = "Q1 focus",
            progress = 0.42f,
            statusNote = "Example progress · 42%"
        ),
        PreviewGoal(
            id = "g2",
            title = "Ship a personal Android toolkit",
            horizon = "Annual · Craft",
            quarterOptional = "Q1 focus",
            progress = 0.28f,
            statusNote = "Example progress · 28%"
        ),
        PreviewGoal(
            id = "g3",
            title = "Read 12 non-fiction books",
            horizon = "Annual · Learning",
            quarterOptional = null,
            progress = 0.25f,
            statusNote = "Example progress · 3 of 12"
        )
    )

    val monthlyObjectives = listOf(
        PreviewGoal(
            id = "m1",
            title = "Finish core UI shell and theme system",
            horizon = "This month · Craft",
            quarterOptional = "Q1",
            progress = 0.65f,
            statusNote = "65% illustrative"
        ),
        PreviewGoal(
            id = "m2",
            title = "Review recurring monthly expenses",
            horizon = "This month · Finance",
            quarterOptional = null,
            progress = 0.50f,
            statusNote = "50% illustrative"
        ),
        PreviewGoal(
            id = "m3",
            title = "Complete 250 pages of current book",
            horizon = "This month · Learning",
            quarterOptional = null,
            progress = 0.40f,
            statusNote = "100 / 250 pages"
        )
    )

    val tasks = listOf(
        PreviewTask(
            id = "t1",
            title = "Review spacing and dark-mode contrast on Finance view",
            objective = "Finish core UI shell",
            durationLabel = "35 min",
            completed = false
        ),
        PreviewTask(
            id = "t2",
            title = "List fixed household bills for January",
            objective = "Review recurring expenses",
            durationLabel = "20 min",
            completed = false
        ),
        PreviewTask(
            id = "t3",
            title = "Read chapter 4 notes before evening",
            objective = "Current book",
            durationLabel = "25 min",
            completed = true
        )
    )

    val habits = listOf(
        PreviewHabit("h1", "Morning walk", "Daily · 25 min", doneToday = true),
        PreviewHabit("h2", "Log daily expenses", "Daily · 2 min", doneToday = false),
        PreviewHabit("h3", "Screen-free wind-down", "Weeknights", doneToday = false)
    )

    val ledgerEntries = listOf(
        PreviewLedgerEntry(
            id = "l1",
            title = "Monthly stipend (example)",
            detail = "Income · Primary Bank",
            amountDisplay = "+PKR 150,000",
            kind = LedgerKind.Income
        ),
        PreviewLedgerEntry(
            id = "l2",
            title = "Groceries & essentials",
            detail = "Expense · Cash Wallet",
            amountDisplay = "−PKR 18,450",
            kind = LedgerKind.Expense
        ),
        PreviewLedgerEntry(
            id = "l3",
            title = "Move to Savings Reserve",
            detail = "Internal transfer · Not income/expense",
            amountDisplay = "PKR 25,000",
            kind = LedgerKind.Transfer
        ),
        PreviewLedgerEntry(
            id = "l4",
            title = "Repay friend loan principal",
            detail = "Debt principal · Separate from cash flow",
            amountDisplay = "PKR 10,000",
            kind = LedgerKind.DebtPrincipal
        )
    )

    val assistantPrompts = listOf(
        "Plan this week" to "Turn monthly objectives into realistic tasks for your available hours.",
        "Break down an objective" to "Split one monthly objective into small, reviewable steps.",
        "Draft today's focus" to "Suggest one primary next action and two supporting tasks.",
        "Weekly review" to "Reflect on what moved forward and what to carry over."
    )

    val assistantSampleConversation = listOf(
        PreviewAssistantMessage(
            id = "a1",
            fromUser = true,
            text = "I have 6 hours free this week. How should I sequence my UI shell objective?"
        ),
        PreviewAssistantMessage(
            id = "a2",
            fromUser = false,
            text = "Illustrative preview only — AI is not connected in Phase 01.\n\nWhen Phase 07 is implemented, proposals will appear here for you to preview, edit, and approve before anything is added to Today or Goals."
        )
    )
}
