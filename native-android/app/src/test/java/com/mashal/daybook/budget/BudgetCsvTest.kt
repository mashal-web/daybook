package com.mashal.daybook.budget

import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BudgetCsvTest {
    @Test
    fun exportsTransactionsWithStableOrderAndReadableReferences() {
        val categories = listOf(BudgetCategory("food", "Food, groceries", BudgetCategoryType.EXPENSE))
        val accounts = listOf(BudgetAccount("cash", "Cash"))
        val transactions = listOf(
            BudgetTransaction("b", BudgetTransactionType.EXPENSE, 125050, date = LocalDate.parse("2026-11-02"),
                categoryId = "food", accountId = "cash", note = "Lunch"),
            BudgetTransaction("a", BudgetTransactionType.INCOME, 500000, date = LocalDate.parse("2026-11-01"),
                categoryId = "salary", accountId = "cash", note = "Monthly \"salary\"")
        )

        val csv = BudgetCsv.export(transactions, categories, accounts)
        assertTrue(csv.startsWith("Date,Type,Amount,Currency,Category,Account,From account,To account,Related transaction ID,Note\\r\\n"))
        assertTrue(csv.indexOf("2026-11-01") < csv.indexOf("2026-11-02"))
        assertTrue(csv.contains("5000.00,PKR,salary,Cash,,,," + "\"Monthly \"\"salary\"\"\""))
        assertTrue(csv.contains("\"Food, groceries\""))
    }

    @Test
    fun includesTransfersAndRefundReferencesWithoutTreatingThemAsIncome() {
        val accounts = listOf(BudgetAccount("cash", "Cash"), BudgetAccount("bank", "Bank"))
        val transactions = listOf(
            BudgetTransaction("transfer", BudgetTransactionType.TRANSFER, 250000, date = LocalDate.parse("2026-11-03"),
                fromAccountId = "cash", toAccountId = "bank"),
            BudgetTransaction("refund", BudgetTransactionType.REFUND, 5000, date = LocalDate.parse("2026-11-04"),
                categoryId = "food", accountId = "cash", relatedTransactionId = "expense-1")
        )
        val csv = BudgetCsv.export(transactions, emptyList(), accounts)
        assertTrue(csv.contains("TRANSFER,2500.00,PKR,,,\"Cash\",\"Bank\",,"))
        assertTrue(csv.contains("REFUND,50.00,PKR,food,Cash,,,expense-1"))
    }
}
