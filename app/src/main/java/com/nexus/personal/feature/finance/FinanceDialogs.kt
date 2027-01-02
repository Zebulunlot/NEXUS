package com.nexus.personal.feature.finance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nexus.personal.core.money.Paisa
import com.nexus.personal.domain.finance.AccountType
import com.nexus.personal.domain.finance.CategoryType
import com.nexus.personal.domain.finance.DebtDirection
import com.nexus.personal.domain.finance.DebtPosition
import com.nexus.personal.domain.finance.FinanceAccount
import com.nexus.personal.domain.finance.FinanceCategory
import com.nexus.personal.domain.finance.FinanceTransaction
import com.nexus.personal.domain.finance.SavingsGoal
import com.nexus.personal.domain.finance.TransactionType
import com.nexus.personal.ui.components.NexusPrimaryButton
import com.nexus.personal.ui.components.NexusTextActionButton
import com.nexus.personal.ui.theme.NexusBorder
import com.nexus.personal.ui.theme.NexusRadius
import com.nexus.personal.ui.theme.NexusSpacing
import com.nexus.personal.ui.theme.NexusTheme
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountEditorDialog(
    existing: FinanceAccount?,
    defaultDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (String, AccountType, String, String, String) -> Map<String, String>
) {
    val colors = NexusTheme.colors
    var name by rememberSaveable { mutableStateOf(existing?.name.orEmpty()) }
    var type by rememberSaveable { mutableStateOf(existing?.type ?: AccountType.BANK) }
    var opening by rememberSaveable { mutableStateOf(existing?.openingBalancePaisa?.let(Paisa::toInputString) ?: "0") }
    var date by rememberSaveable { mutableStateOf((existing?.openingBalanceDate ?: defaultDate).toString()) }
    var note by rememberSaveable { mutableStateOf(existing?.note.orEmpty()) }
    var errors by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }

    FinanceDialogShell(
        title = if (existing == null) "Add account" else "Edit account",
        confirmLabel = if (existing == null) "Add" else "Save",
        onDismiss = onDismiss,
        onConfirm = {
            val res = onSave(name, type, opening, date, note)
            if (res.isEmpty()) onDismiss() else errors = res
        }
    ) {
        FinanceField(name, { name = it }, "Account name", error = errors["name"])
        Text("Type", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AccountType.entries.forEach { t ->
                FinanceChip(t.label, type == t) { type = t }
            }
        }
        FinanceField(opening, { opening = it }, "Opening balance (PKR)", error = errors["openingBalance"], numeric = true)
        FinanceField(date, { date = it }, "Opening balance date (YYYY-MM-DD)", error = errors["date"])
        FinanceField(note, { note = it }, "Note (optional)", singleLine = false)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryEditorDialog(
    onDismiss: () -> Unit,
    onSave: (String, CategoryType) -> Map<String, String>
) {
    var name by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(CategoryType.EXPENSE) }
    var errors by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }

    FinanceDialogShell(
        title = "Add category",
        confirmLabel = "Add",
        onDismiss = onDismiss,
        onConfirm = {
            val res = onSave(name, type)
            if (res.isEmpty()) onDismiss() else errors = res
        }
    ) {
        FinanceField(name, { name = it }, "Category name", error = errors["name"])
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CategoryType.entries.forEach { t ->
                FinanceChip(t.label, type == t) { type = t }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorDialog(
    existing: FinanceTransaction?,
    accounts: List<FinanceAccount>,
    categories: List<FinanceCategory>,
    defaultDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (TransactionType, String?, String?, String, String, String) -> Map<String, String>
) {
    val colors = NexusTheme.colors
    var txType by rememberSaveable { mutableStateOf(existing?.type ?: TransactionType.EXPENSE) }
    var accountId by rememberSaveable { mutableStateOf(existing?.accountId ?: accounts.firstOrNull()?.id) }
    val matchingCategories = categories.filter {
        (txType == TransactionType.INCOME && it.type == CategoryType.INCOME) ||
            (txType == TransactionType.EXPENSE && it.type == CategoryType.EXPENSE)
    }
    var categoryId by rememberSaveable { mutableStateOf(existing?.categoryId ?: matchingCategories.firstOrNull()?.id) }
    var amount by rememberSaveable { mutableStateOf(existing?.amountPaisa?.let(Paisa::toInputString).orEmpty()) }
    var date by rememberSaveable { mutableStateOf((existing?.transactionDate ?: defaultDate).toString()) }
    var note by rememberSaveable { mutableStateOf(existing?.note.orEmpty()) }
    var errors by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }

    FinanceDialogShell(
        title = if (existing == null) "Record transaction" else "Edit transaction",
        confirmLabel = if (existing == null) "Save" else "Update",
        onDismiss = onDismiss,
        onConfirm = {
            val res = onSave(txType, accountId, categoryId, amount, date, note)
            if (res.isEmpty()) onDismiss() else errors = res
        }
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(TransactionType.EXPENSE, TransactionType.INCOME).forEach { t ->
                FinanceChip(t.label, txType == t) {
                    txType = t
                    categoryId = categories.firstOrNull {
                        (t == TransactionType.INCOME && it.type == CategoryType.INCOME) ||
                            (t == TransactionType.EXPENSE && it.type == CategoryType.EXPENSE)
                    }?.id
                }
            }
        }
        FinanceField(amount, { amount = it }, "Amount (PKR)", error = errors["amount"], numeric = true)
        FinanceField(date, { date = it }, "Date (YYYY-MM-DD)", error = errors["date"])
        Text("Account", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        if (accounts.isEmpty()) {
            Text("Add an account first.", style = MaterialTheme.typography.bodySmall, color = colors.warning)
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                accounts.forEach { acc -> FinanceChip(acc.name, accountId == acc.id) { accountId = acc.id } }
            }
        }
        errors["account"]?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = colors.destructive) }

        Text("Category", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        if (matchingCategories.isEmpty()) {
            Text("Add a ${txType.label.lowercase()} category first.", style = MaterialTheme.typography.bodySmall, color = colors.warning)
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                matchingCategories.forEach { cat -> FinanceChip(cat.name, categoryId == cat.id) { categoryId = cat.id } }
            }
        }
        errors["category"]?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = colors.destructive) }

        FinanceField(note, { note = it }, "Note (optional)", singleLine = false)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransferEditorDialog(
    accounts: List<FinanceAccount>,
    defaultDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (String?, String?, String, String, String) -> Map<String, String>
) {
    val colors = NexusTheme.colors
    var sourceId by rememberSaveable { mutableStateOf(accounts.firstOrNull()?.id) }
    var destId by rememberSaveable { mutableStateOf(accounts.getOrNull(1)?.id) }
    var amount by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(defaultDate.toString()) }
    var note by rememberSaveable { mutableStateOf("") }
    var errors by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }

    FinanceDialogShell(
        title = "Transfer between accounts",
        confirmLabel = "Transfer",
        onDismiss = onDismiss,
        onConfirm = {
            val res = onSave(sourceId, destId, amount, date, note)
            if (res.isEmpty()) onDismiss() else errors = res
        }
    ) {
        Text(
            "Internal transfers move funds between your accounts and are NOT counted as income or expense.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
        Text("From account", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            accounts.forEach { acc -> FinanceChip(acc.name, sourceId == acc.id) { sourceId = acc.id } }
        }
        errors["source"]?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = colors.destructive) }

        Text("To account", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            accounts.forEach { acc -> FinanceChip(acc.name, destId == acc.id) { destId = acc.id } }
        }
        errors["destination"]?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = colors.destructive) }

        FinanceField(amount, { amount = it }, "Amount (PKR)", error = errors["amount"], numeric = true)
        FinanceField(date, { date = it }, "Date (YYYY-MM-DD)", error = errors["date"])
        FinanceField(note, { note = it }, "Note (optional)", singleLine = false)
    }
}

