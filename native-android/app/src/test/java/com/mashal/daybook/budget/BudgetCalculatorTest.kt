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
            transaction("salary", BudgetTransactionType.INCOME, 150_000_00L, "2026-11-01"),
            transaction("groceries", BudgetTransactionType.EXPENSE, 12_500_00L, "2026-11-03", "food"),
            transaction("refund", BudgetTransactionType.REFUND, 2_000_00L, "2026-11-04", "food", "groceries"),
            transaction("transfer", BudgetTransactionType.TRANSFER, 5_000_00L, "2026-11-05", fromAccountId = "cash", toAccountId = "savings"),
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
        val budget = CategoryBudget(
            id = "food-nov",
            categoryId = "food",
            period = period,
            limitMinor = 20_000_00L,
            rolloverEnabled = true,
            openingRolloverMinor = 3_000_00L
        )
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

    @Test
    fun categoryBudgetDoesNotApplyRolloverWhenDisabled() {
        val budget = CategoryBudget("food-nov", "food", period, 10_000L, false, 5_000L)
        val result = BudgetCalculator.categorySummary(emptyList(), budget)
        assertEquals(0L, result.rolloverMinor)
        assertEquals(10_000L, result.availableMinor)
    }

    @Test
    fun refundMustMatchOriginalExpenseCategoryCurrencyAndDate() {
        val expense = transaction("meal", BudgetTransactionType.EXPENSE, 4_000L, "2026-11-10", "food")
        val validRefund = transaction("refund", BudgetTransactionType.REFUND, 1_000L, "2026-11-11", "food", "meal")
        val wrongCategory = transaction("refund-2", BudgetTransactionType.REFUND, 1_000L, "2026-11-11", "travel", "meal")
        val beforeExpense = transaction("refund-3", BudgetTransactionType.REFUND, 1_000L, "2026-11-09", "food", "meal")

        assertTrue(BudgetCalculator.validateRefund(validRefund, expense))
        assertFalse(BudgetCalculator.validateRefund(wrongCategory, expense))
        assertFalse(BudgetCalculator.validateRefund(beforeExpense, expense))
    }

    @Test
    fun savingsGoalProgressIsBounded() {
        val goal = SavingsGoal("laptop", "Laptop", 100_000L, savedMinor = 125_000L)
        assertEquals(0L, goal.remainingMinor)
        assertEquals(100, goal.progressPercent)
    }

    @Test(expected = IllegalArgumentException::class)
    fun transactionRejectsZeroAmount() {
        transaction("zero", BudgetTransactionType.EXPENSE, 0L, "2026-11-01", "food")
    }

    private fun transaction(
        id: String,
        type: BudgetTransactionType,
        amount: Long,
        date: String,
        categoryId: String? = null,
        relatedId: String? = null,
        fromAccountId: String? = null,
        toAccountId: String? = null,
        currency: String = "PKR"
    ) = BudgetTransaction(
        id = id,
        type = type,
        amountMinor = amount,
        currencyCode = currency,
        date = LocalDate.parse(date),
        categoryId = categoryId,
        accountId = if (type == BudgetTransactionType.TRANSFER) null else "cash",
        fromAccountId = fromAccountId,
        toAccountId = toAccountId,
        relatedTransactionId = relatedId
    )
}
