package com.nexus.personal.domain.finance

import com.nexus.personal.core.money.Paisa
import java.time.LocalDate
import java.time.YearMonth

/**
 * Pure, deterministic PKR financial calculation engine using integer paisa ([Long]) only.
 * Zero Float/Double operations are permitted here.
 */
object FinanceCalculator {

    /**
     * Reconciles a single account's exact balance from its opening balance plus all ledger movements.
     */
    fun computeAccountBalance(
        account: FinanceAccount,
        transactions: List<FinanceTransaction>
    ): Long {
        var balance = account.openingBalancePaisa
        for (tx in transactions) {
            when (tx.type) {
                TransactionType.INCOME,
                TransactionType.REFUND,
                TransactionType.DEBT_BORROW,
                TransactionType.DEBT_REPAY_IN -> {
                    if (tx.accountId == account.id) {
                        balance = Paisa.add(balance, tx.amountPaisa)
                    }
                }
                TransactionType.EXPENSE,
                TransactionType.DEBT_LEND,
                TransactionType.DEBT_REPAY_OUT -> {
                    if (tx.accountId == account.id) {
                        balance = Paisa.subtract(balance, tx.amountPaisa)
                    }
                }
                TransactionType.TRANSFER -> {
                    if (tx.accountId == account.id) {
                        balance = Paisa.subtract(balance, tx.amountPaisa)
                    }
                    if (tx.destinationAccountId == account.id) {
                        balance = Paisa.add(balance, tx.amountPaisa)
                    }
                }
            }
        }
        return balance
    }

    fun computeAccountBalances(
        accounts: List<FinanceAccount>,
        transactions: List<FinanceTransaction>
    ): List<AccountBalance> = accounts.map { account ->
        AccountBalance(
            account = account,
            balancePaisa = computeAccountBalance(account, transactions)
        )
    }

    /**
     * Computes remaining refundable paisa for an expense transaction.
     */
    fun computeRefundablePaisa(
        expense: FinanceTransaction,
        allTransactions: List<FinanceTransaction>
    ): Long {
        if (expense.type != TransactionType.EXPENSE) return 0L
        val alreadyRefunded = allTransactions
            .filter { it.type == TransactionType.REFUND && it.refundOfTransactionId == expense.id }
            .fold(0L) { acc, tx -> Paisa.add(acc, tx.amountPaisa) }
        return (Paisa.subtract(expense.amountPaisa, alreadyRefunded)).coerceAtLeast(0L)
    }

    /**
     * Computes period cash flow strictly from INCOME, EXPENSE, and linked REFUNDs.
     *
     * Transfers and debt principal movements are strictly EXCLUDED from income, expense,
     * and net cash flow, and returned only in separate informational fields.
     */
    fun computePeriodCashFlow(
        transactions: List<FinanceTransaction>,
        startDate: LocalDate,
        endDate: LocalDate
    ): CashFlowSummary {
        var income = 0L
        var grossExpense = 0L
        var refunds = 0L
        var transferVolume = 0L
        var debtInflow = 0L
        var debtOutflow = 0L

        for (tx in transactions) {
            if (tx.transactionDate.isBefore(startDate) || tx.transactionDate.isAfter(endDate)) continue
            when (tx.type) {
                TransactionType.INCOME -> income = Paisa.add(income, tx.amountPaisa)
                TransactionType.EXPENSE -> grossExpense = Paisa.add(grossExpense, tx.amountPaisa)
                TransactionType.REFUND -> refunds = Paisa.add(refunds, tx.amountPaisa)
                TransactionType.TRANSFER -> transferVolume = Paisa.add(transferVolume, tx.amountPaisa)
                TransactionType.DEBT_BORROW,
                TransactionType.DEBT_REPAY_IN -> debtInflow = Paisa.add(debtInflow, tx.amountPaisa)
                TransactionType.DEBT_LEND,
                TransactionType.DEBT_REPAY_OUT -> debtOutflow = Paisa.add(debtOutflow, tx.amountPaisa)
            }
        }

        val netExpense = (Paisa.subtract(grossExpense, refunds)).coerceAtLeast(0L)
        val netCashFlow = Paisa.subtract(income, netExpense)

        return CashFlowSummary(
            startDate = startDate,
            endDate = endDate,
            incomePaisa = income,
            grossExpensePaisa = grossExpense,
            refundsPaisa = refunds,
            netExpensePaisa = netExpense,
            netCashFlowPaisa = netCashFlow,
            transferVolumePaisa = transferVolume,
            debtInflowPaisa = debtInflow,
            debtOutflowPaisa = debtOutflow
        )
    }

