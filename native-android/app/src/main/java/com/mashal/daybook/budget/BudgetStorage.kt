package com.mashal.daybook.budget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth

/** Offline-first preference storage. Invalid JSON/model data throws; it is never replaced with empty data. */
object BudgetStorage {
    private const val PREFS = "daybook_budget_v1"
    private const val TRANSACTIONS = "transactions_v1"
    private const val CATEGORIES = "categories_v1"
    private const val ACCOUNTS = "accounts_v1"
    private const val LIMITS = "category_budgets_v1"
    private const val RECURRING = "recurring_v1"
    private const val GOALS = "savings_goals_v1"
    private const val MONTHLY_LIMITS = "monthly_budgets_v1"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun read(context: Context, key: String): JSONArray = JSONArray(prefs(context).getString(key, "[]") ?: "[]")
    private fun write(context: Context, key: String, array: JSONArray) {
        check(prefs(context).edit().putString(key, array.toString()).commit()) { "Could not save budget data." }
    }
    private fun JSONArray.objects(block: (JSONObject) -> Unit) { for (i in 0 until length()) block(getJSONObject(i)) }

    fun loadTransactions(context: Context): List<BudgetTransaction> {
        val array = read(context, TRANSACTIONS)
        val result = mutableListOf<BudgetTransaction>()
        array.objects { item -> result += BudgetTransaction(
            id = item.getString("id"), type = BudgetTransactionType.valueOf(item.getString("type")),
            amountMinor = item.getLong("amountMinor"), currencyCode = item.optString("currencyCode", "PKR"),
            date = LocalDate.parse(item.getString("date")), categoryId = item.optString("categoryId").takeIf(String::isNotBlank),
            accountId = item.optString("accountId").takeIf(String::isNotBlank),
            fromAccountId = item.optString("fromAccountId").takeIf(String::isNotBlank),
            toAccountId = item.optString("toAccountId").takeIf(String::isNotBlank),
            relatedTransactionId = item.optString("relatedTransactionId").takeIf(String::isNotBlank), note = item.optString("note")
        ) }
        require(BudgetCalculator.validateRefunds(result)) { "Budget contains a refund that is invalid or exceeds its original expense." }
        return result
    }
    fun saveTransactions(context: Context, values: List<BudgetTransaction>) {
        require(BudgetCalculator.validateRefunds(values)) { "Refunds must reference an expense and cannot exceed its remaining amount." }
        val array = JSONArray()
        values.forEach { v -> array.put(JSONObject().apply {
            put("id",v.id); put("type",v.type.name); put("amountMinor",v.amountMinor); put("currencyCode",v.currencyCode)
            put("date",v.date.toString()); put("categoryId",v.categoryId); put("accountId",v.accountId)
            put("fromAccountId",v.fromAccountId); put("toAccountId",v.toAccountId)
            put("relatedTransactionId",v.relatedTransactionId); put("note",v.note)
        }) }
        write(context, TRANSACTIONS, array)
    }
    fun loadCategories(context: Context): List<BudgetCategory> {
        val raw = prefs(context).getString(CATEGORIES, null) ?: return defaultCategories()
        val array = JSONArray(raw); val result = mutableListOf<BudgetCategory>()
        array.objects { result += BudgetCategory(it.getString("id"),it.getString("name"),BudgetCategoryType.valueOf(it.getString("type")),it.optBoolean("isArchived",false)) }
        return result
    }
    fun saveCategories(context: Context, values: List<BudgetCategory>) {
        val a=JSONArray(); values.forEach { v -> a.put(JSONObject().apply { put("id",v.id);put("name",v.name);put("type",v.type.name);put("isArchived",v.isArchived) }) }; write(context,CATEGORIES,a)
    }
    fun loadAccounts(context: Context): List<BudgetAccount> {
        val raw=prefs(context).getString(ACCOUNTS,null) ?: return listOf(BudgetAccount("cash","Cash"))
        val a=JSONArray(raw); val out=mutableListOf<BudgetAccount>()
        a.objects { out += BudgetAccount(it.getString("id"),it.getString("name"),it.optString("currencyCode","PKR"),it.optLong("openingBalanceMinor",0L),it.optBoolean("isArchived",false)) }
        return out
    }
    fun saveAccounts(context: Context, values: List<BudgetAccount>) {
        val a=JSONArray(); values.forEach { v -> a.put(JSONObject().apply { put("id",v.id);put("name",v.name);put("currencyCode",v.currencyCode);put("openingBalanceMinor",v.openingBalanceMinor);put("isArchived",v.isArchived) }) }; write(context,ACCOUNTS,a)
    }
    fun loadCategoryBudgets(context: Context): List<CategoryBudget> {
        val a=read(context,LIMITS); val out=mutableListOf<CategoryBudget>()
        a.objects { out += CategoryBudget(it.getString("id"),it.getString("categoryId"),YearMonth.parse(it.getString("period")),it.getLong("limitMinor"),it.optBoolean("rolloverEnabled",false),it.optLong("openingRolloverMinor",0L),it.optString("currencyCode","PKR")) }
        return out
    }
    fun saveCategoryBudgets(context: Context, values: List<CategoryBudget>) {
        val a=JSONArray(); values.forEach { v -> a.put(JSONObject().apply { put("id",v.id);put("categoryId",v.categoryId);put("period",v.period.toString());put("limitMinor",v.limitMinor);put("rolloverEnabled",v.rolloverEnabled);put("openingRolloverMinor",v.openingRolloverMinor);put("currencyCode",v.currencyCode) }) }; write(context,LIMITS,a)
    }
    fun loadRecurring(context: Context): List<RecurringBudgetTransaction> {
        val a=read(context,RECURRING); val out=mutableListOf<RecurringBudgetTransaction>()
        a.objects { out += RecurringBudgetTransaction(it.getString("id"),BudgetTransactionType.valueOf(it.getString("type")),it.getLong("amountMinor"),it.optString("currencyCode","PKR"),it.optString("categoryId"),RecurrenceFrequency.valueOf(it.getString("frequency")),LocalDate.parse(it.getString("startsOn")),it.optString("endsOn").takeIf(String::isNotBlank)?.let(LocalDate::parse),LocalDate.parse(it.getString("nextDueDate")),it.optBoolean("isActive",true),it.optString("accountId","cash")) }
        return out
    }
    fun saveRecurring(context: Context, values: List<RecurringBudgetTransaction>) {
        val a=JSONArray(); values.forEach { v -> a.put(JSONObject().apply { put("id",v.id);put("type",v.type.name);put("amountMinor",v.amountMinor);put("currencyCode",v.currencyCode);put("categoryId",v.categoryId);put("frequency",v.frequency.name);put("startsOn",v.startsOn.toString());put("endsOn",v.endsOn?.toString());put("nextDueDate",v.nextDueDate.toString());put("isActive",v.isActive);put("accountId",v.accountId) }) }; write(context,RECURRING,a)
    }
    fun loadMonthlyBudgets(context: Context): List<MonthlyBudgetLimit> {
        val a = read(context, MONTHLY_LIMITS); val out = mutableListOf<MonthlyBudgetLimit>()
        a.objects { out += MonthlyBudgetLimit(it.getString("id"), YearMonth.parse(it.getString("period")),
            it.getLong("limitMinor"), it.optBoolean("rolloverEnabled", false),
            it.optLong("openingRolloverMinor", 0L), it.optString("currencyCode", "PKR")) }
        return out
    }
    fun saveMonthlyBudgets(context: Context, values: List<MonthlyBudgetLimit>) {
        val a = JSONArray()
        values.forEach { v -> a.put(JSONObject().apply {
            put("id", v.id); put("period", v.period.toString()); put("limitMinor", v.limitMinor)
            put("rolloverEnabled", v.rolloverEnabled); put("openingRolloverMinor", v.openingRolloverMinor)
            put("currencyCode", v.currencyCode)
        }) }
        write(context, MONTHLY_LIMITS, a)
    }
    fun loadSavingsGoals(context: Context): List<SavingsGoal> {
        val a=read(context,GOALS); val out=mutableListOf<SavingsGoal>()
        a.objects { out += SavingsGoal(it.getString("id"),it.getString("title"),it.getLong("targetMinor"),it.optLong("savedMinor",0L),it.optString("currencyCode","PKR"),it.optString("targetDate").takeIf(String::isNotBlank)?.let(LocalDate::parse)) }
        return out
    }
    fun saveSavingsGoals(context: Context, values: List<SavingsGoal>) {
        val a=JSONArray(); values.forEach { v -> a.put(JSONObject().apply { put("id",v.id);put("title",v.title);put("targetMinor",v.targetMinor);put("savedMinor",v.savedMinor);put("currencyCode",v.currencyCode);put("targetDate",v.targetDate?.toString()) }) }; write(context,GOALS,a)
    }

    fun defaultCategories() = listOf(
        BudgetCategory("salary","Salary",BudgetCategoryType.INCOME), BudgetCategory("other_income","Other income",BudgetCategoryType.INCOME),
        BudgetCategory("food","Food",BudgetCategoryType.EXPENSE), BudgetCategory("transport","Transport",BudgetCategoryType.EXPENSE),
        BudgetCategory("education","Education",BudgetCategoryType.EXPENSE), BudgetCategory("bills","Bills",BudgetCategoryType.EXPENSE),
        BudgetCategory("health","Health",BudgetCategoryType.EXPENSE), BudgetCategory("personal","Personal",BudgetCategoryType.EXPENSE),
        BudgetCategory("other_expense","Other",BudgetCategoryType.EXPENSE)
    )
}
