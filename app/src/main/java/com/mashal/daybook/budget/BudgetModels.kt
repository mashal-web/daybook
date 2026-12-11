package com.mashal.daybook.budget

import java.time.LocalDate
import java.time.YearMonth

enum class BudgetTransactionType { INCOME, EXPENSE, TRANSFER, REFUND }
enum class BudgetCategoryType { INCOME, EXPENSE }

data class BudgetCategory(val id: String, val name: String, val type: BudgetCategoryType, val isArchived: Boolean = false) {
    init { require(id.isNotBlank() && name.isNotBlank()); require(name.length <= 60) }
}

data class BudgetAccount(
    val id: String, val name: String, val currencyCode: String = "PKR",
    val openingBalanceMinor: Long = 0L, val isArchived: Boolean = false
) {
    init { require(id.isNotBlank() && name.isNotBlank()); require(currencyCode.matches(Regex("[A-Z]{3}"))) }
}

data class BudgetTransaction(
    val id: String, val type: BudgetTransactionType, val amountMinor: Long,
    val currencyCode: String = "PKR", val date: LocalDate, val categoryId: String? = null,
    val accountId: String? = null, val fromAccountId: String? = null, val toAccountId: String? = null,
    val relatedTransactionId: String? = null, val note: String = ""
) {
    init {
        require(id.isNotBlank()) { "Transaction id cannot be blank." }
        require(amountMinor > 0L) { "Transaction amount must be greater than zero." }
        require(currencyCode.matches(Regex("[A-Z]{3}"))) { "Currency must be a three-letter ISO code." }
        require(note.length <= 500) { "Transaction note is too long." }
        when (type) {
            BudgetTransactionType.INCOME, BudgetTransactionType.EXPENSE, BudgetTransactionType.REFUND -> {
                require(!categoryId.isNullOrBlank()) { "A category is required for this transaction." }
                require(!accountId.isNullOrBlank()) { "An account is required for this transaction." }
            }
            BudgetTransactionType.TRANSFER -> {
                require(!fromAccountId.isNullOrBlank() && !toAccountId.isNullOrBlank()) {
                    "Both source and destination accounts are required for a transfer."
                }
                require(fromAccountId != toAccountId) { "A transfer must use two different accounts." }
            }
        }
        if (type == BudgetTransactionType.REFUND) require(!relatedTransactionId.isNullOrBlank()) {
            "A refund must reference its original expense."
        }
    }
}

data class CategoryBudget(
    val id: String, val categoryId: String, val period: YearMonth, val limitMinor: Long,
    val rolloverEnabled: Boolean = false, val openingRolloverMinor: Long = 0L, val currencyCode: String = "PKR"
) {
    init {
        require(id.isNotBlank() && categoryId.isNotBlank())
        require(limitMinor >= 0L && openingRolloverMinor >= 0L)
        require(currencyCode.matches(Regex("[A-Z]{3}")))
    }
}

data class MonthlyBudgetLimit(
    val id: String,
    val period: YearMonth,
    val limitMinor: Long,
    val rolloverEnabled: Boolean = false,
    val openingRolloverMinor: Long = 0L,
    val currencyCode: String = "PKR"
) {
    init {
        require(id.isNotBlank() && limitMinor >= 0L && openingRolloverMinor >= 0L)
        require(currencyCode.matches(Regex("[A-Z]{3}")))
    }
    fun availableMinor(netSpendingMinor: Long, previousRolloverMinor: Long = 0L): Long =
        limitMinor + (if (rolloverEnabled) openingRolloverMinor + previousRolloverMinor else 0L) - netSpendingMinor
}

enum class RecurrenceFrequency { DAILY, WEEKLY, MONTHLY, YEARLY }

data class RecurringBudgetTransaction(
    val id: String, val type: BudgetTransactionType, val amountMinor: Long,
    val currencyCode: String = "PKR", val categoryId: String? = null,
    val frequency: RecurrenceFrequency, val startsOn: LocalDate, val endsOn: LocalDate? = null,
    val nextDueDate: LocalDate, val isActive: Boolean = true, val accountId: String = "cash"
) {
    init {
        require(id.isNotBlank() && amountMinor > 0L)
        require(currencyCode.matches(Regex("[A-Z]{3}")))
        require(endsOn == null || !endsOn.isBefore(startsOn))
        require(!nextDueDate.isBefore(startsOn))
        require(type == BudgetTransactionType.INCOME || type == BudgetTransactionType.EXPENSE)
        require(!categoryId.isNullOrBlank() && accountId.isNotBlank())
    }
}

data class SavingsGoal(
    val id: String, val title: String, val targetMinor: Long, val savedMinor: Long = 0L,
    val currencyCode: String = "PKR", val targetDate: LocalDate? = null
) {
    init {
        require(id.isNotBlank() && title.isNotBlank())
        require(targetMinor > 0L && savedMinor >= 0L)
        require(currencyCode.matches(Regex("[A-Z]{3}")))
    }
    val remainingMinor: Long get() = (targetMinor - savedMinor).coerceAtLeast(0L)
    val progressPercent: Int get() =
        ((savedMinor.toDouble() / targetMinor.toDouble()) * 100.0).toInt().coerceIn(0, 100)
}
