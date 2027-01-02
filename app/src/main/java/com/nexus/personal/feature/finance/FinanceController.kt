package com.nexus.personal.feature.finance

import com.nexus.personal.data.repository.FinanceRepository
import com.nexus.personal.domain.finance.AccountBalance
import com.nexus.personal.domain.finance.AccountType
import com.nexus.personal.domain.finance.BudgetStatus
import com.nexus.personal.domain.finance.CashFlowSummary
import com.nexus.personal.domain.finance.CategoryBudget
import com.nexus.personal.domain.finance.CategorySpendSummary
import com.nexus.personal.domain.finance.CategoryType
import com.nexus.personal.domain.finance.DebtDirection
import com.nexus.personal.domain.finance.DebtPosition
import com.nexus.personal.domain.finance.DebtRecord
import com.nexus.personal.domain.finance.DebtStatus
import com.nexus.personal.domain.finance.FinanceAccount
import com.nexus.personal.domain.finance.FinanceCalculator
import com.nexus.personal.domain.finance.FinanceCategory
import com.nexus.personal.domain.finance.FinanceTransaction
import com.nexus.personal.domain.finance.FinanceValidators
import com.nexus.personal.domain.finance.NetWorthEstimate
import com.nexus.personal.domain.finance.SavingsGoal
import com.nexus.personal.domain.finance.SavingsGoalProgress
import com.nexus.personal.domain.finance.TransactionType
import com.nexus.personal.domain.planning.ValidationResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth

enum class FinanceSection(val label: String) {
    OVERVIEW("Overview"),
    LEDGER("Ledger"),
    ACCOUNTS("Accounts"),
    BUDGETS("Budgets"),
    SAVINGS("Savings"),
    DEBTS("Debts")
}

data class FinanceUiState(
    val selectedMonth: YearMonth = YearMonth.of(2026, 12),
    val selectedCategoryFilterId: String? = null,
    val selectedSection: FinanceSection = FinanceSection.OVERVIEW,
    val accounts: List<FinanceAccount> = emptyList(),
    val activeAccounts: List<FinanceAccount> = emptyList(),
    val accountBalances: List<AccountBalance> = emptyList(),
    val categories: List<FinanceCategory> = emptyList(),
    val activeExpenseCategories: List<FinanceCategory> = emptyList(),
    val activeIncomeCategories: List<FinanceCategory> = emptyList(),
    val transactions: List<FinanceTransaction> = emptyList(),
    val filteredTransactions: List<FinanceTransaction> = emptyList(),
    val cashFlow: CashFlowSummary? = null,
    val categorySpend: List<CategorySpendSummary> = emptyList(),
    val budgetStatuses: List<BudgetStatus> = emptyList(),
    val savingsProgress: List<SavingsGoalProgress> = emptyList(),
    val debtPositions: List<DebtPosition> = emptyList(),
    val netWorth: NetWorthEstimate? = null,
    val feedbackMessage: String? = null
)

/**
 * Presentation controller for Phase 04 Personal Finance (PKR integer paisa).
 * All calculations are delegated strictly to [FinanceCalculator] and [FinanceRepository].
 */
