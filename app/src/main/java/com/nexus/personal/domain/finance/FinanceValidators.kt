package com.nexus.personal.domain.finance

import com.nexus.personal.core.money.Paisa
import com.nexus.personal.domain.planning.ValidationResult
import java.time.LocalDate
import java.time.format.DateTimeParseException

data class ValidatedAccountInput(
    val name: String,
    val type: AccountType,
    val openingBalancePaisa: Long,
    val openingBalanceDate: LocalDate,
    val note: String
)

data class ValidatedTransactionInput(
    val amountPaisa: Long,
    val date: LocalDate,
    val note: String
)

data class ValidatedTransferInput(
    val sourceAccountId: String,
    val destinationAccountId: String,
    val amountPaisa: Long,
    val date: LocalDate,
    val note: String
)

data class ValidatedDebtInput(
    val direction: DebtDirection,
    val personName: String,
    val principalPaisa: Long,
    val issueDate: LocalDate,
    val dueDate: LocalDate?,
    val note: String
)

data class ValidatedBudgetInput(
    val categoryId: String,
    val year: Int,
    val month: Int,
    val limitPaisa: Long
)

data class ValidatedSavingsGoalInput(
    val name: String,
    val targetPaisa: Long,
    val targetDate: LocalDate?,
    val linkedAccountId: String?,
    val manualProgressPaisa: Long?,
    val note: String
)

object FinanceValidators {

    fun validateAccount(
        name: String,
        type: AccountType,
        openingBalanceText: String,
        openingDateText: String,
        note: String
    ): ValidationResult<ValidatedAccountInput> {
        val errors = linkedMapOf<String, String>()
        val cleanName = name.trim()
        if (cleanName.isEmpty()) errors["name"] = "Account name is required."

        val openingPaisa = Paisa.parsePkr(openingBalanceText.ifBlank { "0" }, allowNegative = true)
        if (openingPaisa == null) errors["openingBalance"] = "Enter a valid PKR amount (max 2 decimals)."

        val date = parseDate(openingDateText)
        if (date == null) errors["date"] = "Use YYYY-MM-DD format."

        return if (errors.isNotEmpty() || openingPaisa == null || date == null) {
            ValidationResult.Invalid(errors)
        } else {
            ValidationResult.Valid(ValidatedAccountInput(cleanName, type, openingPaisa, date, note.trim()))
        }
    }

    fun validateAmountDate(
        amountText: String,
        dateText: String,
        note: String,
        maxPaisa: Long? = null
    ): ValidationResult<ValidatedTransactionInput> {
        val errors = linkedMapOf<String, String>()
        val amount = Paisa.parsePkr(amountText, allowNegative = false)
        if (amount == null || amount <= 0L) {
            errors["amount"] = "Enter a positive PKR amount (max 2 decimals)."
        } else if (maxPaisa != null && amount > maxPaisa) {
            errors["amount"] = "Cannot exceed ${Paisa.formatPkr(maxPaisa)}."
        }

        val date = parseDate(dateText)
        if (date == null) errors["date"] = "Use YYYY-MM-DD format."

        return if (errors.isNotEmpty() || amount == null || date == null) {
            ValidationResult.Invalid(errors)
        } else {
            ValidationResult.Valid(ValidatedTransactionInput(amount, date, note.trim()))
        }
    }

    fun validateTransfer(
        sourceAccountId: String?,
        destinationAccountId: String?,
        amountText: String,
        dateText: String,
        note: String
    ): ValidationResult<ValidatedTransferInput> {
        val errors = linkedMapOf<String, String>()
        if (sourceAccountId.isNullOrBlank()) errors["source"] = "Select a source account."
        if (destinationAccountId.isNullOrBlank()) errors["destination"] = "Select a destination account."
        if (!sourceAccountId.isNullOrBlank() && sourceAccountId == destinationAccountId) {
            errors["destination"] = "Destination must differ from source account."
        }

        val amount = Paisa.parsePkr(amountText, allowNegative = false)
        if (amount == null || amount <= 0L) errors["amount"] = "Enter a positive PKR amount."

        val date = parseDate(dateText)
        if (date == null) errors["date"] = "Use YYYY-MM-DD format."

        return if (errors.isNotEmpty() || sourceAccountId == null || destinationAccountId == null || amount == null || date == null) {
            ValidationResult.Invalid(errors)
        } else {
            ValidationResult.Valid(ValidatedTransferInput(sourceAccountId, destinationAccountId, amount, date, note.trim()))
        }
    }

