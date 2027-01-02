package com.nexus.personal.data.repository

import androidx.room.withTransaction
import com.nexus.personal.core.money.Paisa
import com.nexus.personal.data.local.NexusDatabase
import com.nexus.personal.data.local.entity.toDomain
import com.nexus.personal.data.local.entity.toEntity
import com.nexus.personal.domain.finance.CategoryBudget
import com.nexus.personal.domain.finance.DebtDirection
import com.nexus.personal.domain.finance.DebtRecord
import com.nexus.personal.domain.finance.DebtStatus
import com.nexus.personal.domain.finance.FinanceAccount
import com.nexus.personal.domain.finance.FinanceCalculator
import com.nexus.personal.domain.finance.FinanceCategory
import com.nexus.personal.domain.finance.FinanceTransaction
import com.nexus.personal.domain.finance.SavingsGoal
import com.nexus.personal.domain.finance.TransactionType
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

interface FinanceRepository {
    fun observeAccounts(): Flow<List<FinanceAccount>>
    fun observeCategories(): Flow<List<FinanceCategory>>
    fun observeTransactions(): Flow<List<FinanceTransaction>>
    fun observeBudgets(): Flow<List<CategoryBudget>>
    fun observeSavingsGoals(): Flow<List<SavingsGoal>>
    fun observeDebts(): Flow<List<DebtRecord>>

    suspend fun saveAccount(account: FinanceAccount)
    suspend fun setAccountArchived(id: String, archived: Boolean, now: Instant)

    suspend fun saveCategory(category: FinanceCategory)
    suspend fun setCategoryArchived(id: String, archived: Boolean)

    suspend fun saveIncomeOrExpense(transaction: FinanceTransaction)
    suspend fun recordTransfer(
        sourceAccountId: String,
        destinationAccountId: String,
        amountPaisa: Long,
        date: LocalDate,
        note: String,
        now: Instant
    ): FinanceTransaction

    suspend fun recordRefund(
        originalExpenseId: String,
        accountId: String,
        amountPaisa: Long,
        date: LocalDate,
        note: String,
        now: Instant
    ): FinanceTransaction

    suspend fun deleteTransaction(id: String)

    suspend fun saveBudget(budget: CategoryBudget)
    suspend fun deleteBudget(id: String)

    suspend fun saveSavingsGoal(goal: SavingsGoal)
    suspend fun setSavingsGoalArchived(id: String, archived: Boolean, now: Instant)

    suspend fun saveDebtWithOptionalMovement(
        debt: DebtRecord,
        accountIdForInitialCashMovement: String?,
        now: Instant
    )

    suspend fun recordDebtMovement(
        debtId: String,
        movementType: TransactionType,
        accountId: String,
        amountPaisa: Long,
        date: LocalDate,
        note: String,
        now: Instant
    ): FinanceTransaction

    suspend fun setDebtStatus(debtId: String, status: DebtStatus, now: Instant)
}

