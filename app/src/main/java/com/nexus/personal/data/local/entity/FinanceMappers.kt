package com.nexus.personal.data.local.entity

import com.nexus.personal.domain.finance.CategoryBudget
import com.nexus.personal.domain.finance.DebtRecord
import com.nexus.personal.domain.finance.FinanceAccount
import com.nexus.personal.domain.finance.FinanceCategory
import com.nexus.personal.domain.finance.FinanceTransaction
import com.nexus.personal.domain.finance.SavingsGoal

fun FinanceAccountEntity.toDomain() = FinanceAccount(
    id, name, type, openingBalancePaisa, openingBalanceDate, isArchived, note, createdAt, updatedAt
)

fun FinanceAccount.toEntity() = FinanceAccountEntity(
    id, name, type, openingBalancePaisa, openingBalanceDate, isArchived, note, createdAt, updatedAt
)

fun FinanceCategoryEntity.toDomain() = FinanceCategory(id, name, type, isArchived, createdAt)

fun FinanceCategory.toEntity() = FinanceCategoryEntity(id, name, type, isArchived, createdAt)

fun DebtEntity.toDomain() = DebtRecord(
    id, direction, personName, principalPaisa, issueDate, dueDate, status, note, createdAt, updatedAt
)

fun DebtRecord.toEntity() = DebtEntity(
    id, direction, personName, principalPaisa, issueDate, dueDate, status, note, createdAt, updatedAt
)

fun FinanceTransactionEntity.toDomain() = FinanceTransaction(
    id = id,
    type = type,
    amountPaisa = amountPaisa,
    accountId = accountId,
    destinationAccountId = destinationAccountId,
    transferGroupId = transferGroupId,
    categoryId = categoryId,
    debtId = debtId,
    refundOfTransactionId = refundOfTransactionId,
    transactionDate = transactionDate,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun FinanceTransaction.toEntity() = FinanceTransactionEntity(
    id = id,
    type = type,
    amountPaisa = amountPaisa,
    accountId = accountId,
    destinationAccountId = destinationAccountId,
    transferGroupId = transferGroupId,
    categoryId = categoryId,
    debtId = debtId,
    refundOfTransactionId = refundOfTransactionId,
    transactionDate = transactionDate,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun CategoryBudgetEntity.toDomain() = CategoryBudget(
    id, categoryId, year, month, limitPaisa, createdAt, updatedAt
)

fun CategoryBudget.toEntity() = CategoryBudgetEntity(
    id, categoryId, year, month, limitPaisa, createdAt, updatedAt
)

fun SavingsGoalEntity.toDomain() = SavingsGoal(
    id, name, targetPaisa, targetDate, linkedAccountId, manualProgressPaisa, note, isArchived, createdAt, updatedAt
)

fun SavingsGoal.toEntity() = SavingsGoalEntity(
    id, name, targetPaisa, targetDate, linkedAccountId, manualProgressPaisa, note, isArchived, createdAt, updatedAt
)
