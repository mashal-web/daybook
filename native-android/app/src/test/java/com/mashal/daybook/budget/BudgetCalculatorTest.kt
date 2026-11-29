package com.mashal.daybook.budget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class BudgetCalculatorTest {
    private val period = YearMonth.of(2026, 11)

    @Test
    fun monthlySummarySeparatesIncomeExpensesRefundsAndTransfers() {
        val transactions = listOf(
            transaction("salary", BudgetTransactionType.INCOME, 150_000_00L, "2026-11-01", "salary"),
            transaction("groceries", BudgetTransactionType.EXPENSE, 12_500_00L, "2026-11-03", "food"),
            transaction("refund", BudgetTransactionType.REFUND, 2_000_00L, "2026-11-04", "food", "groceries"),
            BudgetTransaction("transfer", BudgetTransactionType.TRANSFER, 5_000_00L, date = LocalDate.parse("2026-11-05"), fromAccountId = "cash", toAccountId = "savings"),
            transaction("old", BudgetTransactionType.EXPENSE, 9_000_00L, "2026-10-30", "food"),
            transaction("usd", BudgetTransactionType.EXPENSE, 100L, "2026-11-06", "food", currency = "USD")
        )
        val summary = BudgetCalculator.monthlySummary(transactions, period)
        assertEquals(150_000_00L, summary.incomeMinor)
        assertEquals(12_500_00L, summary.expenseMinor)
        assertEquals(2_000_00L, summary.refundMinor)
        assertEquals(5_000_00L, summary.transferMinor)
        assertEquals(139_500_00L, summary.netCashFlowMinor)
        assertEquals(10_500_00L, summary.netExpenseMinor)
    }

    @Test
    fun categoryBudgetAppliesRolloverAndRefunds() {
        val budget = CategoryBudget("food-nov", "food", period, 20_000_00L, true, 3_000_00L)
        val transactions = listOf(
            transaction("meal", BudgetTransactionType.EXPENSE, 18_000_00L, "2026-11-12", "food"),
            transaction("return", BudgetTransactionType.REFUND, 1_500_00L, "2026-11-14", "food", "meal"),
            transaction("transport", BudgetTransactionType.EXPENSE, 8_000_00L, "2026-11-14", "transport")
        )
        val result = BudgetCalculator.categorySummary(transactions, budget)
        assertEquals(16_500_00L, result.spentMinor)
        assertEquals(6_500_00L, result.availableMinor)
        assertFalse(result.isOverBudget)
    }

    @Test fun categoryBudgetDoesNotApplyRolloverWhenDisabled() {
        val result = BudgetCalculator.categorySummary(emptyList(), CategoryBudget("food-nov", "food", period, 10_000L, false, 5_000L))
        assertEquals(0L, result.rolloverMinor)
        assertEquals(10_000L, result.availableMinor)
    }

    @Test fun refundMustMatchOriginalExpenseAndCannotExceedIt() {
        val expense = transaction("meal", BudgetTransactionType.EXPENSE, 4_000L, "2026-11-10", "food")
        val valid = transaction("refund", BudgetTransactionType.REFUND, 1_000L, "2026-11-11", "food", "meal")
        val excessive = transaction("refund-large", BudgetTransactionType.REFUND, 5_000L, "2026-11-11", "food", "meal")
        val before = transaction("refund-early", BudgetTransactionType.REFUND, 1_000L, "2026-11-09", "food", "meal")
        assertTrue(BudgetCalculator.validateRefund(valid, expense))
        assertFalse(BudgetCalculator.validateRefund(excessive, expense))
        assertFalse(BudgetCalculator.validateRefund(before, expense))
    }

    @Test fun categoryRolloverCarriesForwardUnusedBudgetAcrossMonths() {
        val october = CategoryBudget("food-oct", "food", YearMonth.of(2026, 10), 10_000L, rolloverEnabled = true)
        val november = CategoryBudget("food-nov", "food", period, 10_000L, rolloverEnabled = true)
        val result = BudgetCalculator.categorySummary(emptyList(), november, listOf(october, november))
        assertEquals(10_000L, result.rolloverMinor)
        assertEquals(20_000L, result.availableMinor)
    }

    @Test fun monthlyRolloverCarriesForwardUnusedBudget() {
        val october = MonthlyBudgetLimit("oct", YearMonth.of(2026, 10), 10_000L, rolloverEnabled = true)
        val november = MonthlyBudgetLimit("nov", period, 10_000L, rolloverEnabled = true)
        val result = BudgetCalculator.monthlyBudgetAvailable(emptyList(), november, listOf(october, november))
        assertEquals(20_000L, result)
    }

    @Test fun accountBalancesIncludeTransfersButNotAsIncomeOrExpense() {
        val accounts = listOf(BudgetAccount("cash", "Cash", openingBalanceMinor = 10_000L), BudgetAccount("bank", "Bank"))
        val tx = listOf(
            transaction("income", BudgetTransactionType.INCOME, 5_000L, "2026-11-01", "salary"),
            transaction("expense", BudgetTransactionType.EXPENSE, 2_000L, "2026-11-02", "food"),
            BudgetTransaction("move", BudgetTransactionType.TRANSFER, 3_000L, date = LocalDate.parse("2026-11-03"), fromAccountId = "cash", toAccountId = "bank")
        )
        val balances = BudgetCalculator.accountBalances(accounts, tx).associate { it.accountId to it.balanceMinor }
        assertEquals(10_000L, balances["cash"])
        assertEquals(3_000L, balances["bank"])
    }

    @Test fun recurringMonthlyOccurrencesAreStableAndMonthEndSafe() {
        val rule = RecurringBudgetTransaction("rent", BudgetTransactionType.EXPENSE, 20_000L,
            categoryId = "bills", frequency = RecurrenceFrequency.MONTHLY,
            startsOn = LocalDate.parse("2026-01-31"), nextDueDate = LocalDate.parse("2026-01-31"))
        val from = LocalDate.parse("2026-02-01")
        val through = LocalDate.parse("2026-04-30")
        val first = BudgetCalculator.recurringOccurrences(rule, from, through)
        val second = BudgetCalculator.recurringOccurrences(rule, from, through)
        assertEquals(listOf("2026-02-28", "2026-03-31", "2026-04-30"), first.map { it.date.toString() })
        assertEquals(first.map { it.id }, second.map { it.id })
    }

    @Test fun monthlyBudgetCalculatesRolloverAndRemainingAmount() {
        val limit = MonthlyBudgetLimit("nov-2026", period, 50_000L, rolloverEnabled = true, openingRolloverMinor = 5_000L)
        assertEquals(35_000L, limit.availableMinor(20_000L))
        val withoutRollover = MonthlyBudgetLimit("dec-2026", period, 50_000L, rolloverEnabled = false, openingRolloverMinor = 5_000L)
        assertEquals(30_000L, withoutRollover.availableMinor(20_000L))
    }

    @Test fun savingsGoalProgressIsBounded() {
        val goal = SavingsGoal("laptop", "Laptop", 100_000L, savedMinor = 125_000L)
        assertEquals(0L, goal.remainingMinor)
        assertEquals(100, goal.progressPercent)
    }

    @Test(expected = IllegalArgumentException::class)
    fun transactionRejectsZeroAmount() { transaction("zero", BudgetTransactionType.EXPENSE, 0L, "2026-11-01", "food") }

    private fun transaction(
        id: String, type: BudgetTransactionType, amount: Long, date: String,
        categoryId: String? = null, relatedId: String? = null, currency: String = "PKR"
    ) = BudgetTransaction(id, type, amount, currency, LocalDate.parse(date), categoryId,
        accountId = "cash", relatedTransactionId = relatedId)
}
