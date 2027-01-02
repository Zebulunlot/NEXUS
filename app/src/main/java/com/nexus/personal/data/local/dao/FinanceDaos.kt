package com.nexus.personal.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.nexus.personal.data.local.entity.CategoryBudgetEntity
import com.nexus.personal.data.local.entity.DebtEntity
import com.nexus.personal.data.local.entity.FinanceAccountEntity
import com.nexus.personal.data.local.entity.FinanceCategoryEntity
import com.nexus.personal.data.local.entity.FinanceTransactionEntity
import com.nexus.personal.data.local.entity.SavingsGoalEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface FinanceAccountDao {
    @Query("SELECT * FROM finance_accounts ORDER BY is_archived ASC, name ASC")
    fun observeAll(): Flow<List<FinanceAccountEntity>>

    @Query("SELECT * FROM finance_accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FinanceAccountEntity?

    @Upsert
    suspend fun upsert(account: FinanceAccountEntity)

    @Query("UPDATE finance_accounts SET is_archived = :archived, updated_at = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean, updatedAt: Instant)
}

@Dao
interface FinanceCategoryDao {
    @Query("SELECT * FROM finance_categories ORDER BY is_archived ASC, type ASC, name ASC")
    fun observeAll(): Flow<List<FinanceCategoryEntity>>

    @Query("SELECT * FROM finance_categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FinanceCategoryEntity?

    @Upsert
    suspend fun upsert(category: FinanceCategoryEntity)

    @Query("UPDATE finance_categories SET is_archived = :archived WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean)
}

@Dao
interface FinanceTransactionDao {
    @Query("SELECT * FROM finance_transactions ORDER BY transaction_date DESC, created_at DESC")
    fun observeAll(): Flow<List<FinanceTransactionEntity>>

    @Query("SELECT * FROM finance_transactions")
    suspend fun getAll(): List<FinanceTransactionEntity>

    @Query("SELECT * FROM finance_transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FinanceTransactionEntity?

    @Query("SELECT * FROM finance_transactions WHERE refund_of_transaction_id = :expenseId")
    suspend fun getRefundsFor(expenseId: String): List<FinanceTransactionEntity>

    @Query("SELECT * FROM finance_transactions WHERE debt_id = :debtId ORDER BY transaction_date DESC, created_at DESC")
    suspend fun getForDebt(debtId: String): List<FinanceTransactionEntity>

    @Upsert
    suspend fun upsert(transaction: FinanceTransactionEntity)

    @Query("DELETE FROM finance_transactions WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CategoryBudgetDao {
    @Query("SELECT * FROM category_budgets ORDER BY year DESC, month DESC")
    fun observeAll(): Flow<List<CategoryBudgetEntity>>

    @Query("SELECT * FROM category_budgets WHERE category_id = :categoryId AND year = :year AND month = :month LIMIT 1")
    suspend fun getForCategoryMonth(categoryId: String, year: Int, month: Int): CategoryBudgetEntity?

    @Upsert
    suspend fun upsert(budget: CategoryBudgetEntity)

    @Query("DELETE FROM category_budgets WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals ORDER BY is_archived ASC, created_at DESC")
    fun observeAll(): Flow<List<SavingsGoalEntity>>

    @Upsert
    suspend fun upsert(goal: SavingsGoalEntity)

    @Query("UPDATE savings_goals SET is_archived = :archived, updated_at = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean, updatedAt: Instant)
}

@Dao
interface DebtDao {
    @Query("SELECT * FROM debts ORDER BY status ASC, issue_date DESC")
    fun observeAll(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DebtEntity?

    @Upsert
    suspend fun upsert(debt: DebtEntity)
}
