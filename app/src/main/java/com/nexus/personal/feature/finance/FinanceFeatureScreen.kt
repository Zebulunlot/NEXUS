package com.nexus.personal.feature.finance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.nexus.personal.core.money.Paisa
import com.nexus.personal.domain.finance.DebtPosition
import com.nexus.personal.domain.finance.FinanceAccount
import com.nexus.personal.domain.finance.FinanceCalculator
import com.nexus.personal.domain.finance.FinanceTransaction
import com.nexus.personal.domain.finance.SavingsGoal
import com.nexus.personal.domain.finance.TransactionType
import com.nexus.personal.ui.components.NexusBreakdownSegment
import com.nexus.personal.ui.components.NexusCategoryMarker
import com.nexus.personal.ui.components.NexusChartContainer
import com.nexus.personal.ui.components.NexusConfirmationDialog
import com.nexus.personal.ui.components.NexusEmptyState
import com.nexus.personal.ui.components.NexusHairlineDivider
import com.nexus.personal.ui.components.NexusIcons
import com.nexus.personal.ui.components.NexusLinearProgress
import com.nexus.personal.ui.components.NexusListRow
import com.nexus.personal.ui.components.NexusMetricDisplay
import com.nexus.personal.ui.components.NexusPrimaryButton
import com.nexus.personal.ui.components.NexusSecondaryButton
import com.nexus.personal.ui.components.NexusSectionHeader
import com.nexus.personal.ui.components.NexusTextActionButton
import com.nexus.personal.ui.components.NexusTopBar
import com.nexus.personal.ui.theme.NexusBorder
import com.nexus.personal.ui.theme.NexusRadius
import com.nexus.personal.ui.theme.NexusSpacing
import com.nexus.personal.ui.theme.NexusTextStyles
import com.nexus.personal.ui.theme.NexusTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinanceFeatureScreen(
    controller: FinanceController,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by controller.uiState.collectAsState()
    val colors = NexusTheme.colors

    var showAccountDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<FinanceAccount?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showTxDialog by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<FinanceTransaction?>(null) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var refundTarget by remember { mutableStateOf<FinanceTransaction?>(null) }
    var deleteTxConfirm by remember { mutableStateOf<FinanceTransaction?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showSavingsDialog by remember { mutableStateOf(false) }
    var editingSavings by remember { mutableStateOf<SavingsGoal?>(null) }
    var showDebtDialog by remember { mutableStateOf(false) }
    var movementDebt by remember { mutableStateOf<DebtPosition?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        NexusTopBar(
            title = "Finance",
            subtitle = "PKR · Exact integer paisa ledger",
            onSettingsClick = onOpenSettings
        )

        state.feedbackMessage?.let { msg ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.accentSubtle)
                    .padding(horizontal = NexusSpacing.screenHorizontal, vertical = NexusSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(msg, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                NexusTextActionButton("Dismiss", onClick = controller::clearFeedback)
            }
            NexusHairlineDivider()
        }

        // Period selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NexusSpacing.screenHorizontal, vertical = NexusSpacing.xxs),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NexusTextActionButton("← Prev", onClick = { controller.shiftMonth(-1) })
            Text(
                text = "${state.selectedMonth.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${state.selectedMonth.year}",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary
            )
            NexusTextActionButton("Next →", onClick = { controller.shiftMonth(1) })
        }

        // Section selector strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = NexusSpacing.screenHorizontal, vertical = NexusSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)
        ) {
            FinanceSection.entries.forEach { section ->
                FinanceChip(section.label, state.selectedSection == section) {
                    controller.setSection(section)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = NexusSpacing.screenHorizontal,
                end = NexusSpacing.screenHorizontal,
                top = NexusSpacing.sm,
                bottom = NexusSpacing.xl
            ),
            verticalArrangement = Arrangement.spacedBy(NexusSpacing.lg)
        ) {
            when (state.selectedSection) {
                FinanceSection.OVERVIEW -> {
                    val cf = state.cashFlow
                    val nw = state.netWorth

                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(NexusSpacing.xs)
                        ) {
                            NexusPrimaryButton(
                                text = "Add entry",
                                onClick = { editingTx = null; showTxDialog = true },
                                enabled = state.activeAccounts.isNotEmpty()
                            )
                            NexusSecondaryButton(
                                text = "Transfer",
                                onClick = { showTransferDialog = true },
                                enabled = state.activeAccounts.size >= 2
                            )
                            NexusSecondaryButton(
                                text = "Account",
                                onClick = { editingAccount = null; showAccountDialog = true }
                            )
                        }
                    }

                    if (state.accounts.isEmpty()) {
                        item {
                            NexusEmptyState(
                                icon = NexusIcons.Finance,
                                title = "Start by adding an account",
                                description = "Enter your cash, bank, or wallet opening balance in PKR. Opening balances start tracked history — no past transactions are invented.",
                                actionLabel = "Add first account",
                                onActionClick = { editingAccount = null; showAccountDialog = true }
                            )
                        }
                    } else if (cf != null) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(NexusRadius.md))
                                    .background(colors.surface)
                                    .border(NexusBorder.hairline, colors.hairline, RoundedCornerShape(NexusRadius.md))
                                    .padding(NexusSpacing.md)
                            ) {
                                NexusMetricDisplay(
                                    label = "Net cash flow (income − net expense)",
                                    value = Paisa.formatPkr(cf.netCashFlowPaisa, showPlusSign = true),
                                    caption = "Excludes internal transfers and debt principal movements.",
                                    valueColor = if (cf.netCashFlowPaisa >= 0L) colors.positive else colors.destructive,
                                    large = true
                                )
                                Spacer(modifier = Modifier.height(NexusSpacing.md))
                                NexusHairlineDivider()
                                Spacer(modifier = Modifier.height(NexusSpacing.md))
                                Row(horizontalArrangement = Arrangement.spacedBy(NexusSpacing.md)) {
                                    NexusMetricDisplay(
                                        label = "Income",
                                        value = Paisa.formatPkr(cf.incomePaisa),
                                        valueColor = colors.positive,
                                        modifier = Modifier.weight(1f)
                                    )
                                    NexusMetricDisplay(
                                        label = "Net expenses",
                                        value = Paisa.formatPkr(cf.netExpensePaisa),
                                        valueColor = colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (cf.transferVolumePaisa > 0L || cf.debtInflowPaisa > 0L || cf.debtOutflowPaisa > 0L || cf.refundsPaisa > 0L) {
                            item {
                                val maxVal = maxOf(
                                    cf.incomePaisa, cf.netExpensePaisa, cf.transferVolumePaisa,
                                    cf.debtInflowPaisa, cf.debtOutflowPaisa, 1L
                                )
                                NexusChartContainer(
                                    title = "Separated cash movements",
                                    subtitle = state.selectedMonth.toString(),
                                    segments = listOf(
                                        NexusBreakdownSegment("Income", Paisa.formatPkr(cf.incomePaisa), FinanceCalculator.progressBasisPoints(cf.incomePaisa, maxVal) / 10_000f, colors.positive),
                                        NexusBreakdownSegment("Net expense", Paisa.formatPkr(cf.netExpensePaisa), FinanceCalculator.progressBasisPoints(cf.netExpensePaisa, maxVal) / 10_000f, colors.destructive),
                                        NexusBreakdownSegment("Transfers (excluded)", Paisa.formatPkr(cf.transferVolumePaisa), FinanceCalculator.progressBasisPoints(cf.transferVolumePaisa, maxVal) / 10_000f, colors.transfer),
                                        NexusBreakdownSegment("Debt inflow/outflow", "${Paisa.formatPkr(cf.debtInflowPaisa)} / ${Paisa.formatPkr(cf.debtOutflowPaisa)}", FinanceCalculator.progressBasisPoints(maxOf(cf.debtInflowPaisa, cf.debtOutflowPaisa), maxVal) / 10_000f, colors.debt)
                                    ),
                                    footnote = "Refunds applied in period: ${Paisa.formatPkr(cf.refundsPaisa)}."
                                )
                            }
                        }

                        if (nw != null) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(NexusRadius.md))
                                        .background(colors.surface)
                                        .border(NexusBorder.hairline, colors.hairline, RoundedCornerShape(NexusRadius.md))
                                        .padding(NexusSpacing.md)
                                ) {
                                    NexusSectionHeader(title = "Estimated net worth")
                                    Spacer(modifier = Modifier.height(NexusSpacing.xs))
                                    Text(
                                        text = Paisa.formatPkr(nw.netWorthPaisa),
                                        style = NexusTextStyles.metricMedium,
                                        color = colors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Assets (${Paisa.formatPkr(nw.accountsTotalPaisa)} accounts + ${Paisa.formatPkr(nw.receivablesPaisa)} owed to you) − Liabilities (${Paisa.formatPkr(nw.liabilitiesPaisa)}). Estimate from manually entered records only.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textTertiary
                                    )
                                }
                            }
                        }
                    }

                    if (state.categorySpend.isNotEmpty()) {
                        item {
                            val maxCat = state.categorySpend.maxOf { it.spentPaisa }.coerceAtLeast(1L)
                            NexusChartContainer(
                                title = "Category spend",
                                subtitle = state.selectedMonth.toString(),
                                segments = state.categorySpend.map {
                                    NexusBreakdownSegment(
                                        label = it.category.name,
                                        formattedValue = Paisa.formatPkr(it.spentPaisa),
                                        ratio = FinanceCalculator.progressBasisPoints(it.spentPaisa, maxCat) / 10_000f,
                                        color = colors.accent
                                    )
                                }
                            )
                        }
                    }
                }

                FinanceSection.LEDGER -> {
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(NexusSpacing.xs)
                        ) {
                            NexusPrimaryButton(
                                text = "Add income/expense",
                                onClick = { editingTx = null; showTxDialog = true },
                                enabled = state.activeAccounts.isNotEmpty()
                            )
                            NexusSecondaryButton(
                                text = "Transfer",
                                onClick = { showTransferDialog = true },
                                enabled = state.activeAccounts.size >= 2
                            )
                        }
                    }

                    // Category filter
                    if (state.categories.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FinanceChip("All categories", state.selectedCategoryFilterId == null) {
                                    controller.setCategoryFilter(null)
                                }
                                state.categories.forEach { cat ->
                                    FinanceChip(cat.name, state.selectedCategoryFilterId == cat.id) {
                                        controller.setCategoryFilter(cat.id)
                                    }
                                }
                            }
                        }
                    }

                    if (state.filteredTransactions.isEmpty()) {
                        item {
                            NexusEmptyState(
                                icon = NexusIcons.Finance,
                                title = "No entries in this period",
                                description = "Add income, expense, or transfer entries for this month."
                            )
                        }
                    } else {
                        item {
                            val accountNames = state.accounts.associate { it.id to it.name }
                            val catNames = state.categories.associate { it.id to it.name }
                            Column {
                                NexusHairlineDivider()
                                state.filteredTransactions.forEach { tx ->
                                    val color = when (tx.type) {
                                        TransactionType.INCOME, TransactionType.REFUND -> colors.positive
                                        TransactionType.EXPENSE -> colors.textPrimary
                                        TransactionType.TRANSFER -> colors.transfer
                                        else -> colors.debt
                                    }
                                    val sign = when (tx.type) {
                                        TransactionType.INCOME, TransactionType.REFUND,
                                        TransactionType.DEBT_BORROW, TransactionType.DEBT_REPAY_IN -> "+"
                                        TransactionType.EXPENSE, TransactionType.DEBT_LEND,
                                        TransactionType.DEBT_REPAY_OUT -> "−"
                                        TransactionType.TRANSFER -> ""
                                    }
                                    val accountLabel = if (tx.type == TransactionType.TRANSFER) {
                                        "${accountNames[tx.accountId].orEmpty()} → ${accountNames[tx.destinationAccountId].orEmpty()}"
                                    } else {
                                        accountNames[tx.accountId].orEmpty()
                                    }
                                    val subtitle = listOfNotNull(
                                        tx.transactionDate.toString(),
                                        tx.type.label,
                                        catNames[tx.categoryId],
                                        accountLabel.ifBlank { null },
                                        tx.note.ifBlank { null }
                                    ).joinToString(" · ")

                                    Column {
                                        NexusListRow(
                                            title = tx.note.ifBlank { catNames[tx.categoryId] ?: tx.type.label },
                                            subtitle = subtitle,
                                            leading = { NexusCategoryMarker(color = color) },
                                            trailing = {
                                                Text(
                                                    text = "$sign${Paisa.formatPkr(tx.amountPaisa)}",
                                                    style = NexusTextStyles.amount,
                                                    color = color
                                                )
                                            },
                                            showDivider = false,
                                            onClick = if (tx.type == TransactionType.INCOME || tx.type == TransactionType.EXPENSE) {
                                                { editingTx = tx; showTxDialog = true }
                                            } else null
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)) {
                                            if (tx.type == TransactionType.EXPENSE) {
                                                val refundable = FinanceCalculator.computeRefundablePaisa(tx, state.transactions)
                                                if (refundable > 0L) {
                                                    NexusTextActionButton("Refund", onClick = { refundTarget = tx })
                                                }
                                            }
                                            NexusTextActionButton("Delete", onClick = { deleteTxConfirm = tx })
                                        }
                                        NexusHairlineDivider()
                                    }
                                }
                            }
                        }
                    }
                }

                FinanceSection.ACCOUNTS -> {
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)) {
                            NexusPrimaryButton("Add account", onClick = { editingAccount = null; showAccountDialog = true })
                            NexusSecondaryButton("Add category", onClick = { showCategoryDialog = true })
                        }
                    }
                    item {
                        Column {
                            NexusSectionHeader("Accounts (reconciled from ledger)")
                            NexusHairlineDivider()
                            state.accountBalances.forEach { ab ->
                                NexusListRow(
                                    title = ab.account.name + if (ab.account.isArchived) " (archived)" else "",
                                    subtitle = "${ab.account.type.label} · Opening ${Paisa.formatPkr(ab.account.openingBalancePaisa)}",
                                    trailing = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = Paisa.formatPkr(ab.balancePaisa),
                                                style = NexusTextStyles.amount,
                                                color = if (ab.balancePaisa >= 0L) colors.textPrimary else colors.destructive
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            NexusTextActionButton(
                                                text = if (ab.account.isArchived) "Restore" else "Archive",
                                                onClick = { controller.setAccountArchived(ab.account.id, !ab.account.isArchived) }
                                            )
                                        }
                                    },
                                    onClick = { editingAccount = ab.account; showAccountDialog = true }
                                )
                            }
                        }
                    }
                    if (state.categories.isNotEmpty()) {
                        item {
                            Column {
                                NexusSectionHeader("Categories")
                                NexusHairlineDivider()
                                state.categories.forEach { cat ->
                                    NexusListRow(
                                        title = cat.name + if (cat.isArchived) " (archived)" else "",
                                        subtitle = cat.type.label,
                                        trailing = {
                                            NexusTextActionButton(
                                                text = if (cat.isArchived) "Restore" else "Archive",
                                                onClick = { controller.setCategoryArchived(cat.id, !cat.isArchived) }
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                FinanceSection.BUDGETS -> {
                    item {
                        NexusPrimaryButton(
                            text = "Set monthly budget",
                            onClick = { showBudgetDialog = true },
                            enabled = state.activeExpenseCategories.isNotEmpty()
                        )
                    }
                    if (state.budgetStatuses.isEmpty()) {
                        item {
                            NexusEmptyState(
                                icon = NexusIcons.Finance,
                                title = "No budgets for this month",
                                description = "Set a monthly PKR limit per expense category. Transfers and debt principal are automatically excluded."
                            )
                        }
                    } else {
                        item {
                            Column {
                                NexusHairlineDivider()
                                state.budgetStatuses.forEach { status ->
                                    val bp = FinanceCalculator.progressBasisPoints(status.spentPaisa, status.budget.limitPaisa)
                                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = NexusSpacing.sm)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(status.category.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                            Text(
                                                text = if (status.isOverBudget) "Over budget" else "Remaining ${Paisa.formatPkr(status.remainingPaisa)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (status.isOverBudget) colors.destructive else colors.positive
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        NexusLinearProgress(
                                            progress = bp / 10_000f,
                                            barColor = if (status.isOverBudget) colors.destructive else colors.accent,
                                            description = "${status.category.name} spent ${Paisa.formatPkr(status.spentPaisa)} of ${Paisa.formatPkr(status.budget.limitPaisa)}"
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${Paisa.formatPkr(status.spentPaisa)} spent of ${Paisa.formatPkr(status.budget.limitPaisa)}",
                                            style = NexusTextStyles.amountSmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    NexusHairlineDivider()
                                }
                            }
                        }
                    }
                }

                FinanceSection.SAVINGS -> {
                    item {
                        NexusPrimaryButton("Add savings goal", onClick = { editingSavings = null; showSavingsDialog = true })
                    }
                    if (state.savingsProgress.isEmpty()) {
                        item {
                            NexusEmptyState(
                                icon = NexusIcons.Finance,
                                title = "No savings goals yet",
                                description = "Link a savings account so progress derives from its real balance, or use manual goal tracking (clearly labeled as not a separate cash balance)."
                            )
                        }
                    } else {
                        item {
                            Column {
                                NexusHairlineDivider()
                                state.savingsProgress.forEach { sp ->
                                    val bp = FinanceCalculator.progressBasisPoints(sp.currentPaisa, sp.goal.targetPaisa)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(role = Role.Button) { editingSavings = sp.goal; showSavingsDialog = true }
                                            .padding(vertical = NexusSpacing.sm)
                                    ) {
                                        Text(sp.goal.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                        Text(
                                            text = if (sp.derivedFromAccount) {
                                                "Linked account: ${sp.linkedAccountName}"
                                            } else {
                                                "Goal tracking only — not a separate cash balance"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textTertiary
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        NexusLinearProgress(progress = bp / 10_000f, description = sp.goal.name)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${Paisa.formatPkr(sp.currentPaisa)} / ${Paisa.formatPkr(sp.goal.targetPaisa)}",
                                            style = NexusTextStyles.amountSmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    NexusHairlineDivider()
                                }
                            }
                        }
                    }
                }

                FinanceSection.DEBTS -> {
                    item {
                        NexusPrimaryButton("Add debt / receivable", onClick = { showDebtDialog = true })
                    }
                    if (state.debtPositions.isEmpty()) {
                        item {
                            NexusEmptyState(
                                icon = NexusIcons.Finance,
                                title = "No debts or receivables",
                                description = "Track 'I owe' liabilities and 'Owed to me' receivables separately from normal income and expenses."
                            )
                        }
                    } else {
                        item {
                            Column {
                                NexusHairlineDivider()
                                state.debtPositions.forEach { dp ->
                                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = NexusSpacing.sm)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(dp.debt.personName, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                            NexusCategoryMarker(
                                                color = colors.debt,
                                                label = "${dp.debt.direction.label} · ${dp.debt.status.label}"
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Remaining: ${Paisa.formatPkr(dp.remainingPaisa)} of ${Paisa.formatPkr(dp.debt.principalPaisa)}",
                                            style = NexusTextStyles.amountSmall,
                                            color = colors.textSecondary
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)) {
                                            if (state.activeAccounts.isNotEmpty()) {
                                                NexusTextActionButton("Record movement", onClick = { movementDebt = dp })
                                            }
                                            NexusTextActionButton("Archive", onClick = { controller.archiveDebt(dp.debt.id) })
                                        }
                                    }
                                    NexusHairlineDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAccountDialog) {
        AccountEditorDialog(
            existing = editingAccount,
            defaultDate = controller.todayDate(),
            onDismiss = { showAccountDialog = false },
            onSave = { name, type, opening, date, note ->
                controller.saveAccount(editingAccount, name, type, opening, date, note)
            }
        )
    }
    if (showCategoryDialog) {
        CategoryEditorDialog(onDismiss = { showCategoryDialog = false }, onSave = controller::saveCategory)
    }
    if (showTxDialog) {
        TransactionEditorDialog(
            existing = editingTx,
            accounts = state.activeAccounts,
            categories = state.categories.filter { !it.isArchived },
            defaultDate = controller.todayDate(),
            onDismiss = { showTxDialog = false },
            onSave = { type, acc, cat, amount, date, note ->
                controller.saveIncomeOrExpense(editingTx, type, acc, cat, amount, date, note)
            }
        )
    }
    if (showTransferDialog) {
        TransferEditorDialog(
            accounts = state.activeAccounts,
            defaultDate = controller.todayDate(),
            onDismiss = { showTransferDialog = false },
            onSave = controller::recordTransfer
        )
    }
    refundTarget?.let { expense ->
        val refundable = FinanceCalculator.computeRefundablePaisa(expense, state.transactions)
        RefundDialog(
            originalExpense = expense,
            refundablePaisa = refundable,
            defaultDate = controller.todayDate(),
            onDismiss = { refundTarget = null },
            onSave = { amount, date, note ->
                controller.recordRefund(expense, expense.accountId, amount, date, note)
            }
        )
    }
    deleteTxConfirm?.let { tx ->
        NexusConfirmationDialog(
            title = "Delete this transaction?",
            body = "${tx.type.label} of ${Paisa.formatPkr(tx.amountPaisa)} will be removed and account balances will recalculate.",
            confirmLabel = "Delete",
            onConfirm = {
                controller.deleteTransaction(tx.id)
                deleteTxConfirm = null
            },
            onDismiss = { deleteTxConfirm = null }
        )
    }
    if (showBudgetDialog) {
        BudgetEditorDialog(
            expenseCategories = state.activeExpenseCategories,
            defaultMonth = state.selectedMonth,
            onDismiss = { showBudgetDialog = false },
            onSave = controller::saveBudget
        )
    }
    if (showSavingsDialog) {
        SavingsGoalEditorDialog(
            existing = editingSavings,
            accounts = state.activeAccounts,
            onDismiss = { showSavingsDialog = false },
            onSave = { name, target, targetDate, linkedId, manual, note ->
                controller.saveSavingsGoal(editingSavings, name, target, targetDate, linkedId, manual, note)
            }
        )
    }
    if (showDebtDialog) {
        DebtEditorDialog(
            accounts = state.activeAccounts,
            defaultDate = controller.todayDate(),
            onDismiss = { showDebtDialog = false },
            onSave = controller::saveDebt
        )
    }
    movementDebt?.let { dp ->
        DebtMovementDialog(
            debtPosition = dp,
            accounts = state.activeAccounts,
            defaultDate = controller.todayDate(),
            onDismiss = { movementDebt = null },
            onSave = { type, acc, amount, date, note ->
                controller.recordDebtMovement(dp, type, acc, amount, date, note)
            }
        )
    }
}
