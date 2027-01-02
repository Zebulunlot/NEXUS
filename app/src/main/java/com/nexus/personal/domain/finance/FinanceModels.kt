package com.nexus.personal.domain.finance

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

// --- Enums (pure Kotlin; persisted via explicit Room TypeConverters) ---

enum class AccountType(val label: String) {
    CASH("Cash"),
    BANK("Bank"),
    WALLET("Wallet"),
    SAVINGS("Savings"),
    OTHER("Other")
}

enum class CategoryType(val label: String) {
    INCOME("Income"),
    EXPENSE("Expense")
}

enum class TransactionType(val label: String) {
    INCOME("Income"),
    EXPENSE("Expense"),
    TRANSFER("Transfer"),
    REFUND("Refund"),
    DEBT_BORROW("Borrowed"),
    DEBT_LEND("Lent"),
    DEBT_REPAY_OUT("Repaid debt"),
    DEBT_REPAY_IN("Collected debt")
}

enum class DebtDirection(val label: String) {
    I_OWE("I owe"),
    OWED_TO_ME("Owed to me")
}

enum class DebtStatus(val label: String) {
    OPEN("Open"),
    PARTIALLY_SETTLED("Partial"),
    SETTLED("Settled"),
    ARCHIVED("Archived")
}

// --- Pure Domain Models (strictly integer Long paisa; zero Float/Double) ---

data class FinanceAccount(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: AccountType,
    val openingBalancePaisa: Long = 0L,
    val openingBalanceDate: LocalDate,
    val isArchived: Boolean = false,
    val note: String = "",
    val createdAt: Instant,
    val updatedAt: Instant
)

data class FinanceCategory(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: CategoryType,
    val isArchived: Boolean = false,
    val createdAt: Instant
)

data class FinanceTransaction(
    val id: String = UUID.randomUUID().toString(),
    val type: TransactionType,
    /** Strictly positive (> 0L) amount in integer paisa. Direction is encoded by [type]. */
    val amountPaisa: Long,
    val accountId: String,
    val destinationAccountId: String? = null,
    val transferGroupId: String? = null,
    val categoryId: String? = null,
    val debtId: String? = null,
    val refundOfTransactionId: String? = null,
    val transactionDate: LocalDate,
    val note: String = "",
    val createdAt: Instant,
    val updatedAt: Instant
) {
    init {
        require(amountPaisa > 0L) { "amountPaisa must be strictly positive, got $amountPaisa" }
    }
}

data class CategoryBudget(
    val id: String = UUID.randomUUID().toString(),
    val categoryId: String,
    val year: Int,
    val month: Int,
    val limitPaisa: Long,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    init {
        require(month in 1..12) { "month must be in 1..12, got $month" }
        require(limitPaisa > 0L) { "limitPaisa must be positive, got $limitPaisa" }
    }

    val yearMonth: YearMonth
        get() = YearMonth.of(year, month)
}

data class SavingsGoal(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val targetPaisa: Long,
    val targetDate: LocalDate? = null,
    /** If set, progress derives from this account's reconciled balance (never implies a separate cash balance). */
    val linkedAccountId: String? = null,
    /** Manual goal-tracking figure used only when [linkedAccountId] is null. */
    val manualProgressPaisa: Long? = null,
    val note: String = "",
    val isArchived: Boolean = false,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    init {
        require(targetPaisa > 0L) { "targetPaisa must be positive, got $targetPaisa" }
    }
}

data class DebtRecord(
    val id: String = UUID.randomUUID().toString(),
    val direction: DebtDirection,
    val personName: String,
    val principalPaisa: Long,
    val issueDate: LocalDate,
    val dueDate: LocalDate? = null,
    val status: DebtStatus = DebtStatus.OPEN,
    val note: String = "",
    val createdAt: Instant,
    val updatedAt: Instant
) {
    init {
        require(principalPaisa > 0L) { "principalPaisa must be positive, got $principalPaisa" }
    }
}

// --- Derived Deterministic Summaries (computed strictly in Kotlin code) ---

data class AccountBalance(
    val account: FinanceAccount,
    val balancePaisa: Long
)

data class CashFlowSummary(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val incomePaisa: Long,
    val grossExpensePaisa: Long,
    val refundsPaisa: Long,
    val netExpensePaisa: Long,
    val netCashFlowPaisa: Long,
    /** Shown separately; NEVER included in income/expense/netCashFlow. */
    val transferVolumePaisa: Long,
    val debtInflowPaisa: Long,
    val debtOutflowPaisa: Long
)

data class CategorySpendSummary(
    val category: FinanceCategory,
    val spentPaisa: Long
)

data class BudgetStatus(
    val budget: CategoryBudget,
    val category: FinanceCategory,
    val spentPaisa: Long,
    val remainingPaisa: Long,
    val isOverBudget: Boolean
)

data class DebtPosition(
    val debt: DebtRecord,
    val repaidPaisa: Long,
    val remainingPaisa: Long
)

data class NetWorthEstimate(
    val accountsTotalPaisa: Long,
    val receivablesPaisa: Long,
    val liabilitiesPaisa: Long,
    val assetsPaisa: Long,
    val netWorthPaisa: Long
)

data class SavingsGoalProgress(
    val goal: SavingsGoal,
    val currentPaisa: Long,
    val remainingPaisa: Long,
    val derivedFromAccount: Boolean,
    val linkedAccountName: String?
)