    fun validateDebt(
        direction: DebtDirection,
        personName: String,
        principalText: String,
        issueDateText: String,
        dueDateText: String,
        note: String
    ): ValidationResult<ValidatedDebtInput> {
        val errors = linkedMapOf<String, String>()
        val cleanPerson = personName.trim()
        if (cleanPerson.isEmpty()) errors["person"] = "Person or lender name is required."

        val principal = Paisa.parsePkr(principalText, allowNegative = false)
        if (principal == null || principal <= 0L) errors["principal"] = "Enter a positive PKR amount."

        val issueDate = parseDate(issueDateText)
        if (issueDate == null) errors["issueDate"] = "Use YYYY-MM-DD format."

        val dueRaw = dueDateText.trim()
        val dueDate = if (dueRaw.isEmpty()) null else parseDate(dueRaw).also {
            if (it == null) errors["dueDate"] = "Use YYYY-MM-DD format."
        }
        if (issueDate != null && dueDate != null && dueDate.isBefore(issueDate)) {
            errors["dueDate"] = "Due date cannot be before issue date."
        }

        return if (errors.isNotEmpty() || principal == null || issueDate == null) {
            ValidationResult.Invalid(errors)
        } else {
            ValidationResult.Valid(ValidatedDebtInput(direction, cleanPerson, principal, issueDate, dueDate, note.trim()))
        }
    }

    fun validateBudget(
        categoryId: String?,
        yearText: String,
        monthText: String,
        limitText: String
    ): ValidationResult<ValidatedBudgetInput> {
        val errors = linkedMapOf<String, String>()
        if (categoryId.isNullOrBlank()) errors["category"] = "Select an expense category."

        val year = yearText.trim().toIntOrNull()
        if (year == null || year !in 2000..2100) errors["year"] = "Enter a valid year."

        val month = monthText.trim().toIntOrNull()
        if (month == null || month !in 1..12) errors["month"] = "Month must be 1 to 12."

        val limit = Paisa.parsePkr(limitText, allowNegative = false)
        if (limit == null || limit <= 0L) errors["limit"] = "Enter a positive budget limit."

        return if (errors.isNotEmpty() || categoryId == null || year == null || month == null || limit == null) {
            ValidationResult.Invalid(errors)
        } else {
            ValidationResult.Valid(ValidatedBudgetInput(categoryId, year, month, limit))
        }
    }

    fun validateSavingsGoal(
        name: String,
        targetText: String,
        targetDateText: String,
        linkedAccountId: String?,
        manualProgressText: String,
        note: String
    ): ValidationResult<ValidatedSavingsGoalInput> {
        val errors = linkedMapOf<String, String>()
        val cleanName = name.trim()
        if (cleanName.isEmpty()) errors["name"] = "Savings goal name is required."

        val target = Paisa.parsePkr(targetText, allowNegative = false)
        if (target == null || target <= 0L) errors["target"] = "Enter a positive target amount."

        val targetDateRaw = targetDateText.trim()
        val targetDate = if (targetDateRaw.isEmpty()) null else parseDate(targetDateRaw).also {
            if (it == null) errors["targetDate"] = "Use YYYY-MM-DD format."
        }

        val manualProgress = if (linkedAccountId != null || manualProgressText.isBlank()) {
            null
        } else {
            Paisa.parsePkr(manualProgressText, allowNegative = false).also {
                if (it == null) errors["manualProgress"] = "Enter a valid PKR amount."
            }
        }

        return if (errors.isNotEmpty() || target == null) {
            ValidationResult.Invalid(errors)
        } else {
            ValidationResult.Valid(
                ValidatedSavingsGoalInput(
                    name = cleanName,
                    targetPaisa = target,
                    targetDate = targetDate,
                    linkedAccountId = linkedAccountId,
                    manualProgressPaisa = manualProgress,
                    note = note.trim()
                )
            )
        }
    }

    private fun parseDate(raw: String): LocalDate? = try {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) null else LocalDate.parse(trimmed)
    } catch (_: DateTimeParseException) {
        null
    }
}