@Composable
fun RefundDialog(
    originalExpense: FinanceTransaction,
    refundablePaisa: Long,
    defaultDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Map<String, String>
) {
    val colors = NexusTheme.colors
    var amount by rememberSaveable { mutableStateOf(Paisa.toInputString(refundablePaisa)) }
    var date by rememberSaveable { mutableStateOf(defaultDate.toString()) }
    var note by rememberSaveable { mutableStateOf("") }
    var errors by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }

    FinanceDialogShell(
        title = "Record refund",
        confirmLabel = "Record refund",
        onDismiss = onDismiss,
        onConfirm = {
            val res = onSave(amount, date, note)
            if (res.isEmpty()) onDismiss() else errors = res
        }
    ) {
        Text(
            "Max refundable: ${Paisa.formatPkr(refundablePaisa)}. Refunds reduce category spend and budget usage.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
        FinanceField(amount, { amount = it }, "Refund amount (PKR)", error = errors["amount"], numeric = true)
        FinanceField(date, { date = it }, "Date (YYYY-MM-DD)", error = errors["date"])
        FinanceField(note, { note = it }, "Note (optional)")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetEditorDialog(
    expenseCategories: List<FinanceCategory>,
    defaultMonth: YearMonth,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String) -> Map<String, String>
) {
    val colors = NexusTheme.colors
    var categoryId by rememberSaveable { mutableStateOf(expenseCategories.firstOrNull()?.id) }
    var year by rememberSaveable { mutableStateOf(defaultMonth.year.toString()) }
    var month by rememberSaveable { mutableStateOf(defaultMonth.monthValue.toString()) }
    var limit by rememberSaveable { mutableStateOf("") }
    var errors by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }

    FinanceDialogShell(
        title = "Set monthly budget",
        confirmLabel = "Save",
        onDismiss = onDismiss,
        onConfirm = {
            val res = onSave(categoryId, year, month, limit)
            if (res.isEmpty()) onDismiss() else errors = res
        }
    ) {
        Text("Expense category", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            expenseCategories.forEach { cat -> FinanceChip(cat.name, categoryId == cat.id) { categoryId = cat.id } }
        }
        errors["category"]?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = colors.destructive) }
        Row(horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)) {
            FinanceField(year, { year = it }, "Year", error = errors["year"], modifier = Modifier.weight(1f), numeric = true)
            FinanceField(month, { month = it }, "Month (1–12)", error = errors["month"], modifier = Modifier.weight(1f), numeric = true)
        }
        FinanceField(limit, { limit = it }, "Monthly limit (PKR)", error = errors["limit"], numeric = true)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavingsGoalEditorDialog(
    existing: SavingsGoal?,
    accounts: List<FinanceAccount>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String?, String, String) -> Map<String, String>
) {
    val colors = NexusTheme.colors
    var name by rememberSaveable { mutableStateOf(existing?.name.orEmpty()) }
    var target by rememberSaveable { mutableStateOf(existing?.targetPaisa?.let(Paisa::toInputString).orEmpty()) }
    var targetDate by rememberSaveable { mutableStateOf(existing?.targetDate?.toString().orEmpty()) }
    var linkedAccountId by rememberSaveable { mutableStateOf(existing?.linkedAccountId) }
    var manualProgress by rememberSaveable { mutableStateOf(existing?.manualProgressPaisa?.let(Paisa::toInputString).orEmpty()) }
    var note by rememberSaveable { mutableStateOf(existing?.note.orEmpty()) }
    var errors by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }

    FinanceDialogShell(
        title = if (existing == null) "New savings goal" else "Edit savings goal",
        confirmLabel = if (existing == null) "Add" else "Save",
        onDismiss = onDismiss,
        onConfirm = {
            val res = onSave(name, target, targetDate, linkedAccountId, manualProgress, note)
            if (res.isEmpty()) onDismiss() else errors = res
        }
    ) {
        FinanceField(name, { name = it }, "Goal name", error = errors["name"])
        FinanceField(target, { target = it }, "Target (PKR)", error = errors["target"], numeric = true)
        FinanceField(targetDate, { targetDate = it }, "Target date (optional, YYYY-MM-DD)", error = errors["targetDate"])
        Text("Link savings account (recommended)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FinanceChip("Manual tracking only", linkedAccountId == null) { linkedAccountId = null }
            accounts.forEach { acc -> FinanceChip(acc.name, linkedAccountId == acc.id) { linkedAccountId = acc.id } }
        }
        if (linkedAccountId == null) {
            Text(
                "Manual progress is goal tracking only — it is NOT a separate cash balance.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            FinanceField(manualProgress, { manualProgress = it }, "Tracked progress (PKR)", error = errors["manualProgress"], numeric = true)
        }
        FinanceField(note, { note = it }, "Note (optional)", singleLine = false)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebtEditorDialog(
    accounts: List<FinanceAccount>,
    defaultDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (DebtDirection, String, String, String, String, String, String?) -> Map<String, String>
) {
    val colors = NexusTheme.colors
    var direction by rememberSaveable { mutableStateOf(DebtDirection.I_OWE) }
    var person by rememberSaveable { mutableStateOf("") }
    var principal by rememberSaveable { mutableStateOf("") }
    var issueDate by rememberSaveable { mutableStateOf(defaultDate.toString()) }
    var dueDate by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var cashAccountId by rememberSaveable { mutableStateOf<String?>(null) }
    var errors by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }

    FinanceDialogShell(
        title = "Add debt / receivable",
        confirmLabel = "Save",
        onDismiss = onDismiss,
        onConfirm = {
            val res = onSave(direction, person, principal, issueDate, dueDate, note, cashAccountId)
            if (res.isEmpty()) onDismiss() else errors = res
        }
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DebtDirection.entries.forEach { d -> FinanceChip(d.label, direction == d) { direction = d } }
        }
        FinanceField(person, { person = it }, "Person / lender", error = errors["person"])
        FinanceField(principal, { principal = it }, "Principal (PKR)", error = errors["principal"], numeric = true)
        Row(horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)) {
            FinanceField(issueDate, { issueDate = it }, "Issue date", error = errors["issueDate"], modifier = Modifier.weight(1f))
            FinanceField(dueDate, { dueDate = it }, "Due (optional)", error = errors["dueDate"], modifier = Modifier.weight(1f))
        }
        Text("Optional initial cash movement", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FinanceChip("No account movement", cashAccountId == null) { cashAccountId = null }
            accounts.forEach { acc -> FinanceChip(acc.name, cashAccountId == acc.id) { cashAccountId = acc.id } }
        }
        FinanceField(note, { note = it }, "Note (optional)", singleLine = false)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebtMovementDialog(
    debtPosition: DebtPosition,
    accounts: List<FinanceAccount>,
    defaultDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (TransactionType, String?, String, String, String) -> Map<String, String>
) {
    val colors = NexusTheme.colors
    val options = when (debtPosition.debt.direction) {
        DebtDirection.I_OWE -> listOf(TransactionType.DEBT_REPAY_OUT, TransactionType.DEBT_BORROW)
        DebtDirection.OWED_TO_ME -> listOf(TransactionType.DEBT_REPAY_IN, TransactionType.DEBT_LEND)
    }
    var movementType by rememberSaveable { mutableStateOf(options.first()) }
    var accountId by rememberSaveable { mutableStateOf(accounts.firstOrNull()?.id) }
    var amount by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(defaultDate.toString()) }
    var note by rememberSaveable { mutableStateOf("") }
    var errors by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }

    FinanceDialogShell(
        title = "Debt movement · ${debtPosition.debt.personName}",
        confirmLabel = "Record",
        onDismiss = onDismiss,
        onConfirm = {
            val res = onSave(movementType, accountId, amount, date, note)
            if (res.isEmpty()) onDismiss() else errors = res
        }
    ) {
        Text(
            "Remaining: ${Paisa.formatPkr(debtPosition.remainingPaisa)}. Debt movements stay separate from normal income/expense.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { t -> FinanceChip(t.label, movementType == t) { movementType = t } }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            accounts.forEach { acc -> FinanceChip(acc.name, accountId == acc.id) { accountId = acc.id } }
        }
        errors["account"]?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = colors.destructive) }
        FinanceField(amount, { amount = it }, "Amount (PKR)", error = errors["amount"], numeric = true)
        FinanceField(date, { date = it }, "Date (YYYY-MM-DD)", error = errors["date"])
        FinanceField(note, { note = it }, "Note (optional)")
    }
}

