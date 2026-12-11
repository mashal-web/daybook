package com.mashal.daybook.budget

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BudgetRefundIntegrityTest {
    private val expense = BudgetTransaction(
        id = "expense-1", type = BudgetTransactionType.EXPENSE, amountMinor = 10_000L,
        date = LocalDate.parse("2026-11-01"), categoryId = "food", accountId = "cash"
    )

    private fun refund(id: String, amount: Long) = BudgetTransaction(
        id = id, type = BudgetTransactionType.REFUND, amountMinor = amount,
        date = LocalDate.parse("2026-11-02"), categoryId = "food", accountId = "cash",
        relatedTransactionId = expense.id
    )

    @Test
    fun aggregateRefundsCannotExceedOriginalExpense() {
        assertTrue(BudgetCalculator.validateRefunds(listOf(expense, refund("r1", 4_000L), refund("r2", 6_000L))))
        assertFalse(BudgetCalculator.validateRefunds(listOf(expense, refund("r1", 6_000L), refund("r2", 6_000L))))
    }

    @Test
    fun refundCannotOutliveItsOriginalExpense() {
        assertFalse(BudgetCalculator.validateRefunds(listOf(refund("r1", 1_000L))))
    }

    @Test
    fun refundMustUseSameCategoryAndCurrencyAsOriginal() {
        val wrongCategory = refund("r1", 1_000L).copy(categoryId = "transport")
        assertFalse(BudgetCalculator.validateRefunds(listOf(expense, wrongCategory)))
    }
}
