package com.mashal.daybook.budget

import java.time.YearMonth

data class MonthlyBudgetSummary(
    val currencyCode: String,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val refundMinor: Long,
    val transferMinor: Long
) {
    /** Transfers are excluded from income and spending to prevent double counting. */
    val netCashFlowMinor: Long
        get() = incomeMinor - expenseMinor + refundMinor

    val netExpenseMinor: Long
        get() = expenseMinor - refundMinor
}

data class CategoryBudgetSummary(
    val categoryId: String,
    val currencyCode: String,
    val limitMinor: Long,
    val rolloverMinor: Long,
    val spentMinor: Long
) {
    val availableMinor: Long
        get() = limitMinor + rolloverMinor - spentMinor

    val isOverBudget: Boolean
        get() = availableMinor < 0L
}

object BudgetCalculator {
    fun monthlySummary(
        transactions: Iterable<BudgetTransaction>,
        period: YearMonth,
        currencyCode: String = "PKR"
    ): MonthlyBudgetSummary {
        require(currencyCode.matches(Regex("[A-Z]{3}"))) { "Currency must be a three-letter ISO code." }
        val matching = transactions.filter {
            YearMonth.from(it.date) == period && it.currencyCode == currencyCode
        }
        return MonthlyBudgetSummary(
            currencyCode = currencyCode,
            incomeMinor = matching.sumOf { if (it.type == BudgetTransactionType.INCOME) it.amountMinor else 0L },
            expenseMinor = matching.sumOf { if (it.type == BudgetTransactionType.EXPENSE) it.amountMinor else 0L },
            refundMinor = matching.sumOf { if (it.type == BudgetTransactionType.REFUND) it.amountMinor else 0L },
            transferMinor = matching.sumOf { if (it.type == BudgetTransactionType.TRANSFER) it.amountMinor else 0L }
        )
    }

    fun categorySummary(
        transactions: Iterable<BudgetTransaction>,
        budget: CategoryBudget
    ): CategoryBudgetSummary {
        val matching = transactions.filter {
            YearMonth.from(it.date) == budget.period &&
                it.currencyCode == budget.currencyCode &&
                it.categoryId == budget.categoryId
        }
        val expenses = matching.sumOf {
            if (it.type == BudgetTransactionType.EXPENSE) it.amountMinor else 0L
        }
        val refunds = matching.sumOf {
            if (it.type == BudgetTransactionType.REFUND) it.amountMinor else 0L
        }
        return CategoryBudgetSummary(
            categoryId = budget.categoryId,
            currencyCode = budget.currencyCode,
            limitMinor = budget.limitMinor,
            rolloverMinor = if (budget.rolloverEnabled) budget.openingRolloverMinor else 0L,
            spentMinor = expenses - refunds
        )
    }

    fun validateRefund(
        refund: BudgetTransaction,
        originalExpense: BudgetTransaction
    ): Boolean {
        if (refund.type != BudgetTransactionType.REFUND) return false
        if (originalExpense.type != BudgetTransactionType.EXPENSE) return false
        return refund.relatedTransactionId == originalExpense.id &&
            refund.categoryId == originalExpense.categoryId &&
            refund.currencyCode == originalExpense.currencyCode &&
            refund.date >= originalExpense.date
    }
}