class RoomFinanceRepository(
    private val database: NexusDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : FinanceRepository {

    private val accountDao = database.financeAccountDao()
    private val categoryDao = database.financeCategoryDao()
    private val transactionDao = database.financeTransactionDao()
    private val budgetDao = database.categoryBudgetDao()
    private val savingsGoalDao = database.savingsGoalDao()
    private val debtDao = database.debtDao()

    override fun observeAccounts(): Flow<List<FinanceAccount>> =
        accountDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeCategories(): Flow<List<FinanceCategory>> =
        categoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeTransactions(): Flow<List<FinanceTransaction>> =
        transactionDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeBudgets(): Flow<List<CategoryBudget>> =
        budgetDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeSavingsGoals(): Flow<List<SavingsGoal>> =
        savingsGoalDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeDebts(): Flow<List<DebtRecord>> =
        debtDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun saveAccount(account: FinanceAccount) = withContext(ioDispatcher) {
        accountDao.upsert(account.toEntity())
    }

    override suspend fun setAccountArchived(id: String, archived: Boolean, now: Instant) =
        withContext(ioDispatcher) {
            accountDao.setArchived(id, archived, now)
        }

    override suspend fun saveCategory(category: FinanceCategory) = withContext(ioDispatcher) {
        categoryDao.upsert(category.toEntity())
    }

    override suspend fun setCategoryArchived(id: String, archived: Boolean) =
        withContext(ioDispatcher) {
            categoryDao.setArchived(id, archived)
        }

    override suspend fun saveIncomeOrExpense(transaction: FinanceTransaction) =
        withContext(ioDispatcher) {
            require(
                transaction.type == TransactionType.INCOME ||
                    transaction.type == TransactionType.EXPENSE
            ) { "Expected INCOME or EXPENSE, got ${transaction.type}" }
            transactionDao.upsert(transaction.toEntity())
        }

    override suspend fun recordTransfer(
        sourceAccountId: String,
        destinationAccountId: String,
        amountPaisa: Long,
        date: LocalDate,
        note: String,
        now: Instant
    ): FinanceTransaction = withContext(ioDispatcher) {
        require(sourceAccountId != destinationAccountId) { "Transfer accounts must differ." }
        require(amountPaisa > 0L) { "Transfer amount must be positive." }
        database.withTransaction {
            val tx = FinanceTransaction(
                type = TransactionType.TRANSFER,
                amountPaisa = amountPaisa,
                accountId = sourceAccountId,
                destinationAccountId = destinationAccountId,
                transferGroupId = UUID.randomUUID().toString(),
                transactionDate = date,
                note = note.trim(),
                createdAt = now,
                updatedAt = now
            )
            transactionDao.upsert(tx.toEntity())
            tx
        }
    }

    override suspend fun recordRefund(
        originalExpenseId: String,
        accountId: String,
        amountPaisa: Long,
        date: LocalDate,
        note: String,
        now: Instant
    ): FinanceTransaction = withContext(ioDispatcher) {
        database.withTransaction {
            val original = transactionDao.getById(originalExpenseId)?.toDomain()
                ?: error("Original expense not found.")
            require(original.type == TransactionType.EXPENSE) { "Can only refund an EXPENSE transaction." }
            val existing = transactionDao.getRefundsFor(originalExpenseId).map { it.toDomain() }
            val refundable = FinanceCalculator.computeRefundablePaisa(original, existing)
            require(amountPaisa in 1L..refundable) {
                "Refund of ${Paisa.formatPkr(amountPaisa)} exceeds refundable ${Paisa.formatPkr(refundable)}."
            }
            val refund = FinanceTransaction(
                type = TransactionType.REFUND,
                amountPaisa = amountPaisa,
                accountId = accountId,
                categoryId = original.categoryId,
                refundOfTransactionId = originalExpenseId,
                transactionDate = date,
                note = note.trim(),
                createdAt = now,
                updatedAt = now
            )
            transactionDao.upsert(refund.toEntity())
            refund
        }
    }

    override suspend fun deleteTransaction(id: String) = withContext(ioDispatcher) {
        database.withTransaction {
            val tx = transactionDao.getById(id)?.toDomain() ?: return@withTransaction
            transactionDao.deleteById(id)
            // If deleting a debt repayment, recompute the linked debt status atomically
            val debtId = tx.debtId
            if (debtId != null) {
                val debt = debtDao.getById(debtId)?.toDomain() ?: return@withTransaction
                val remainingTx = transactionDao.getForDebt(debtId).map { it.toDomain() }
                val position = FinanceCalculator.computeDebtPosition(debt, remainingTx)
                val nextStatus = when {
                    debt.status == DebtStatus.ARCHIVED -> DebtStatus.ARCHIVED
                    position.remainingPaisa == 0L -> DebtStatus.SETTLED
                    position.repaidPaisa > 0L -> DebtStatus.PARTIALLY_SETTLED
                    else -> DebtStatus.OPEN
                }
                debtDao.upsert(debt.copy(status = nextStatus, updatedAt = Instant.now()).toEntity())
            }
        }
    }

    override suspend fun saveBudget(budget: CategoryBudget) = withContext(ioDispatcher) {
        database.withTransaction {
            val existing = budgetDao.getForCategoryMonth(budget.categoryId, budget.year, budget.month)
            val resolved = if (existing != null && existing.id != budget.id) {
                budget.copy(id = existing.id, createdAt = existing.createdAt)
            } else {
                budget
            }
            budgetDao.upsert(resolved.toEntity())
        }
    }

    override suspend fun deleteBudget(id: String) = withContext(ioDispatcher) {
        budgetDao.deleteById(id)
    }

    override suspend fun saveSavingsGoal(goal: SavingsGoal) = withContext(ioDispatcher) {
        savingsGoalDao.upsert(goal.toEntity())
    }

    override suspend fun setSavingsGoalArchived(id: String, archived: Boolean, now: Instant) =
        withContext(ioDispatcher) {
            savingsGoalDao.setArchived(id, archived, now)
        }

    override suspend fun saveDebtWithOptionalMovement(
        debt: DebtRecord,
        accountIdForInitialCashMovement: String?,
        now: Instant
    ) = withContext(ioDispatcher) {
        database.withTransaction {
            debtDao.upsert(debt.toEntity())
            if (!accountIdForInitialCashMovement.isNullOrBlank()) {
                val movementType = when (debt.direction) {
                    DebtDirection.I_OWE -> TransactionType.DEBT_BORROW
                    DebtDirection.OWED_TO_ME -> TransactionType.DEBT_LEND
                }
                val movement = FinanceTransaction(
                    type = movementType,
                    amountPaisa = debt.principalPaisa,
                    accountId = accountIdForInitialCashMovement,
                    debtId = debt.id,
                    transactionDate = debt.issueDate,
                    note = "Initial principal: ${debt.personName}",
                    createdAt = now,
                    updatedAt = now
                )
                transactionDao.upsert(movement.toEntity())
            }
        }
    }

    override suspend fun recordDebtMovement(
        debtId: String,
        movementType: TransactionType,
        accountId: String,
        amountPaisa: Long,
        date: LocalDate,
        note: String,
        now: Instant
    ): FinanceTransaction = withContext(ioDispatcher) {
        require(
            movementType == TransactionType.DEBT_BORROW ||
                movementType == TransactionType.DEBT_LEND ||
                movementType == TransactionType.DEBT_REPAY_OUT ||
                movementType == TransactionType.DEBT_REPAY_IN
        ) { "Invalid debt movement type: $movementType" }
        require(amountPaisa > 0L) { "Debt movement amount must be positive." }

        database.withTransaction {
            val debt = debtDao.getById(debtId)?.toDomain() ?: error("Debt record not found.")
            val existingDebtTx = transactionDao.getForDebt(debtId).map { it.toDomain() }
            val currentPosition = FinanceCalculator.computeDebtPosition(debt, existingDebtTx)

            val updatedDebt = when (movementType) {
                TransactionType.DEBT_BORROW -> {
                    require(debt.direction == DebtDirection.I_OWE) {
                        "DEBT_BORROW applies only to 'I owe' liabilities."
                    }
                    debt.copy(
                        principalPaisa = Paisa.add(debt.principalPaisa, amountPaisa),
                        status = if (currentPosition.repaidPaisa > 0L) DebtStatus.PARTIALLY_SETTLED else DebtStatus.OPEN,
                        updatedAt = now
                    )
                }
                TransactionType.DEBT_LEND -> {
                    require(debt.direction == DebtDirection.OWED_TO_ME) {
                        "DEBT_LEND applies only to 'Owed to me' receivables."
                    }
                    debt.copy(
                        principalPaisa = Paisa.add(debt.principalPaisa, amountPaisa),
                        status = if (currentPosition.repaidPaisa > 0L) DebtStatus.PARTIALLY_SETTLED else DebtStatus.OPEN,
                        updatedAt = now
                    )
                }
                TransactionType.DEBT_REPAY_OUT -> {
                    require(debt.direction == DebtDirection.I_OWE) {
                        "DEBT_REPAY_OUT applies only to 'I owe' liabilities."
                    }
                    require(amountPaisa <= currentPosition.remainingPaisa) {
                        "Repayment exceeds remaining ${Paisa.formatPkr(currentPosition.remainingPaisa)}."
                    }
                    val remaining = Paisa.subtract(currentPosition.remainingPaisa, amountPaisa)
                    debt.copy(
                        status = if (remaining == 0L) DebtStatus.SETTLED else DebtStatus.PARTIALLY_SETTLED,
                        updatedAt = now
                    )
                }
                TransactionType.DEBT_REPAY_IN -> {
                    require(debt.direction == DebtDirection.OWED_TO_ME) {
                        "DEBT_REPAY_IN applies only to 'Owed to me' receivables."
                    }
                    require(amountPaisa <= currentPosition.remainingPaisa) {
                        "Collection exceeds remaining ${Paisa.formatPkr(currentPosition.remainingPaisa)}."
                    }
                    val remaining = Paisa.subtract(currentPosition.remainingPaisa, amountPaisa)
                    debt.copy(
                        status = if (remaining == 0L) DebtStatus.SETTLED else DebtStatus.PARTIALLY_SETTLED,
                        updatedAt = now
                    )
                }
                else -> error("Unreachable")
            }

            val tx = FinanceTransaction(
                type = movementType,
                amountPaisa = amountPaisa,
                accountId = accountId,
                debtId = debtId,
                transactionDate = date,
                note = note.trim().ifEmpty { "${movementType.label}: ${debt.personName}" },
                createdAt = now,
                updatedAt = now
            )
            debtDao.upsert(updatedDebt.toEntity())
            transactionDao.upsert(tx.toEntity())
            tx
        }
    }

    override suspend fun setDebtStatus(debtId: String, status: DebtStatus, now: Instant) =
        withContext(ioDispatcher) {
            database.withTransaction {
                val existing = debtDao.getById(debtId)?.toDomain() ?: return@withTransaction
                debtDao.upsert(existing.copy(status = status, updatedAt = now).toEntity())
            }
        }
}