class FinanceController(
    private val repository: FinanceRepository,
    private val scope: CoroutineScope,
    private val clock: Clock = Clock.systemUTC()
) {
    private val _selectedMonth = MutableStateFlow(YearMonth.now(clock))
    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    private val _selectedSection = MutableStateFlow(FinanceSection.OVERVIEW)
    private val _feedback = MutableStateFlow<String?>(null)

    private val rawDataFlow = combine(
        repository.observeAccounts(),
        repository.observeCategories(),
        repository.observeTransactions(),
        repository.observeBudgets(),
        repository.observeSavingsGoals()
    ) { accounts, categories, transactions, budgets, savings ->
        RawFinanceBundle(accounts, categories, transactions, budgets, savings)
    }

    val uiState: StateFlow<FinanceUiState> = combine(
        rawDataFlow,
        repository.observeDebts(),
        combine(_selectedMonth, _selectedCategoryId, _selectedSection, _feedback) { month, cat, section, msg ->
            FilterBundle(month, cat, section, msg)
        }
    ) { raw, debts, filters ->
        val start = filters.month.atDay(1)
        val end = filters.month.atEndOfMonth()

        val activeAccounts = raw.accounts.filter { !it.isArchived }
        val accountBalances = FinanceCalculator.computeAccountBalances(raw.accounts, raw.transactions)
        val activeAccountBalances = accountBalances.filter { !it.account.isArchived }

        val cashFlow = FinanceCalculator.computePeriodCashFlow(raw.transactions, start, end)
        val categorySpend = FinanceCalculator.computeCategorySpend(raw.categories, raw.transactions, start, end)
        val budgetStatuses = FinanceCalculator.computeBudgetStatuses(raw.budgets, raw.categories, raw.transactions, filters.month)
        val savingsProgress = raw.savings
            .filter { !it.isArchived }
            .map { FinanceCalculator.computeSavingsGoalProgress(it, accountBalances) }
        val debtPositions = debts
            .filter { it.status != DebtStatus.ARCHIVED }
            .map { FinanceCalculator.computeDebtPosition(it, raw.transactions) }
        val netWorth = FinanceCalculator.computeNetWorth(activeAccountBalances, debts, raw.transactions)

        val filteredTx = raw.transactions.filter { tx ->
            val inMonth = !tx.transactionDate.isBefore(start) && !tx.transactionDate.isAfter(end)
            val matchesCat = filters.categoryId == null || tx.categoryId == filters.categoryId
            inMonth && matchesCat
        }

        FinanceUiState(
            selectedMonth = filters.month,
            selectedCategoryFilterId = filters.categoryId,
            selectedSection = filters.section,
            accounts = raw.accounts,
            activeAccounts = activeAccounts,
            accountBalances = accountBalances,
            categories = raw.categories,
            activeExpenseCategories = raw.categories.filter { !it.isArchived && it.type == CategoryType.EXPENSE },
            activeIncomeCategories = raw.categories.filter { !it.isArchived && it.type == CategoryType.INCOME },
            transactions = raw.transactions,
            filteredTransactions = filteredTx,
            cashFlow = cashFlow,
            categorySpend = categorySpend,
            budgetStatuses = budgetStatuses,
            savingsProgress = savingsProgress,
            debtPositions = debtPositions,
            netWorth = netWorth,
            feedbackMessage = filters.feedback
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FinanceUiState(selectedMonth = YearMonth.now(clock))
    )

    fun setSection(section: FinanceSection) {
        _selectedSection.value = section
    }

    fun shiftMonth(delta: Long) {
        _selectedMonth.value = _selectedMonth.value.plusMonths(delta)
    }

    fun setCategoryFilter(categoryId: String?) {
        _selectedCategoryId.value = categoryId
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun todayDate(): LocalDate = LocalDate.now(clock)

    fun saveAccount(
        existing: FinanceAccount?,
        name: String,
        type: AccountType,
        openingBalanceText: String,
        openingDateText: String,
        note: String
    ): Map<String, String> {
        val result = FinanceValidators.validateAccount(name, type, openingBalanceText, openingDateText, note)
        return when (result) {
            is ValidationResult.Invalid -> result.errors
            is ValidationResult.Valid -> {
                val input = result.value
                val now = clock.instant()
                val account = existing?.copy(
                    name = input.name,
                    type = input.type,
                    openingBalancePaisa = input.openingBalancePaisa,
                    openingBalanceDate = input.openingBalanceDate,
                    note = input.note,
                    updatedAt = now
                ) ?: FinanceAccount(
                    name = input.name,
                    type = input.type,
                    openingBalancePaisa = input.openingBalancePaisa,
                    openingBalanceDate = input.openingBalanceDate,
                    note = input.note,
                    createdAt = now,
                    updatedAt = now
                )
                scope.launch {
                    repository.saveAccount(account)
                    _feedback.value = if (existing == null) "Account added." else "Account updated."
                }
                emptyMap()
            }
        }
    }

    fun setAccountArchived(id: String, archived: Boolean) {
        scope.launch {
            repository.setAccountArchived(id, archived, clock.instant())
            _feedback.value = if (archived) "Account archived." else "Account restored."
        }
    }

    fun saveCategory(name: String, type: CategoryType): Map<String, String> {
        val clean = name.trim()
        if (clean.isEmpty()) return mapOf("name" to "Category name is required.")
        scope.launch {
            repository.saveCategory(
                FinanceCategory(
                    name = clean,
                    type = type,
                    createdAt = clock.instant()
                )
            )
            _feedback.value = "Category added."
        }
        return emptyMap()
    }

    fun setCategoryArchived(id: String, archived: Boolean) {
        scope.launch {
            repository.setCategoryArchived(id, archived)
            _feedback.value = if (archived) "Category archived." else "Category restored."
        }
    }

    fun saveIncomeOrExpense(
        existing: FinanceTransaction?,
        type: TransactionType,
        accountId: String?,
        categoryId: String?,
        amountText: String,
        dateText: String,
        note: String
    ): Map<String, String> {
        if (accountId.isNullOrBlank()) return mapOf("account" to "Select an account.")
        if (categoryId.isNullOrBlank()) return mapOf("category" to "Select a category.")
        val result = FinanceValidators.validateAmountDate(amountText, dateText, note)
        return when (result) {
            is ValidationResult.Invalid -> result.errors
            is ValidationResult.Valid -> {
                val input = result.value
                val now = clock.instant()
                val tx = existing?.copy(
                    type = type,
                    amountPaisa = input.amountPaisa,
                    accountId = accountId,
                    categoryId = categoryId,
                    transactionDate = input.date,
                    note = input.note,
                    updatedAt = now
                ) ?: FinanceTransaction(
                    type = type,
                    amountPaisa = input.amountPaisa,
                    accountId = accountId,
                    categoryId = categoryId,
                    transactionDate = input.date,
                    note = input.note,
                    createdAt = now,
                    updatedAt = now
                )
                scope.launch {
                    repository.saveIncomeOrExpense(tx)
                    _feedback.value = if (existing == null) "${type.label} recorded." else "${type.label} updated."
                }
                emptyMap()
            }
        }
    }

    fun recordTransfer(
        sourceAccountId: String?,
        destinationAccountId: String?,
        amountText: String,
        dateText: String,
        note: String
    ): Map<String, String> {
        val result = FinanceValidators.validateTransfer(sourceAccountId, destinationAccountId, amountText, dateText, note)
        return when (result) {
            is ValidationResult.Invalid -> result.errors
            is ValidationResult.Valid -> {
                val input = result.value
                scope.launch {
                    repository.recordTransfer(
                        sourceAccountId = input.sourceAccountId,
                        destinationAccountId = input.destinationAccountId,
                        amountPaisa = input.amountPaisa,
                        date = input.date,
                        note = input.note,
                        now = clock.instant()
                    )
                    _feedback.value = "Transfer recorded (not counted as income or expense)."
                }
                emptyMap()
            }
        }
    }

    fun recordRefund(
        originalExpense: FinanceTransaction,
        accountId: String,
        amountText: String,
        dateText: String,
        note: String
    ): Map<String, String> {
        val refundable = FinanceCalculator.computeRefundablePaisa(originalExpense, uiState.value.transactions)
        val result = FinanceValidators.validateAmountDate(amountText, dateText, note, maxPaisa = refundable)
        return when (result) {
            is ValidationResult.Invalid -> result.errors
            is ValidationResult.Valid -> {
                val input = result.value
                scope.launch {
                    try {
                        repository.recordRefund(
                            originalExpenseId = originalExpense.id,
                            accountId = accountId,
                            amountPaisa = input.amountPaisa,
                            date = input.date,
                            note = input.note,
                            now = clock.instant()
                        )
                        _feedback.value = "Refund recorded."
                    } catch (e: Exception) {
                        _feedback.value = e.message ?: "Could not record refund."
                    }
                }
                emptyMap()
            }
        }
    }

    fun deleteTransaction(id: String) {
        scope.launch {
            try {
                repository.deleteTransaction(id)
                _feedback.value = "Transaction deleted."
            } catch (_: Exception) {
                _feedback.value = "Cannot delete this entry because linked refunds exist."
            }
        }
    }

    fun saveBudget(
        categoryId: String?,
        yearText: String,
        monthText: String,
        limitText: String
    ): Map<String, String> {
        val result = FinanceValidators.validateBudget(categoryId, yearText, monthText, limitText)
        return when (result) {
            is ValidationResult.Invalid -> result.errors
            is ValidationResult.Valid -> {
                val input = result.value
                val now = clock.instant()
                scope.launch {
                    repository.saveBudget(
                        CategoryBudget(
                            categoryId = input.categoryId,
                            year = input.year,
                            month = input.month,
                            limitPaisa = input.limitPaisa,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                    _feedback.value = "Budget saved."
                }
                emptyMap()
            }
        }
    }

    fun saveSavingsGoal(
        existing: SavingsGoal?,
        name: String,
        targetText: String,
        targetDateText: String,
        linkedAccountId: String?,
        manualProgressText: String,
        note: String
    ): Map<String, String> {
        val result = FinanceValidators.validateSavingsGoal(name, targetText, targetDateText, linkedAccountId, manualProgressText, note)
        return when (result) {
            is ValidationResult.Invalid -> result.errors
            is ValidationResult.Valid -> {
                val input = result.value
                val now = clock.instant()
                val goal = existing?.copy(
                    name = input.name,
                    targetPaisa = input.targetPaisa,
                    targetDate = input.targetDate,
                    linkedAccountId = input.linkedAccountId,
                    manualProgressPaisa = input.manualProgressPaisa,
                    note = input.note,
                    updatedAt = now
                ) ?: SavingsGoal(
                    name = input.name,
                    targetPaisa = input.targetPaisa,
                    targetDate = input.targetDate,
                    linkedAccountId = input.linkedAccountId,
                    manualProgressPaisa = input.manualProgressPaisa,
                    note = input.note,
                    createdAt = now,
                    updatedAt = now
                )
                scope.launch {
                    repository.saveSavingsGoal(goal)
                    _feedback.value = if (existing == null) "Savings goal added." else "Savings goal updated."
                }
                emptyMap()
            }
        }
    }

    fun saveDebt(
        direction: DebtDirection,
        personName: String,
        principalText: String,
        issueDateText: String,
        dueDateText: String,
        note: String,
        initialCashAccountId: String?
    ): Map<String, String> {
        val result = FinanceValidators.validateDebt(direction, personName, principalText, issueDateText, dueDateText, note)
        return when (result) {
            is ValidationResult.Invalid -> result.errors
            is ValidationResult.Valid -> {
                val input = result.value
                val now = clock.instant()
                scope.launch {
                    repository.saveDebtWithOptionalMovement(
                        debt = DebtRecord(
                            direction = input.direction,
                            personName = input.personName,
                            principalPaisa = input.principalPaisa,
                            issueDate = input.issueDate,
                            dueDate = input.dueDate,
                            note = input.note,
                            createdAt = now,
                            updatedAt = now
                        ),
                        accountIdForInitialCashMovement = initialCashAccountId,
                        now = now
                    )
                    _feedback.value = "Debt record saved."
                }
                emptyMap()
            }
        }
    }

    fun recordDebtMovement(
        debtPosition: DebtPosition,
        movementType: TransactionType,
        accountId: String?,
        amountText: String,
        dateText: String,
        note: String
    ): Map<String, String> {
        if (accountId.isNullOrBlank()) return mapOf("account" to "Select an account.")
        val isRepayment = movementType == TransactionType.DEBT_REPAY_OUT || movementType == TransactionType.DEBT_REPAY_IN
        val max = if (isRepayment) debtPosition.remainingPaisa else null
        val result = FinanceValidators.validateAmountDate(amountText, dateText, note, maxPaisa = max)
        return when (result) {
            is ValidationResult.Invalid -> result.errors
            is ValidationResult.Valid -> {
                val input = result.value
                scope.launch {
                    try {
                        repository.recordDebtMovement(
                            debtId = debtPosition.debt.id,
                            movementType = movementType,
                            accountId = accountId,
                            amountPaisa = input.amountPaisa,
                            date = input.date,
                            note = input.note,
                            now = clock.instant()
                        )
                        _feedback.value = "${movementType.label} recorded (separate from income/expense)."
                    } catch (e: Exception) {
                        _feedback.value = e.message ?: "Could not record debt movement."
                    }
                }
                emptyMap()
            }
        }
    }

    fun archiveDebt(debtId: String) {
        scope.launch {
            repository.setDebtStatus(debtId, DebtStatus.ARCHIVED, clock.instant())
            _feedback.value = "Debt archived."
        }
    }

    private data class RawFinanceBundle(
        val accounts: List<FinanceAccount>,
        val categories: List<FinanceCategory>,
        val transactions: List<FinanceTransaction>,
        val budgets: List<CategoryBudget>,
        val savings: List<SavingsGoal>
    )

    private data class FilterBundle(
        val month: YearMonth,
        val categoryId: String?,
        val section: FinanceSection,
        val feedback: String?
    )
}
