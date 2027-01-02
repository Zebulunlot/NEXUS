package com.nexus.personal.domain.finance

import com.nexus.personal.core.money.Paisa
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

class FinanceCalculatorTest {

    private val now = Instant.parse("2026-12-30T10:00:00Z")
    private val bank = FinanceAccount("acc-bank", "Primary Bank", AccountType.BANK, Paisa.fromPkr(100_000), LocalDate.of(2026, 12, 1), createdAt = now, updatedAt = now)
    private val savings = FinanceAccount("acc-sav", "Reserve Savings", AccountType.SAVINGS, Paisa.fromPkr(50_000), LocalDate.of(2026, 12, 1), createdAt = now, updatedAt = now)
    private val cash = FinanceAccount("acc-cash", "Wallet Cash", AccountType.CASH, Paisa.fromPkr(10_000), LocalDate.of(2026, 12, 1), createdAt = now, updatedAt = now)

    private val catSalary = FinanceCategory("cat-sal", "Salary", CategoryType.INCOME, createdAt = now)
    private val catFood = FinanceCategory("cat-food", "Groceries", CategoryType.EXPENSE, createdAt = now)
    private val catBills = FinanceCategory("cat-bills", "Utilities", CategoryType.EXPENSE, createdAt = now)

    @Test
    fun transfer_movesBalancesAndDoesNotChangeIncomeExpenseOrNetCashFlow() {
        val income = FinanceTransaction("t1", TransactionType.INCOME, Paisa.fromPkr(150_000), bank.id, categoryId = catSalary.id, transactionDate = LocalDate.of(2026, 12, 5), createdAt = now, updatedAt = now)
        val expense = FinanceTransaction("t2", TransactionType.EXPENSE, Paisa.fromPkr(18_450), cash.id, categoryId = catFood.id, transactionDate = LocalDate.of(2026, 12, 10), createdAt = now, updatedAt = now)
        val transfer = FinanceTransaction("t3", TransactionType.TRANSFER, Paisa.fromPkr(25_000), bank.id, destinationAccountId = savings.id, transferGroupId = "grp-1", transactionDate = LocalDate.of(2026, 12, 12), createdAt = now, updatedAt = now)

        val beforeTransfer = FinanceCalculator.computePeriodCashFlow(listOf(income, expense), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31))
        val afterTransfer = FinanceCalculator.computePeriodCashFlow(listOf(income, expense, transfer), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31))

        // Income, expense, and net cash flow MUST be identical!
        assertEquals(beforeTransfer.incomePaisa, afterTransfer.incomePaisa)
        assertEquals(beforeTransfer.netExpensePaisa, afterTransfer.netExpensePaisa)
        assertEquals(beforeTransfer.netCashFlowPaisa, afterTransfer.netCashFlowPaisa)
        assertEquals(Paisa.fromPkr(25_000), afterTransfer.transferVolumePaisa)

        // Account balances MUST reconcile exactly
        assertEquals(Paisa.fromPkr(225_000), FinanceCalculator.computeAccountBalance(bank, listOf(income, expense, transfer)))
        assertEquals(Paisa.fromPkr(75_000), FinanceCalculator.computeAccountBalance(savings, listOf(income, expense, transfer)))
        assertEquals(Paisa.fromPkr(-8_450), FinanceCalculator.computeAccountBalance(cash, listOf(income, expense, transfer)))
    }

    @Test
    fun refund_reducesCategorySpendBudgetUsageAndBlocksOverRefund() {
        val expense = FinanceTransaction("e1", TransactionType.EXPENSE, Paisa.fromPkr(10_000), bank.id, categoryId = catFood.id, transactionDate = LocalDate.of(2026, 12, 5), createdAt = now, updatedAt = now)
        val refund = FinanceTransaction("r1", TransactionType.REFUND, Paisa.fromPkr(2_500), bank.id, categoryId = catFood.id, refundOfTransactionId = expense.id, transactionDate = LocalDate.of(2026, 12, 8), createdAt = now, updatedAt = now)

        assertEquals(Paisa.fromPkr(7_500), FinanceCalculator.computeRefundablePaisa(expense, listOf(expense, refund)))
        assertEquals(Paisa.fromPkr(92_500), FinanceCalculator.computeAccountBalance(bank, listOf(expense, refund)))

        val budget = CategoryBudget("b1", catFood.id, 2026, 12, Paisa.fromPkr(8_000), now, now)
        val status = FinanceCalculator.computeBudgetStatuses(listOf(budget), listOf(catFood), listOf(expense, refund), YearMonth.of(2026, 12)).single()
        assertEquals(Paisa.fromPkr(7_500), status.spentPaisa)
        assertEquals(Paisa.fromPkr(500), status.remainingPaisa)
        assertFalse(status.isOverBudget)
    }

    @Test
    fun budget_excludesTransfersDebtAndOutOfPeriodTransactions() {
        val decExpense = FinanceTransaction("e1", TransactionType.EXPENSE, Paisa.fromPkr(6_000), bank.id, categoryId = catBills.id, transactionDate = LocalDate.of(2026, 12, 31), createdAt = now, updatedAt = now)
        val janExpense = FinanceTransaction("e2", TransactionType.EXPENSE, Paisa.fromPkr(9_000), bank.id, categoryId = catBills.id, transactionDate = LocalDate.of(2027, 1, 1), createdAt = now, updatedAt = now)
        val transfer = FinanceTransaction("tr", TransactionType.TRANSFER, Paisa.fromPkr(50_000), bank.id, destinationAccountId = savings.id, transactionDate = LocalDate.of(2026, 12, 15), createdAt = now, updatedAt = now)
        val debtOut = FinanceTransaction("d1", TransactionType.DEBT_REPAY_OUT, Paisa.fromPkr(20_000), bank.id, debtId = "debt-1", transactionDate = LocalDate.of(2026, 12, 16), createdAt = now, updatedAt = now)

        val budget = CategoryBudget("b-util", catBills.id, 2026, 12, Paisa.fromPkr(5_000), now, now)
        val status = FinanceCalculator.computeBudgetStatuses(
            listOf(budget),
            listOf(catBills),
            listOf(decExpense, janExpense, transfer, debtOut),
            YearMonth.of(2026, 12)
        ).single()

        assertEquals(Paisa.fromPkr(6_000), status.spentPaisa)
        assertEquals(Paisa.fromPkr(-1_000), status.remainingPaisa)
        assertTrue(status.isOverBudget)
    }

    @Test
    fun allFourDebtDirections_separateFromCashFlowAndReconcileNetWorth() {
        val iOwe = DebtRecord("debt-owe", DebtDirection.I_OWE, "Ali", Paisa.fromPkr(40_000), LocalDate.of(2026, 12, 1), createdAt = now, updatedAt = now)
        val owedToMe = DebtRecord("debt-rec", DebtDirection.OWED_TO_ME, "Sara", Paisa.fromPkr(30_000), LocalDate.of(2026, 12, 2), createdAt = now, updatedAt = now)

        val txBorrow = FinanceTransaction("m1", TransactionType.DEBT_BORROW, Paisa.fromPkr(40_000), bank.id, debtId = iOwe.id, transactionDate = LocalDate.of(2026, 12, 1), createdAt = now, updatedAt = now)
        val txLend = FinanceTransaction("m2", TransactionType.DEBT_LEND, Paisa.fromPkr(30_000), bank.id, debtId = owedToMe.id, transactionDate = LocalDate.of(2026, 12, 2), createdAt = now, updatedAt = now)
        val txRepayOut = FinanceTransaction("m3", TransactionType.DEBT_REPAY_OUT, Paisa.fromPkr(15_000), bank.id, debtId = iOwe.id, transactionDate = LocalDate.of(2026, 12, 10), createdAt = now, updatedAt = now)
        val txRepayIn = FinanceTransaction("m4", TransactionType.DEBT_REPAY_IN, Paisa.fromPkr(10_000), bank.id, debtId = owedToMe.id, transactionDate = LocalDate.of(2026, 12, 12), createdAt = now, updatedAt = now)
        val allTx = listOf(txBorrow, txLend, txRepayOut, txRepayIn)

        val cf = FinanceCalculator.computePeriodCashFlow(allTx, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31))
        assertEquals(0L, cf.incomePaisa)
        assertEquals(0L, cf.netExpensePaisa)
        assertEquals(0L, cf.netCashFlowPaisa)
        assertEquals(Paisa.fromPkr(50_000), cf.debtInflowPaisa)
        assertEquals(Paisa.fromPkr(45_000), cf.debtOutflowPaisa)

        assertEquals(Paisa.fromPkr(25_000), FinanceCalculator.computeDebtPosition(iOwe, allTx).remainingPaisa)
        assertEquals(Paisa.fromPkr(20_000), FinanceCalculator.computeDebtPosition(owedToMe, allTx).remainingPaisa)

        // Bank started at 100,000 + 40,000 - 30,000 - 15,000 + 10,000 = 105,000
        val balances = FinanceCalculator.computeAccountBalances(listOf(bank), allTx)
        assertEquals(Paisa.fromPkr(105_000), balances.single().balancePaisa)

        // Net worth = (105,000 account + 20,000 receivable) - 25,000 liability = 100,000
        val nw = FinanceCalculator.computeNetWorth(balances, listOf(iOwe, owedToMe), allTx)
        assertEquals(Paisa.fromPkr(125_000), nw.assetsPaisa)
        assertEquals(Paisa.fromPkr(25_000), nw.liabilitiesPaisa)
        assertEquals(Paisa.fromPkr(100_000), nw.netWorthPaisa)
    }

    @Test
    fun savingsGoal_linkedAccountDerivesBalanceVsManualTracking() {
        val balances = listOf(AccountBalance(savings, Paisa.fromPkr(75_000)))
        val linked = SavingsGoal("s1", "Emergency fund", Paisa.fromPkr(200_000), linkedAccountId = savings.id, createdAt = now, updatedAt = now)
        val manual = SavingsGoal("s2", "Laptop fund", Paisa.fromPkr(100_000), manualProgressPaisa = Paisa.fromPkr(20_000), createdAt = now, updatedAt = now)

        val linkedProgress = FinanceCalculator.computeSavingsGoalProgress(linked, balances)
        assertTrue(linkedProgress.derivedFromAccount)
        assertEquals(Paisa.fromPkr(75_000), linkedProgress.currentPaisa)
        assertEquals(Paisa.fromPkr(125_000), linkedProgress.remainingPaisa)

        val manualProgress = FinanceCalculator.computeSavingsGoalProgress(manual, balances)
        assertFalse(manualProgress.derivedFromAccount)
        assertEquals(Paisa.fromPkr(20_000), manualProgress.currentPaisa)
    }
}
