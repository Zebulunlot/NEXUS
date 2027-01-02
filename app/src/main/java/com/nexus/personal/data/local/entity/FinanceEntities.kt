package com.nexus.personal.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.nexus.personal.domain.finance.AccountType
import com.nexus.personal.domain.finance.CategoryType
import com.nexus.personal.domain.finance.DebtDirection
import com.nexus.personal.domain.finance.DebtStatus
import com.nexus.personal.domain.finance.TransactionType
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "finance_accounts",
    indices = [Index(value = ["is_archived"])]
)
data class FinanceAccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: AccountType,
    @ColumnInfo(name = "opening_balance_paisa") val openingBalancePaisa: Long,
    @ColumnInfo(name = "opening_balance_date") val openingBalanceDate: LocalDate,
    @ColumnInfo(name = "is_archived") val isArchived: Boolean,
    val note: String,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
    @ColumnInfo(name = "updated_at") val updatedAt: Instant
)

@Entity(
    tableName = "finance_categories",
    indices = [
        Index(value = ["type"]),
        Index(value = ["is_archived"])
    ]
)
data class FinanceCategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: CategoryType,
    @ColumnInfo(name = "is_archived") val isArchived: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Instant
)

@Entity(
    tableName = "debts",
    indices = [
        Index(value = ["direction"]),
        Index(value = ["status"])
    ]
)
data class DebtEntity(
    @PrimaryKey val id: String,
    val direction: DebtDirection,
    @ColumnInfo(name = "person_name") val personName: String,
    @ColumnInfo(name = "principal_paisa") val principalPaisa: Long,
    @ColumnInfo(name = "issue_date") val issueDate: LocalDate,
    @ColumnInfo(name = "due_date") val dueDate: LocalDate?,
    val status: DebtStatus,
    val note: String,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
    @ColumnInfo(name = "updated_at") val updatedAt: Instant
)

@Entity(
    tableName = "finance_transactions",
    foreignKeys = [
        ForeignKey(
            entity = FinanceAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["account_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = FinanceAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["destination_account_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = FinanceCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = DebtEntity::class,
            parentColumns = ["id"],
            childColumns = ["debt_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = FinanceTransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["refund_of_transaction_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["account_id"]),
        Index(value = ["destination_account_id"]),
        Index(value = ["category_id"]),
        Index(value = ["debt_id"]),
        Index(value = ["refund_of_transaction_id"]),
        Index(value = ["transaction_date"]),
        Index(value = ["type"])
    ]
)
data class FinanceTransactionEntity(
    @PrimaryKey val id: String,
    val type: TransactionType,
    @ColumnInfo(name = "amount_paisa") val amountPaisa: Long,
    @ColumnInfo(name = "account_id") val accountId: String,
    @ColumnInfo(name = "destination_account_id") val destinationAccountId: String?,
    @ColumnInfo(name = "transfer_group_id") val transferGroupId: String?,
    @ColumnInfo(name = "category_id") val categoryId: String?,
    @ColumnInfo(name = "debt_id") val debtId: String?,
    @ColumnInfo(name = "refund_of_transaction_id") val refundOfTransactionId: String?,
    @ColumnInfo(name = "transaction_date") val transactionDate: LocalDate,
    val note: String,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
    @ColumnInfo(name = "updated_at") val updatedAt: Instant
)

@Entity(
    tableName = "category_budgets",
    foreignKeys = [
        ForeignKey(
            entity = FinanceCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["category_id", "year", "month"], unique = true),
        Index(value = ["year", "month"])
    ]
)
data class CategoryBudgetEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    val year: Int,
    val month: Int,
    @ColumnInfo(name = "limit_paisa") val limitPaisa: Long,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
    @ColumnInfo(name = "updated_at") val updatedAt: Instant
)

@Entity(
    tableName = "savings_goals",
    foreignKeys = [
        ForeignKey(
            entity = FinanceAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["linked_account_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["linked_account_id"]),
        Index(value = ["is_archived"])
    ]
)
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "target_paisa") val targetPaisa: Long,
    @ColumnInfo(name = "target_date") val targetDate: LocalDate?,
    @ColumnInfo(name = "linked_account_id") val linkedAccountId: String?,
    @ColumnInfo(name = "manual_progress_paisa") val manualProgressPaisa: Long?,
    val note: String,
    @ColumnInfo(name = "is_archived") val isArchived: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
    @ColumnInfo(name = "updated_at") val updatedAt: Instant
)
