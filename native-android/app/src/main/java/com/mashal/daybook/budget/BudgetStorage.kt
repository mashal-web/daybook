package com.mashal.daybook.budget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Offline-first persistence. Corrupt data throws instead of silently becoming an empty list. */
object BudgetStorage {
    private const val PREFS = "daybook_budget_v1"
    private const val TRANSACTIONS = "transactions_v1"
    private const val CATEGORIES = "categories_v1"

    fun loadTransactions(context: Context): List<BudgetTransaction> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(TRANSACTIONS, "[]") ?: "[]"
        val array = JSONArray(raw)
        return List(array.length()) { i ->
            val item = array.getJSONObject(i)
            BudgetTransaction(
                id = item.getString("id"), type = BudgetTransactionType.valueOf(item.getString("type")),
                amountMinor = item.getLong("amountMinor"), currencyCode = item.optString("currencyCode", "PKR"),
                date = LocalDate.parse(item.getString("date")), categoryId = item.optString("categoryId").takeIf(String::isNotBlank),
                accountId = item.optString("accountId").takeIf(String::isNotBlank),
                fromAccountId = item.optString("fromAccountId").takeIf(String::isNotBlank),
                toAccountId = item.optString("toAccountId").takeIf(String::isNotBlank),
                relatedTransactionId = item.optString("relatedTransactionId").takeIf(String::isNotBlank),
                note = item.optString("note")
            )
        }
    }

    fun saveTransactions(context: Context, values: List<BudgetTransaction>) {
        val array = JSONArray()
        values.forEach { value -> array.put(JSONObject().apply {
            put("id", value.id); put("type", value.type.name); put("amountMinor", value.amountMinor)
            put("currencyCode", value.currencyCode); put("date", value.date.toString())
            put("categoryId", value.categoryId); put("accountId", value.accountId)
            put("fromAccountId", value.fromAccountId); put("toAccountId", value.toAccountId)
            put("relatedTransactionId", value.relatedTransactionId); put("note", value.note)
        }) }
        check(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(TRANSACTIONS, array.toString()).commit())
    }

    fun loadCategories(context: Context): List<BudgetCategory> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(CATEGORIES, null) ?: return defaultCategories()
        val array = JSONArray(raw)
        return List(array.length()) { i ->
            val item = array.getJSONObject(i)
            BudgetCategory(item.getString("id"), item.getString("name"), BudgetCategoryType.valueOf(item.getString("type")), item.optBoolean("isArchived", false))
        }
    }

    fun saveCategories(context: Context, values: List<BudgetCategory>) {
        val array = JSONArray()
        values.forEach { value -> array.put(JSONObject().apply {
            put("id", value.id); put("name", value.name); put("type", value.type.name); put("isArchived", value.isArchived)
        }) }
        check(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(CATEGORIES, array.toString()).commit())
    }

    fun defaultCategories() = listOf(
        BudgetCategory("salary", "Salary", BudgetCategoryType.INCOME),
        BudgetCategory("other_income", "Other income", BudgetCategoryType.INCOME),
        BudgetCategory("food", "Food", BudgetCategoryType.EXPENSE),
        BudgetCategory("transport", "Transport", BudgetCategoryType.EXPENSE),
        BudgetCategory("education", "Education", BudgetCategoryType.EXPENSE),
        BudgetCategory("bills", "Bills", BudgetCategoryType.EXPENSE),
        BudgetCategory("health", "Health", BudgetCategoryType.EXPENSE),
        BudgetCategory("personal", "Personal", BudgetCategoryType.EXPENSE),
        BudgetCategory("other_expense", "Other", BudgetCategoryType.EXPENSE)
    )
}