@Composable
private fun FinanceDialogShell(
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = NexusTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(NexusRadius.lg),
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(NexusSpacing.sm)
            ) { content() }
        },
        confirmButton = { NexusPrimaryButton(text = confirmLabel, onClick = onConfirm) },
        dismissButton = { NexusTextActionButton(text = "Cancel", onClick = onDismiss) }
    )
}

@Composable
internal fun FinanceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = NexusTheme.colors
    Row(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(NexusRadius.pill))
            .background(if (selected) colors.accentSubtle else colors.surfaceSubtle)
            .border(
                width = NexusBorder.hairline,
                color = if (selected) colors.accentBorder else colors.hairline,
                shape = RoundedCornerShape(NexusRadius.pill)
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = NexusSpacing.sm, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.accent else colors.textSecondary
        )
    }
}

@Composable
private fun FinanceField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    singleLine: Boolean = true,
    numeric: Boolean = false
) {
    val colors = NexusTheme.colors
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
            isError = error != null,
            singleLine = singleLine,
            keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(NexusRadius.sm),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.hairlineStrong,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                focusedLabelColor = colors.accent,
                unfocusedLabelColor = colors.textSecondary,
                errorBorderColor = colors.destructive,
                errorLabelColor = colors.destructive
            )
        )
        if (error != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(error, style = MaterialTheme.typography.labelSmall, color = colors.destructive)
        }
    }
}