    /**
     * Computes net expense per category within [startDate, endDate] (EXPENSE minus linked REFUND).
     * Excludes transfers and debt movements.
     */
    fun computeCategorySpend(
        categories: List<FinanceCategory>,
        transactions: List<FinanceTransaction>,
        startDate: LocalDate,
        endDate: LocalDate
    ): List<CategorySpendSummary> {
        val txById = transactions.associateBy { it.id }
        val spendByCategory = mutableMapOf<String, Long>()

        for (tx in transactions) {
            if (tx.transactionDate.isBefore(startDate) || tx.transactionDate.isAfter(endDate)) continue
            when (tx.type) {
                TransactionType.EXPENSE -> {
                    val catId = tx.categoryId ?: continue
                    spendByCategory[catId] = Paisa.add(spendByCategory[catId] ?: 0L, tx.amountPaisa)
                }
                TransactionType.REFUND -> {
                    val catId = tx.categoryId
                        ?: tx.refundOfTransactionId?.let { txById[it]?.categoryId }
                        ?: continue
                    spendByCategory[catId] = Paisa.subtract(spendByCategory[catId] ?: 0L, tx.amountPaisa)
                }
                else -> Unit // Transfers and debt movements excluded
            }
        }

        return categories
            .filter { it.type == CategoryType.EXPENSE }
            .mapNotNull { cat ->
                val spent = (spendByCategory[cat.id] ?: 0L).coerceAtLeast(0L)
                if (spent > 0L) CategorySpendSummary(cat, spent) else null
            }
            .sortedByDescending { it.spentPaisa }
    }

    /**
     * Evaluates monthly budgets strictly against eligible expenses minus linked refunds
     * in the matching category and calendar month.
     */
    fun computeBudgetStatuses(
        budgets: List<CategoryBudget>,
        categories: List<FinanceCategory>,
        transactions: List<FinanceTransaction>,
        yearMonth: YearMonth
    ): List<BudgetStatus> {
        val start = yearMonth.atDay(1)
        val end = yearMonth.atEndOfMonth()
        val categoryMap = categories.associateBy { it.id }
        val spendMap = computeCategorySpend(categories, transactions, start, end)
            .associate { it.category.id to it.spentPaisa }

        return budgets
            .filter { it.year == yearMonth.year && it.month == yearMonth.monthValue }
            .mapNotNull { budget ->
                val category = categoryMap[budget.categoryId] ?: return@mapNotNull null
                val spent = spendMap[budget.categoryId] ?: 0L
                val remaining = Paisa.subtract(budget.limitPaisa, spent)
                BudgetStatus(
                    budget = budget,
                    category = category,
                    spentPaisa = spent,
                    remainingPaisa = remaining,
                    isOverBudget = spent > budget.limitPaisa
                )
            }
            .sortedBy { it.category.name.lowercase() }
    }

    fun computeDebtPosition(
        debt: DebtRecord,
        transactions: List<FinanceTransaction>
    ): DebtPosition {
        val repaymentType = when (debt.direction) {
            DebtDirection.I_OWE -> TransactionType.DEBT_REPAY_OUT
            DebtDirection.OWED_TO_ME -> TransactionType.DEBT_REPAY_IN
        }
        val repaid = transactions
            .filter { it.debtId == debt.id && it.type == repaymentType }
            .fold(0L) { acc, tx -> Paisa.add(acc, tx.amountPaisa) }
        val remaining = Paisa.subtract(debt.principalPaisa, repaid).coerceAtLeast(0L)
        return DebtPosition(
            debt = debt,
            repaidPaisa = repaid,
            remainingPaisa = remaining
        )
    }

    /**
     * Integer basis-point progress ratio in 0..10000 (no Float/Double in finance math).
     * UI may convert only at render time for Compose progress bar width.
     */
    fun progressBasisPoints(currentPaisa: Long, targetPaisa: Long): Int {
        if (targetPaisa <= 0L || currentPaisa <= 0L) return 0
        if (currentPaisa >= targetPaisa) return 10_000
        return ((currentPaisa * 10_000L) / targetPaisa).toInt().coerceIn(0, 10_000)
    }

    fun computeSavingsGoalProgress(
        goal: SavingsGoal,
        accountBalances: List<AccountBalance>
    ): SavingsGoalProgress {
        val linked = goal.linkedAccountId?.let { id ->
            accountBalances.firstOrNull { it.account.id == id }
        }
        val current = linked?.balancePaisa ?: (goal.manualProgressPaisa ?: 0L)
        val remaining = Paisa.subtract(goal.targetPaisa, current).coerceAtLeast(0L)
        return SavingsGoalProgress(
            goal = goal,
            currentPaisa = current,
            remainingPaisa = remaining,
            derivedFromAccount = linked != null,
            linkedAccountName = linked?.account?.name
        )
    }

    /**
     * Estimated net worth:
     * - assets = sum(account balances) + sum(open receivables)
     * - liabilities = sum(open "I owe" amounts)
     * - net worth = assets - liabilities
     */
    fun computeNetWorth(
        accountBalances: List<AccountBalance>,
        debts: List<DebtRecord>,
        transactions: List<FinanceTransaction>
    ): NetWorthEstimate {
        val accountsTotal = accountBalances.fold(0L) { acc, ab -> Paisa.add(acc, ab.balancePaisa) }
        var receivables = 0L
        var liabilities = 0L

        for (debt in debts) {
            if (debt.status == DebtStatus.ARCHIVED) continue
            val remaining = computeDebtPosition(debt, transactions).remainingPaisa
            when (debt.direction) {
                DebtDirection.OWED_TO_ME -> receivables = Paisa.add(receivables, remaining)
                DebtDirection.I_OWE -> liabilities = Paisa.add(liabilities, remaining)
            }
        }

        val assets = Paisa.add(accountsTotal, receivables)
        val netWorth = Paisa.subtract(assets, liabilities)
        return NetWorthEstimate(
            accountsTotalPaisa = accountsTotal,
            receivablesPaisa = receivables,
            liabilitiesPaisa = liabilities,
            assetsPaisa = assets,
            netWorthPaisa = netWorth
        )
    }
}
