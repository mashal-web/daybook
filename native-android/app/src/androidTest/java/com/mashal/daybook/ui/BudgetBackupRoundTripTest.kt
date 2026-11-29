package com.mashal.daybook.ui

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mashal.daybook.budget.BudgetAccount
import com.mashal.daybook.budget.BudgetCategory
import com.mashal.daybook.budget.BudgetCategoryType
import com.mashal.daybook.budget.BudgetStorage
import com.mashal.daybook.budget.BudgetTransaction
import com.mashal.daybook.budget.BudgetTransactionType
import com.mashal.daybook.budget.CategoryBudget
import com.mashal.daybook.budget.MonthlyBudgetLimit
import com.mashal.daybook.budget.RecurrenceFrequency
import com.mashal.daybook.budget.RecurringBudgetTransaction
import com.mashal.daybook.budget.SavingsGoal
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.YearMonth

@RunWith(AndroidJUnit4::class)
class BudgetBackupRoundTripTest {
    @Test
    fun corruptBudgetJsonIsPreservedAndReportedInsteadOfReset() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val originalBackup = DaybookBackup.export(context)
        val preferences = context.getSharedPreferences("daybook_budget_v1", Context.MODE_PRIVATE)
        val corruptValue = "{not-valid-json"
        try {
            preferences.edit().putString("transactions_v1", corruptValue).commit()
            assertThrows(org.json.JSONException::class.java) {
                BudgetStorage.loadTransactions(context)
            }
            assertEquals(corruptValue, preferences.getString("transactions_v1", null))
        } finally {
            DaybookBackup.restore(context, originalBackup)
        }
    }

    @Test
    fun budgetDataSurvivesBackupRestoreAndInvalidBackupDoesNotMutateIt() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val originalBackup = DaybookBackup.export(context)
        val budgetPreferences = context.getSharedPreferences("daybook_budget_v1", Context.MODE_PRIVATE)

        try {
            val income = BudgetTransaction(
                id = "salary-roundtrip", type = BudgetTransactionType.INCOME,
                amountMinor = 250_000_00L, date = LocalDate.parse("2026-11-01"),
                categoryId = "salary", accountId = "cash"
            )
            val expense = BudgetTransaction(
                id = "food-roundtrip", type = BudgetTransactionType.EXPENSE,
                amountMinor = 12_500_00L, date = LocalDate.parse("2026-11-02"),
                categoryId = "food", accountId = "cash"
            )
            val refund = BudgetTransaction(
                id = "refund-roundtrip", type = BudgetTransactionType.REFUND,
                amountMinor = 2_000_00L, date = LocalDate.parse("2026-11-03"),
                categoryId = "food", accountId = "cash", relatedTransactionId = expense.id
            )
            val transfer = BudgetTransaction(
                id = "transfer-roundtrip", type = BudgetTransactionType.TRANSFER,
                amountMinor = 5_000_00L, date = LocalDate.parse("2026-11-04"),
                fromAccountId = "cash", toAccountId = "bank"
            )
            val transactions = listOf(income, expense, refund, transfer)
            val categories = BudgetStorage.defaultCategories() + BudgetCategory(
                "books-roundtrip", "Books", BudgetCategoryType.EXPENSE
            )
            val accounts = listOf(
                BudgetAccount("cash", "Cash", openingBalanceMinor = 20_000_00L),
                BudgetAccount("bank", "Bank")
            )
            val categoryBudgets = listOf(
                CategoryBudget("food-nov-roundtrip", "food", YearMonth.of(2026, 11),
                    30_000_00L, rolloverEnabled = true, openingRolloverMinor = 2_000_00L)
            )
            val monthlyBudgets = listOf(
                MonthlyBudgetLimit("nov-roundtrip", YearMonth.of(2026, 11),
                    60_000_00L, rolloverEnabled = true)
            )
            val recurring = listOf(
                RecurringBudgetTransaction(
                    id = "rent-roundtrip", type = BudgetTransactionType.EXPENSE,
                    amountMinor = 20_000_00L, categoryId = "bills",
                    frequency = RecurrenceFrequency.MONTHLY,
                    startsOn = LocalDate.parse("2026-01-01"),
                    nextDueDate = LocalDate.parse("2026-12-01"),
                    accountId = "cash"
                )
            )
            val goals = listOf(
                SavingsGoal("laptop-roundtrip", "Laptop", 200_000_00L, 45_000_00L)
            )

            BudgetStorage.saveTransactions(context, transactions)
            BudgetStorage.saveCategories(context, categories)
            BudgetStorage.saveAccounts(context, accounts)
            BudgetStorage.saveCategoryBudgets(context, categoryBudgets)
            BudgetStorage.saveMonthlyBudgets(context, monthlyBudgets)
            BudgetStorage.saveRecurring(context, recurring)
            BudgetStorage.saveSavingsGoals(context, goals)

            val backup = DaybookBackup.export(context)
            budgetPreferences.edit().clear().commit()
            assertEquals(emptyList<BudgetTransaction>(), BudgetStorage.loadTransactions(context))

            DaybookBackup.restore(context, backup)
            assertEquals(transactions, BudgetStorage.loadTransactions(context))
            assertEquals(categories, BudgetStorage.loadCategories(context))
            assertEquals(accounts, BudgetStorage.loadAccounts(context))
            assertEquals(categoryBudgets, BudgetStorage.loadCategoryBudgets(context))
            assertEquals(monthlyBudgets, BudgetStorage.loadMonthlyBudgets(context))
            assertEquals(recurring, BudgetStorage.loadRecurring(context))
            assertEquals(goals, BudgetStorage.loadSavingsGoals(context))

            val malformedBackup = JSONObject(backup).apply {
                getJSONObject("preferences").remove("daybook_prayer_v1")
            }.toString()
            assertThrows(IllegalStateException::class.java) {
                DaybookBackup.restore(context, malformedBackup)
            }
            assertEquals(transactions, BudgetStorage.loadTransactions(context))
            assertEquals(categories, BudgetStorage.loadCategories(context))
            assertEquals(accounts, BudgetStorage.loadAccounts(context))
            assertEquals(categoryBudgets, BudgetStorage.loadCategoryBudgets(context))
            assertEquals(monthlyBudgets, BudgetStorage.loadMonthlyBudgets(context))
            assertEquals(recurring, BudgetStorage.loadRecurring(context))
            assertEquals(goals, BudgetStorage.loadSavingsGoals(context))
        } finally {
            DaybookBackup.restore(context, originalBackup)
        }
    }
}
