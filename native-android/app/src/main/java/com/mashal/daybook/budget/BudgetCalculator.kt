package com.mashal.daybook.budget

import java.time.LocalDate
import java.time.YearMonth

data class MonthlyBudgetSummary(
    val currencyCode: String, val incomeMinor: Long, val expenseMinor: Long,
    val refundMinor: Long, val transferMinor: Long
) {
    val netCashFlowMinor: Long get() = incomeMinor - expenseMinor + refundMinor
    val netExpenseMinor: Long get() = expenseMinor - refundMinor
}
data class CategoryBudgetSummary(
    val categoryId: String, val currencyCode: String, val limitMinor: Long,
    val rolloverMinor: Long, val spentMinor: Long
) {
    val availableMinor: Long get() = limitMinor + rolloverMinor - spentMinor
    val isOverBudget: Boolean get() = availableMinor < 0L
}
data class AccountBalance(val accountId: String, val currencyCode: String, val balanceMinor: Long)

object BudgetCalculator {
    fun monthlySummary(transactions: Iterable<BudgetTransaction>, period: YearMonth, currencyCode: String = "PKR"): MonthlyBudgetSummary {
        require(currencyCode.matches(Regex("[A-Z]{3}")))
        val matching = transactions.filter { YearMonth.from(it.date) == period && it.currencyCode == currencyCode }
        return MonthlyBudgetSummary(currencyCode,
            matching.sumOf { if (it.type == BudgetTransactionType.INCOME) it.amountMinor else 0L },
            matching.sumOf { if (it.type == BudgetTransactionType.EXPENSE) it.amountMinor else 0L },
            matching.sumOf { if (it.type == BudgetTransactionType.REFUND) it.amountMinor else 0L },
            matching.sumOf { if (it.type == BudgetTransactionType.TRANSFER) it.amountMinor else 0L })
    }

    fun categorySummary(
        transactions: Iterable<BudgetTransaction>,
        budget: CategoryBudget,
        allBudgets: Iterable<CategoryBudget> = emptyList()
    ): CategoryBudgetSummary {
        val matching = transactions.filter {
            YearMonth.from(it.date) == budget.period && it.currencyCode == budget.currencyCode && it.categoryId == budget.categoryId
        }
        val expenses = matching.sumOf { if (it.type == BudgetTransactionType.EXPENSE) it.amountMinor else 0L }
        val refunds = matching.sumOf { if (it.type == BudgetTransactionType.REFUND) it.amountMinor else 0L }
        val previousBudget = allBudgets.firstOrNull {
            it.categoryId == budget.categoryId && it.currencyCode == budget.currencyCode &&
                it.period == budget.period.minusMonths(1)
        }
        val previousRollover = if (budget.rolloverEnabled && previousBudget != null) {
            categorySummary(transactions, previousBudget, allBudgets).availableMinor.coerceAtLeast(0L)
        } else 0L
        return CategoryBudgetSummary(budget.categoryId, budget.currencyCode, budget.limitMinor,
            if (budget.rolloverEnabled) budget.openingRolloverMinor + previousRollover else 0L, expenses - refunds)
    }

    fun monthlyBudgetAvailable(
        transactions: Iterable<BudgetTransaction>,
        budget: MonthlyBudgetLimit,
        allBudgets: Iterable<MonthlyBudgetLimit>
    ): Long {
        val previous = allBudgets.firstOrNull { it.period == budget.period.minusMonths(1) && it.currencyCode == budget.currencyCode }
        val previousRollover = if (budget.rolloverEnabled && previous != null) {
            monthlyBudgetAvailable(transactions, previous, allBudgets).coerceAtLeast(0L)
        } else 0L
        val spending = monthlySummary(transactions, budget.period, budget.currencyCode).netExpenseMinor
        return budget.availableMinor(spending, previousRollover)
    }

    fun accountBalances(accounts: Iterable<BudgetAccount>, transactions: Iterable<BudgetTransaction>): List<AccountBalance> =
        accounts.map { account ->
            val related = transactions.filter { it.currencyCode == account.currencyCode }
            val balance = related.fold(account.openingBalanceMinor) { total, tx ->
                total + when (tx.type) {
                    BudgetTransactionType.INCOME -> if (tx.accountId == account.id) tx.amountMinor else 0L
                    BudgetTransactionType.EXPENSE -> if (tx.accountId == account.id) -tx.amountMinor else 0L
                    BudgetTransactionType.REFUND -> if (tx.accountId == account.id) tx.amountMinor else 0L
                    BudgetTransactionType.TRANSFER -> (if (tx.toAccountId == account.id) tx.amountMinor else 0L) -
                        (if (tx.fromAccountId == account.id) tx.amountMinor else 0L)
                }
            }
            AccountBalance(account.id, account.currencyCode, balance)
        }

    /** Creates deterministic IDs so generating the same date range twice cannot duplicate entries. */
    fun recurringOccurrences(rule: RecurringBudgetTransaction, from: LocalDate, through: LocalDate): List<BudgetTransaction> {
        if (!rule.isActive || through.isBefore(from)) return emptyList()
        val dates = generateSequence(0L) { it + 1L }.map { index ->
            when (rule.frequency) {
                RecurrenceFrequency.DAILY -> rule.startsOn.plusDays(index)
                RecurrenceFrequency.WEEKLY -> rule.startsOn.plusWeeks(index)
                RecurrenceFrequency.MONTHLY -> rule.startsOn.plusMonths(index)
                RecurrenceFrequency.YEARLY -> rule.startsOn.plusYears(index)
            }
        }.takeWhile { !it.isAfter(through) && (rule.endsOn == null || !it.isAfter(rule.endsOn)) }
        return dates.filter { !it.isBefore(from) && !it.isBefore(rule.startsOn) }.map { date ->
            BudgetTransaction(
                id = "recurring:${rule.id}:$date", type = rule.type, amountMinor = rule.amountMinor,
                currencyCode = rule.currencyCode, date = date, categoryId = rule.categoryId,
                accountId = rule.accountId, note = "Recurring"
            )
        }.toList()
    }

    fun validateRefund(refund: BudgetTransaction, originalExpense: BudgetTransaction): Boolean {
        if (refund.type != BudgetTransactionType.REFUND || originalExpense.type != BudgetTransactionType.EXPENSE) return false
        return refund.relatedTransactionId == originalExpense.id && refund.categoryId == originalExpense.categoryId &&
            refund.currencyCode == originalExpense.currencyCode && refund.date >= originalExpense.date &&
            refund.amountMinor <= originalExpense.amountMinor
    }

    /** Validates references and aggregate refund totals, not just each refund in isolation. */
    fun validateRefunds(transactions: Iterable<BudgetTransaction>): Boolean {
        val values = transactions.toList()
        val expenses = values.filter { it.type == BudgetTransactionType.EXPENSE }.associateBy { it.id }
        val refunds = values.filter { it.type == BudgetTransactionType.REFUND }
        if (refunds.any { refund ->
                val original = expenses[refund.relatedTransactionId] ?: return@any true
                !validateRefund(refund, original)
            }) return false
        return refunds.groupBy { it.relatedTransactionId }.all { (originalId, linked) ->
            val original = expenses[originalId] ?: return@all false
            linked.sumOf { it.amountMinor } <= original.amountMinor
        }
    }
}
