package com.mashal.daybook.ui

import android.app.Activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mashal.daybook.budget.BudgetAccount
import com.mashal.daybook.budget.BudgetCalculator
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
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import java.util.UUID

@Composable
fun BudgetScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val transactionLoad = remember { runCatching { BudgetStorage.loadTransactions(context) } }
    val categoryLoad = remember { runCatching { BudgetStorage.loadCategories(context) } }
    val accountLoad = remember { runCatching { BudgetStorage.loadAccounts(context) } }
    val limitLoad = remember { runCatching { BudgetStorage.loadCategoryBudgets(context) } }
    val goalLoad = remember { runCatching { BudgetStorage.loadSavingsGoals(context) } }
    val monthlyLimitLoad = remember { runCatching { BudgetStorage.loadMonthlyBudgets(context) } }
    val recurringLoad = remember { runCatching { BudgetStorage.loadRecurring(context) } }
    val transactions = remember { mutableStateListOf<BudgetTransaction>().apply { addAll(transactionLoad.getOrDefault(emptyList())) } }
    val categories = remember { mutableStateListOf<BudgetCategory>().apply { addAll(categoryLoad.getOrDefault(BudgetStorage.defaultCategories())) } }
    val accounts = remember { mutableStateListOf<BudgetAccount>().apply { addAll(accountLoad.getOrDefault(listOf(BudgetAccount("cash", "Cash")))) } }
    val limits = remember { mutableStateListOf<CategoryBudget>().apply { addAll(limitLoad.getOrDefault(emptyList())) } }
    val goals = remember { mutableStateListOf<SavingsGoal>().apply { addAll(goalLoad.getOrDefault(emptyList())) } }
    val monthlyLimits = remember { mutableStateListOf<MonthlyBudgetLimit>().apply { addAll(monthlyLimitLoad.getOrDefault(emptyList())) } }
    val recurring = remember { mutableStateListOf<RecurringBudgetTransaction>().apply { addAll(recurringLoad.getOrDefault(emptyList())) } }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<BudgetTransaction?>(null) }
    var confirmDelete by remember { mutableStateOf<BudgetTransaction?>(null) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var transactionQuery by remember { mutableStateOf("") }
    var showLimitDialog by remember { mutableStateOf(false) }
    var showMonthlyLimitDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showRecurringDialog by remember { mutableStateOf(false) }
    var editingRecurring by remember { mutableStateOf<RecurringBudgetTransaction?>(null) }
    var goalToAdjust by remember { mutableStateOf<SavingsGoal?>(null) }
    var goalToDelete by remember { mutableStateOf<SavingsGoal?>(null) }
    var recurringToDelete by remember { mutableStateOf<RecurringBudgetTransaction?>(null) }
    var saveError by remember { mutableStateOf<String?>(null) }
    val loadError = listOf(transactionLoad, categoryLoad, accountLoad, limitLoad, goalLoad, recurringLoad, monthlyLimitLoad)
        .firstNotNullOfOrNull { it.exceptionOrNull()?.message }
    if (loadError != null) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Budget data unavailable", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Daybook could not read saved budget data. Editing is disabled to protect your existing records. Restore a known-good backup before continuing. Details: $loadError",
                color = MaterialTheme.colorScheme.error
            )
            Button(onClick = { (context as? Activity)?.recreate() }) { Text("Retry") }
        }
        return
    }
    val monthly = transactions.filter { YearMonth.from(it.date) == month }
    val summary = BudgetCalculator.monthlySummary(monthly, month)
    val balances = BudgetCalculator.accountBalances(accounts, transactions)

    fun persistTransactions(values: List<BudgetTransaction>, closeEditor: Boolean = false) {
        runCatching { BudgetStorage.saveTransactions(context, values) }.onSuccess {
            transactions.clear(); transactions.addAll(values); saveError = null
            if (closeEditor) { showEditor = false; editing = null }
        }.onFailure { saveError = "Save failed: ${it.message ?: "unknown error"}" }
    }

    Scaffold(modifier = modifier, floatingActionButton = {
        if (loadError == null) FloatingActionButton(onClick = { editing = null; showEditor = true }) {
            Icon(Icons.Outlined.Add, contentDescription = "Add transaction")
        }
    }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp).testTag("budget-list"),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Budget", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Your money, accounts and monthly limits.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(month.month.name.lowercase().replaceFirstChar { it.uppercase() } + " " + month.year,
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Row {
                        TextButton(onClick = { month = month.minusMonths(1) }) { Text("‹") }
                        TextButton(onClick = { month = month.plusMonths(1) }) { Text("›") }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Net cash flow")
                        Text(money(summary.netCashFlowMinor), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                        Text("Transfers are excluded; refunds reduce net spending.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MoneyCard("Income", summary.incomeMinor, Modifier.weight(1f), true)
                    MoneyCard("Net expenses", summary.netExpenseMinor, Modifier.weight(1f), false)
                }
            }
            item {
                SectionHeader("Monthly spending limit") { showMonthlyLimitDialog = true }
                val monthlyLimit = monthlyLimits.firstOrNull { it.period == month }
                if (monthlyLimit == null) {
                    Text("No monthly limit set.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val remaining = BudgetCalculator.monthlyBudgetAvailable(transactions, monthlyLimit, monthlyLimits.toList())
                    val allowance = summary.netExpenseMinor + remaining
                    Text("${money(summary.netExpenseMinor)} spent of ${money(allowance)}")
                    Text(if (remaining >= 0L) "${money(remaining)} remaining" else "${money(-remaining)} over budget",
                        color = if (remaining < 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = {
                        val updated = monthlyLimits.filterNot { it.period == month }
                        runCatching { BudgetStorage.saveMonthlyBudgets(context, updated) }.onSuccess {
                            monthlyLimits.clear(); monthlyLimits.addAll(updated)
                        }.onFailure { saveError = "Monthly limit removal failed: ${it.message}" }
                    }) { Text("Remove monthly limit") }
                }
            }
            item {
                SectionHeader("Accounts") { showAccountDialog = true }
                balances.forEach { balance ->
                    val account = accounts.firstOrNull { it.id == balance.accountId }
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(account?.name ?: balance.accountId)
                            if (account?.isArchived == true) Text("Archived", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(money(balance.balanceMinor), fontWeight = FontWeight.SemiBold)
                        if (account != null && !account.isArchived) TextButton(enabled = accounts.count { !it.isArchived } > 1, onClick = {
                            val updated = accounts.map { if (it.id == account.id) it.copy(isArchived = true) else it }
                            runCatching { BudgetStorage.saveAccounts(context, updated) }.onSuccess {
                                accounts.clear(); accounts.addAll(updated)
                            }.onFailure { saveError = "Account update failed: ${it.message}" }
                        }) { Text("Archive") }
                    }
                }
                Text("Transfers change account balances but are not income or expenses.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                SectionHeader("Categories") { showCategoryDialog = true }
                categories.forEach { category ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(category.name, fontWeight = FontWeight.Medium)
                            Text(category.type.name.lowercase().replaceFirstChar { it.uppercase() } + if (category.isArchived) " · Archived" else "",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(enabled = !category.isArchived, onClick = {
                            val updated = categories.map { if (it.id == category.id) it.copy(isArchived = true) else it }
                            runCatching { BudgetStorage.saveCategories(context, updated) }.onSuccess {
                                categories.clear(); categories.addAll(updated)
                            }.onFailure { saveError = "Category update failed: ${it.message}" }
                        }) { Text(if (category.isArchived) "Archived" else "Archive") }
                    }
                }
            }
            item {
                SectionHeader("Category limits · ${month.month.name.lowercase().replaceFirstChar { it.uppercase() }}") { showLimitDialog = true }
                val currentLimits = limits.filter { it.period == month }
                if (currentLimits.isEmpty()) Text("No category limits set for this month.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                currentLimits.forEach { limit ->
                    val result = BudgetCalculator.categorySummary(transactions, limit, limits.toList())
                    val name = categories.firstOrNull { it.id == limit.categoryId }?.name ?: limit.categoryId
                    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(name, fontWeight = FontWeight.SemiBold)
                            Text(if (result.isOverBudget) "${money(-result.availableMinor)} over" else "${money(result.availableMinor)} left",
                                color = if (result.isOverBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                        }
                        Text("${money(result.spentMinor)} spent of ${money(limit.limitMinor + result.rolloverMinor)}",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = {
                            val updated = limits.filterNot { it.id == limit.id }
                            runCatching { BudgetStorage.saveCategoryBudgets(context, updated) }.onSuccess {
                                limits.clear(); limits.addAll(updated)
                            }.onFailure { saveError = "Category limit removal failed: ${it.message}" }
                        }) { Text("Remove limit") }
                    }
                }
            }
            item {
                SectionHeader("Savings goals") { showGoalDialog = true }
                if (goals.isEmpty()) Text("Create a savings goal to track progress.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(goals, key = { "goal-${it.id}" }) { goal ->
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(goal.title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            IconButton(onClick = { goalToDelete = goal }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete savings goal") }
                        }
                        Text("${goal.progressPercent}% · ${money(goal.savedMinor)} saved · ${money(goal.remainingMinor)} remaining")
                        TextButton(onClick = { goalToAdjust = goal }) { Text("Add / withdraw") }
                    }
                }
            }
            item {
                SectionHeader("Recurring rules") { editingRecurring = null; showRecurringDialog = true }
                TextButton(onClick = {
                    val generated = recurring.flatMap { rule ->
                        BudgetCalculator.recurringOccurrences(rule, rule.nextDueDate, LocalDate.now())
                    }
                    val existingIds = transactions.map { it.id }.toSet()
                    val additions = generated.filterNot { it.id in existingIds }
                    if (additions.isNotEmpty()) persistTransactions(additions + transactions.toList())
                    saveError = if (additions.isEmpty()) "No new recurring transactions are due." else "Added ${additions.size} recurring transaction(s)."
                }) { Text("Generate due transactions") }
                if (recurring.isEmpty()) Text("No recurring income or expenses configured.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(recurring, key = { "recurring-${it.id}" }) { rule ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${rule.type.name.lowercase().replaceFirstChar { it.uppercase() }} · ${money(rule.amountMinor)}", fontWeight = FontWeight.SemiBold)
                        Text("${rule.frequency.name.lowercase()} · next ${rule.nextDueDate}", style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { editingRecurring = rule; showRecurringDialog = true }) { Text("Edit") }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            val updated = recurring.map { if (it.id == rule.id) it.copy(isActive = !it.isActive) else it }
                            runCatching { BudgetStorage.saveRecurring(context, updated) }.onSuccess { recurring.clear(); recurring.addAll(updated) }
                                .onFailure { saveError = "Recurring rule update failed: ${it.message}" }
                        }) { Text(if (rule.isActive) "Pause" else "Resume") }
                        IconButton(onClick = { recurringToDelete = rule }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete recurring rule")
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Transactions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${monthly.size} records", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(transactionQuery, { transactionQuery = it }, label = { Text("Search category, note or type") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            if (loadError != null) item {
                Text("Saved budget data could not be read. Existing data has not been overwritten. Recover it from a backup before editing. Details: $loadError",
                    color = MaterialTheme.colorScheme.error)
            }
            if (saveError != null) item { Text(saveError!!, color = MaterialTheme.colorScheme.error) }
            val visible = monthly.filter { tx ->
                val categoryName = categories.firstOrNull { it.id == tx.categoryId }?.name.orEmpty()
                transactionQuery.isBlank() || tx.note.contains(transactionQuery, true) ||
                    categoryName.contains(transactionQuery, true) || tx.type.name.contains(transactionQuery, true)
            }.sortedByDescending { it.date }
            if (visible.isEmpty()) item { Text("No transactions this month. Use + to add income or spending.") }
            items(visible, key = { it.id }) { tx ->
                val category = categories.firstOrNull { it.id == tx.categoryId }?.name ?: if (tx.type == BudgetTransactionType.TRANSFER) "Transfer" else "Other"
                Card(shape = RoundedCornerShape(16.dp)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (tx.type == BudgetTransactionType.INCOME) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                            contentDescription = null, tint = if (tx.type == BudgetTransactionType.INCOME) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                        Column(Modifier.weight(1f).padding(start = 8.dp)) {
                            Text(category, fontWeight = FontWeight.SemiBold)
                            Text(tx.date.toString() + if (tx.note.isBlank()) "" else " · " + tx.note,
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text((if (tx.type == BudgetTransactionType.INCOME) "+" else "−") + money(tx.amountMinor), fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = { editing = tx; showEditor = true }) { Text("Edit") }
                        IconButton(onClick = { confirmDelete = tx }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete transaction") }
                    }
                }
            }
        }
    }

    if (showEditor && loadError == null) TransactionDialog(categories.toList(), accounts.toList(), transactions.toList(), editing,
        onDismiss = { showEditor = false; editing = null }) { tx ->
        val updated = if (editing == null) listOf(tx) + transactions.toList()
            else transactions.map { if (it.id == tx.id) tx else it }
        persistTransactions(updated, closeEditor = true)
        month = YearMonth.from(tx.date)
    }
    confirmDelete?.let { target ->
        AlertDialog(onDismissRequest = { confirmDelete = null }, title = { Text("Delete transaction?") },
            text = {
                val linkedRefunds = transactions.filter { it.type == BudgetTransactionType.REFUND && it.relatedTransactionId == target.id }
                Text(if (target.type == BudgetTransactionType.EXPENSE && linkedRefunds.isNotEmpty())
                    "This expense has ${linkedRefunds.size} linked refund(s). Delete those refunds first to preserve budget history."
                    else "This permanently removes this transaction from the local budget history.")
            },
            confirmButton = {
                val hasLinkedRefunds = target.type == BudgetTransactionType.EXPENSE &&
                    transactions.any { it.type == BudgetTransactionType.REFUND && it.relatedTransactionId == target.id }
                Button(enabled = !hasLinkedRefunds, onClick = {
                    persistTransactions(transactions.filterNot { it.id == target.id })
                    confirmDelete = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } })
    }
    if (showCategoryDialog) CategoryDialog(onDismiss = { showCategoryDialog = false }) { name, type ->
        val duplicate = categories.any { it.name.equals(name, ignoreCase = true) && it.type == type }
        if (duplicate) saveError = "A category with this name already exists."
        else {
            val updated = categories.toList() + BudgetCategory(UUID.randomUUID().toString(), name, type)
            runCatching { BudgetStorage.saveCategories(context, updated) }.onSuccess {
                categories.clear(); categories.addAll(updated); showCategoryDialog = false; saveError = null
            }.onFailure { saveError = "Category save failed: ${it.message}" }
        }
    }
    if (showAccountDialog) AccountDialog(accounts.toList(), onDismiss = { showAccountDialog = false }) { account ->
        val updated = accounts.toList() + account
        runCatching { BudgetStorage.saveAccounts(context, updated) }.onSuccess { accounts.clear(); accounts.addAll(updated); showAccountDialog = false }
            .onFailure { saveError = "Account save failed: ${it.message}" }
    }
    if (showMonthlyLimitDialog) MonthlyLimitDialog(month, monthlyLimits.firstOrNull { it.period == month },
        onDismiss = { showMonthlyLimitDialog = false }) { limit ->
        val updated = monthlyLimits.filterNot { it.period == month } + limit
        runCatching { BudgetStorage.saveMonthlyBudgets(context, updated) }.onSuccess {
            monthlyLimits.clear(); monthlyLimits.addAll(updated); showMonthlyLimitDialog = false
        }.onFailure { saveError = "Monthly limit save failed: ${it.message}" }
    }
    if (showLimitDialog) LimitDialog(categories.toList(), month, onDismiss = { showLimitDialog = false }) { category, amount, rollover ->
        val id = "${category}-${month}"
        val updated = limits.filterNot { it.id == id } + CategoryBudget(id, category, month, amount, rollover)
        runCatching { BudgetStorage.saveCategoryBudgets(context, updated) }.onSuccess { limits.clear(); limits.addAll(updated); showLimitDialog = false }
            .onFailure { saveError = "Limit save failed: ${it.message}" }
    }
    if (showGoalDialog) GoalDialog(onDismiss = { showGoalDialog = false }) { goal ->
        val updated = goals.toList() + goal
        runCatching { BudgetStorage.saveSavingsGoals(context, updated) }.onSuccess { goals.clear(); goals.addAll(updated); showGoalDialog = false }
            .onFailure { saveError = "Goal save failed: ${it.message}" }
    }
    if (showRecurringDialog) RecurringDialog(categories.toList(), editingRecurring, onDismiss = { showRecurringDialog = false; editingRecurring = null }) { rule ->
        val updated = if (editingRecurring == null) recurring.toList() + rule
            else recurring.map { if (it.id == rule.id) rule else it }
        runCatching { BudgetStorage.saveRecurring(context, updated) }.onSuccess {
            recurring.clear(); recurring.addAll(updated); showRecurringDialog = false; editingRecurring = null
        }
            .onFailure { saveError = "Recurring rule save failed: ${it.message}" }
    }
    goalToDelete?.let { goal ->
        AlertDialog(onDismissRequest = { goalToDelete = null }, title = { Text("Delete savings goal?") },
            text = { Text("This removes the goal and its saved progress from this device.") },
            confirmButton = { Button(onClick = {
                val updated = goals.filterNot { it.id == goal.id }
                runCatching { BudgetStorage.saveSavingsGoals(context, updated) }.onSuccess {
                    goals.clear(); goals.addAll(updated); goalToDelete = null
                }.onFailure { saveError = "Goal deletion failed: ${it.message}" }
            }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { goalToDelete = null }) { Text("Cancel") } })
    }
    recurringToDelete?.let { rule ->
        AlertDialog(onDismissRequest = { recurringToDelete = null }, title = { Text("Delete recurring rule?") },
            text = { Text("This removes the rule. Transactions already generated from it will remain in your history.") },
            confirmButton = { Button(onClick = {
                val updated = recurring.filterNot { it.id == rule.id }
                runCatching { BudgetStorage.saveRecurring(context, updated) }.onSuccess {
                    recurring.clear(); recurring.addAll(updated); recurringToDelete = null
                }.onFailure { saveError = "Recurring rule deletion failed: ${it.message}" }
            }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { recurringToDelete = null }) { Text("Cancel") } })
    }
    goalToAdjust?.let { goal ->
        GoalAdjustmentDialog(goal, onDismiss = { goalToAdjust = null }) { delta ->
            val updated = goals.map { if (it.id == goal.id) it.copy(savedMinor = (it.savedMinor + delta).coerceAtLeast(0L)) else it }
            runCatching { BudgetStorage.saveSavingsGoals(context, updated) }.onSuccess {
                goals.clear(); goals.addAll(updated); goalToAdjust = null
            }.onFailure { saveError = "Goal update failed: ${it.message}" }
        }
    }
}

@Composable
private fun SectionHeader(title: String, onAdd: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        TextButton(onClick = onAdd) { Text("Add") }
    }
}

@Composable
private fun MoneyCard(title: String, amount: Long, modifier: Modifier, positive: Boolean) {
    Card(modifier, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(money(amount), fontWeight = FontWeight.Bold,
                color = if (positive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun TransactionDialog(
    categories: List<BudgetCategory>, accounts: List<BudgetAccount>,
    existingTransactions: List<BudgetTransaction>, initial: BudgetTransaction?,
    onDismiss: () -> Unit, onSave: (BudgetTransaction) -> Unit
) {
    var type by remember { mutableStateOf(initial?.type ?: BudgetTransactionType.EXPENSE) }
    var amountText by remember { mutableStateOf(initial?.let { BigDecimal.valueOf(it.amountMinor).movePointLeft(2).toPlainString() } ?: "") }
    var categoryId by remember { mutableStateOf(initial?.categoryId ?: "food") }
    var accountId by remember { mutableStateOf(initial?.accountId ?: accounts.firstOrNull()?.id.orEmpty()) }
    var fromAccountId by remember { mutableStateOf(initial?.fromAccountId ?: accounts.firstOrNull()?.id.orEmpty()) }
    var toAccountId by remember { mutableStateOf(initial?.toAccountId ?: accounts.firstOrNull { it.id != fromAccountId }?.id.orEmpty()) }
    var relatedId by remember { mutableStateOf(initial?.relatedTransactionId.orEmpty()) }
    var dateText by remember { mutableStateOf(initial?.date?.toString() ?: LocalDate.now().toString()) }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    val available = categories.filter { !it.isArchived && it.type == if (type == BudgetTransactionType.INCOME) BudgetCategoryType.INCOME else BudgetCategoryType.EXPENSE }
    if (available.none { it.id == categoryId }) categoryId = available.firstOrNull()?.id.orEmpty()
    val activeAccounts = accounts.filter { !it.isArchived }
    val refundable = existingTransactions.filter { it.type == BudgetTransactionType.EXPENSE }
    if (refundable.none { it.id == relatedId }) relatedId = refundable.firstOrNull()?.id.orEmpty()
    val amount = runCatching { BigDecimal(amountText).movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact() }.getOrNull()
    val date = runCatching { LocalDate.parse(dateText) }.getOrNull()
    val validDetails = when (type) {
        BudgetTransactionType.TRANSFER -> fromAccountId.isNotBlank() && toAccountId.isNotBlank() && fromAccountId != toAccountId
        BudgetTransactionType.EXPENSE -> {
            val alreadyRefunded = existingTransactions.filter {
                it.type == BudgetTransactionType.REFUND && it.relatedTransactionId == initial?.id
            }.sumOf { it.amountMinor }
            categoryId.isNotBlank() && accountId.isNotBlank() && amount != null && amount >= alreadyRefunded
        }
        BudgetTransactionType.REFUND -> {
            val original = refundable.firstOrNull { it.id == relatedId }
            val alreadyRefunded = existingTransactions.filter {
                it.type == BudgetTransactionType.REFUND && it.relatedTransactionId == relatedId && it.id != initial?.id
            }.sumOf { it.amountMinor }
            original != null && accountId == original.accountId && categoryId.isNotBlank() &&
                date != null && !date.isBefore(original.date) && amount != null &&
                amount <= (original.amountMinor - alreadyRefunded).coerceAtLeast(0L)
        }
        else -> categoryId.isNotBlank() && accountId.isNotBlank()
    }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (initial == null) "Add transaction" else "Edit transaction") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(BudgetTransactionType.EXPENSE, BudgetTransactionType.INCOME, BudgetTransactionType.TRANSFER, BudgetTransactionType.REFUND)
                .chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        row.forEach { option ->
                            FilterChip(type == option, { type = option },
                                label = { Text(option.name.lowercase().replaceFirstChar { it.uppercase() }) })
                        }
                    }
                }
            OutlinedTextField(amountText, { amountText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(12) },
                label = { Text("Amount in PKR") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (type == BudgetTransactionType.TRANSFER) {
                Text("From account")
                activeAccounts.forEach { a -> FilterChip(fromAccountId == a.id, { fromAccountId = a.id }, label = { Text(a.name) }) }
                Text("To account")
                activeAccounts.filter { it.id != fromAccountId }.forEach { a ->
                    FilterChip(toAccountId == a.id, { toAccountId = a.id }, label = { Text(a.name) })
                }
            } else {
                Text("Category")
                available.chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    row.forEach { category -> FilterChip(categoryId == category.id, { categoryId = category.id }, label = { Text(category.name) }) }
                } }
                Text("Account")
                activeAccounts.forEach { a -> FilterChip(accountId == a.id, { accountId = a.id }, label = { Text(a.name) }) }
                if (type == BudgetTransactionType.REFUND) {
                    Text("Original expense")
                    refundable.forEach { expense ->
                        FilterChip(relatedId == expense.id, { relatedId = expense.id; accountId = expense.accountId.orEmpty() },
                            label = { Text("${expense.date} · ${money(expense.amountMinor)}") })
                    }
                }
            }
            OutlinedTextField(dateText, { dateText = it.take(10) }, label = { Text("Date (YYYY-MM-DD)") },
                singleLine = true, isError = date == null, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(note, { note = it.take(120) }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (amountText.isNotBlank() && (amount == null || amount <= 0L)) Text("Enter a positive amount with up to two decimal places.", color = MaterialTheme.colorScheme.error)
            if (date == null) Text("Enter a valid date.", color = MaterialTheme.colorScheme.error)
            if (type == BudgetTransactionType.REFUND && refundable.isEmpty()) Text("Add an expense before recording a refund.", color = MaterialTheme.colorScheme.error)
            if (type == BudgetTransactionType.EXPENSE && initial != null) {
                val refunded = existingTransactions.filter { it.type == BudgetTransactionType.REFUND && it.relatedTransactionId == initial.id }.sumOf { it.amountMinor }
                if (amount != null && amount < refunded) Text("Expense amount cannot be lower than its linked refunds.", color = MaterialTheme.colorScheme.error)
            }
        }
    }, confirmButton = {
        Button(enabled = amount != null && amount > 0L && date != null && validDetails,
            onClick = {
                val tx = when (type) {
                    BudgetTransactionType.TRANSFER -> BudgetTransaction(initial?.id ?: UUID.randomUUID().toString(),
                        type, amount!!, "PKR", date!!, fromAccountId = fromAccountId, toAccountId = toAccountId, note = note.trim())
                    BudgetTransactionType.REFUND -> {
                        val original = refundable.first { it.id == relatedId }
                        BudgetTransaction(initial?.id ?: UUID.randomUUID().toString(), type, amount!!, "PKR", date!!,
                            categoryId = original.categoryId, accountId = accountId, relatedTransactionId = relatedId, note = note.trim())
                    }
                    else -> BudgetTransaction(initial?.id ?: UUID.randomUUID().toString(), type, amount!!, "PKR", date!!,
                        categoryId = categoryId, accountId = accountId, note = note.trim())
                }
                onSave(tx)
            }) { Text("Save") }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun CategoryDialog(onDismiss: () -> Unit, onSave: (String, BudgetCategoryType) -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(BudgetCategoryType.EXPENSE) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Add category") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it.take(60) }, label = { Text("Category name") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(type == BudgetCategoryType.EXPENSE, { type = BudgetCategoryType.EXPENSE }, label = { Text("Expense") })
                FilterChip(type == BudgetCategoryType.INCOME, { type = BudgetCategoryType.INCOME }, label = { Text("Income") })
            }
        }
    }, confirmButton = { Button(enabled = name.isNotBlank(), onClick = { onSave(name.trim(), type) }) { Text("Add") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun AccountDialog(accounts: List<BudgetAccount>, onDismiss: () -> Unit, onSave: (BudgetAccount) -> Unit) {
    var name by remember { mutableStateOf("") }
    var opening by remember { mutableStateOf("0") }
    val amount = runCatching { BigDecimal(opening).movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact() }.getOrNull()
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Add account") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it.take(40) }, label = { Text("Account name") })
            OutlinedTextField(opening, { opening = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Opening balance (PKR)") })
        }
    }, confirmButton = { Button(enabled = name.isNotBlank() && amount != null, onClick = {
        onSave(BudgetAccount(UUID.randomUUID().toString(), name.trim(), openingBalanceMinor = amount!!))
    }) { Text("Add") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun MonthlyLimitDialog(
    month: YearMonth, initial: MonthlyBudgetLimit?, onDismiss: () -> Unit, onSave: (MonthlyBudgetLimit) -> Unit
) {
    var amountText by remember { mutableStateOf(initial?.let { BigDecimal.valueOf(it.limitMinor).movePointLeft(2).toPlainString() } ?: "") }
    var rollover by remember { mutableStateOf(initial?.rolloverEnabled ?: false) }
    val amount = runCatching { BigDecimal(amountText).movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact() }.getOrNull()
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Monthly spending limit") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(month.toString())
            OutlinedTextField(amountText, { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Limit in PKR") })
            FilterChip(rollover, { rollover = !rollover }, label = { Text("Enable opening rollover") })
        }
    }, confirmButton = {
        Button(enabled = amount != null && amount >= 0L, onClick = {
            onSave(MonthlyBudgetLimit(initial?.id ?: month.toString(), month, amount!!, rollover,
                initial?.openingRolloverMinor ?: 0L))
        }) { Text("Save limit") }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun LimitDialog(categories: List<BudgetCategory>, month: YearMonth, onDismiss: () -> Unit,
    onSave: (String, Long, Boolean) -> Unit) {
    var category by remember { mutableStateOf(categories.firstOrNull { it.type == BudgetCategoryType.EXPENSE && !it.isArchived }?.id.orEmpty()) }
    var amountText by remember { mutableStateOf("") }
    var rollover by remember { mutableStateOf(false) }
    val amount = runCatching { BigDecimal(amountText).movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact() }.getOrNull()
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Set category limit") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.filter { it.type == BudgetCategoryType.EXPENSE && !it.isArchived }.forEach { c ->
                FilterChip(category == c.id, { category = c.id }, label = { Text(c.name) })
            }
            OutlinedTextField(amountText, { amountText = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Monthly limit (PKR)") })
            FilterChip(rollover, { rollover = !rollover }, label = { Text("Enable rollover") })
            Text(month.toString(), style = MaterialTheme.typography.bodySmall)
        }
    }, confirmButton = { Button(enabled = amount != null && amount >= 0L && category.isNotBlank(),
        onClick = { onSave(category, amount!!, rollover) }) { Text("Save limit") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun GoalAdjustmentDialog(goal: SavingsGoal, onDismiss: () -> Unit, onApply: (Long) -> Unit) {
    var amountText by remember { mutableStateOf("") }
    var withdraw by remember { mutableStateOf(false) }
    val amount = runCatching { BigDecimal(amountText).movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact() }.getOrNull()
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Update ${goal.title}") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(!withdraw, { withdraw = false }, label = { Text("Contribution") })
                FilterChip(withdraw, { withdraw = true }, label = { Text("Withdrawal") })
            }
            OutlinedTextField(amountText, { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Amount (PKR)") })
            Text("Current saved amount: ${money(goal.savedMinor)}")
            if (withdraw && amount != null && amount > goal.savedMinor) Text("Withdrawal exceeds saved amount.", color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = {
        Button(enabled = amount != null && amount > 0L && (!withdraw || amount <= goal.savedMinor),
            onClick = { onApply(if (withdraw) -amount!! else amount!!) }) { Text("Apply") }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun GoalDialog(onDismiss: () -> Unit, onSave: (SavingsGoal) -> Unit) {
    var title by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    val amount = runCatching { BigDecimal(target).movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact() }.getOrNull()
    AlertDialog(onDismissRequest = onDismiss, title = { Text("New savings goal") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(title, { title = it.take(60) }, label = { Text("Goal name") })
            OutlinedTextField(target, { target = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Target amount (PKR)") })
        }
    }, confirmButton = { Button(enabled = title.isNotBlank() && amount != null && amount > 0L,
        onClick = { onSave(SavingsGoal(UUID.randomUUID().toString(), title.trim(), amount!!)) }) { Text("Create") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun RecurringDialog(
    categories: List<BudgetCategory>,
    initial: RecurringBudgetTransaction?,
    onDismiss: () -> Unit,
    onSave: (RecurringBudgetTransaction) -> Unit
) {
    var type by remember(initial?.id) { mutableStateOf(initial?.type ?: BudgetTransactionType.EXPENSE) }
    var amountText by remember(initial?.id) {
        mutableStateOf(initial?.let { BigDecimal.valueOf(it.amountMinor).movePointLeft(2).toPlainString() } ?: "")
    }
    var category by remember(initial?.id) { mutableStateOf(initial?.categoryId ?: "bills") }
    var frequency by remember(initial?.id) { mutableStateOf(initial?.frequency ?: RecurrenceFrequency.MONTHLY) }
    var startText by remember(initial?.id) { mutableStateOf(initial?.startsOn?.toString() ?: LocalDate.now().toString()) }
    var endText by remember(initial?.id) { mutableStateOf(initial?.endsOn?.toString().orEmpty()) }
    val available = categories.filter {
        !it.isArchived && it.type == if (type == BudgetTransactionType.INCOME) BudgetCategoryType.INCOME else BudgetCategoryType.EXPENSE
    }
    if (available.none { it.id == category }) category = available.firstOrNull()?.id.orEmpty()
    val amount = runCatching {
        BigDecimal(amountText).movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact()
    }.getOrNull()
    val start = runCatching { LocalDate.parse(startText) }.getOrNull()
    val end = if (endText.isBlank()) null else runCatching { LocalDate.parse(endText) }.getOrNull()
    val validEnd = endText.isBlank() || (end != null && start != null && !end.isBefore(start))
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Recurring transaction" else "Edit recurring rule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(type == BudgetTransactionType.EXPENSE, { type = BudgetTransactionType.EXPENSE }, label = { Text("Expense") })
                    FilterChip(type == BudgetTransactionType.INCOME, { type = BudgetTransactionType.INCOME }, label = { Text("Income") })
                }
                OutlinedTextField(amountText, { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount (PKR)") })
                available.forEach { c -> FilterChip(category == c.id, { category = c.id }, label = { Text(c.name) }) }
                RecurrenceFrequency.values().forEach { f ->
                    FilterChip(frequency == f, { frequency = f }, label = { Text(f.name.lowercase()) })
                }
                OutlinedTextField(startText, { startText = it.take(10) }, label = { Text("First due date (YYYY-MM-DD)") })
                OutlinedTextField(endText, { endText = it.take(10) }, label = { Text("End date (optional YYYY-MM-DD)") },
                    isError = !validEnd)
                if (!validEnd) Text("End date must be on or after the first due date.", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(enabled = amount != null && amount > 0L && start != null && category.isNotBlank() && validEnd,
                onClick = {
                    val nextDue = if (initial == null || initial.startsOn != start) start!! else initial.nextDueDate
                    onSave(RecurringBudgetTransaction(
                        id = initial?.id ?: UUID.randomUUID().toString(),
                        type = type,
                        amountMinor = amount!!,
                        categoryId = category,
                        frequency = frequency,
                        startsOn = start!!,
                        endsOn = end,
                        nextDueDate = nextDue,
                        isActive = initial?.isActive ?: true,
                        accountId = initial?.accountId ?: "cash"
                    ))
                }) { Text("Save rule") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun money(minor: Long): String =
    "Rs " + String.format(Locale.US, "%,.2f", BigDecimal.valueOf(minor).movePointLeft(2).setScale(2, RoundingMode.HALF_UP))
