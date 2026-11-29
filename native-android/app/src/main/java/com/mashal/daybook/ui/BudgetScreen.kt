package com.mashal.daybook.ui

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mashal.daybook.budget.BudgetCalculator
import com.mashal.daybook.budget.BudgetCategory
import com.mashal.daybook.budget.BudgetCategoryType
import com.mashal.daybook.budget.BudgetStorage
import com.mashal.daybook.budget.BudgetTransaction
import com.mashal.daybook.budget.BudgetTransactionType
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
    val transactions = remember { mutableStateListOf<BudgetTransaction>().apply { addAll(transactionLoad.getOrDefault(emptyList())) } }
    val categories = remember { mutableStateListOf<BudgetCategory>().apply { addAll(categoryLoad.getOrDefault(BudgetStorage.defaultCategories())) } }
    var showEditor by remember { mutableStateOf(false) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var saveError by remember { mutableStateOf<String?>(null) }
    val loadError = transactionLoad.exceptionOrNull()?.message ?: categoryLoad.exceptionOrNull()?.message
    val monthly = transactions.filter { YearMonth.from(it.date) == month }
    val summary = BudgetCalculator.monthlySummary(monthly, month)

    Scaffold(modifier = modifier, floatingActionButton = {
        if (loadError == null) FloatingActionButton(onClick = { showEditor = true }) { Icon(Icons.Outlined.Add, "Add transaction") }
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 18.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)) {
            item {
                Text("Budget", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Track your income and spending.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(month.month.name.lowercase().replaceFirstChar { it.uppercase() } + " " + month.year, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Row {
                        TextButton(onClick = { month = month.minusMonths(1) }) { Text("‹") }
                        TextButton(onClick = { month = month.plusMonths(1) }) { Text("›") }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Net cash flow", style = MaterialTheme.typography.titleMedium)
                        Text(money(summary.netCashFlowMinor), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                        Text("Income minus expenses, including refunds", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MoneyCard("Income", summary.incomeMinor, Modifier.weight(1f), true)
                    MoneyCard("Expenses", summary.netExpenseMinor, Modifier.weight(1f), false)
                }
            }
            item { Text("Transactions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            if (loadError != null) item {
                Text("Saved budget data could not be read. Your original data has been left untouched. Export a backup or recover the file before adding transactions. Details: " + loadError,
                    color = MaterialTheme.colorScheme.error)
            }
            if (saveError != null) item { Text(saveError!!, color = MaterialTheme.colorScheme.error) }
            val visible = monthly.sortedByDescending { it.date }
            if (visible.isEmpty()) item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(20.dp)) {
                        Text("No transactions this month", fontWeight = FontWeight.SemiBold)
                        Text("Use + to add your first income or expense.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else items(visible, key = { it.id }) { tx ->
                val category = categories.firstOrNull { it.id == tx.categoryId }?.name ?: "Other"
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (tx.type == BudgetTransactionType.INCOME) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                            contentDescription = null, tint = if (tx.type == BudgetTransactionType.INCOME) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(category, fontWeight = FontWeight.SemiBold)
                            Text(tx.date.toString() + if (tx.note.isBlank()) "" else " · " + tx.note,
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text((if (tx.type == BudgetTransactionType.INCOME) "+" else "−") + money(tx.amountMinor), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showEditor && loadError == null) TransactionDialog(categories.toList(), onDismiss = { showEditor = false }) { type, amount, category, date, note ->
        val tx = BudgetTransaction(UUID.randomUUID().toString(), type, amount, "PKR", date, category, accountId = "cash", note = note)
        val updated = listOf(tx) + transactions.toList()
        runCatching { BudgetStorage.saveTransactions(context, updated) }.onSuccess {
            transactions.add(0, tx); month = YearMonth.from(date); saveError = null; showEditor = false
        }.onFailure { saveError = "Save failed: " + (it.message ?: "unknown error") }
    }
}

@Composable
private fun MoneyCard(title: String, amount: Long, modifier: Modifier, positive: Boolean) {
    Card(modifier, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(money(amount), fontWeight = FontWeight.Bold,
                color = if (positive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun TransactionDialog(categories: List<BudgetCategory>, onDismiss: () -> Unit,
    onSave: (BudgetTransactionType, Long, String, LocalDate, String) -> Unit) {
    var type by remember { mutableStateOf(BudgetTransactionType.EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf("food") }
    var dateText by remember { mutableStateOf(LocalDate.now().toString()) }
    var note by remember { mutableStateOf("") }
    val available = categories.filter { !it.isArchived && it.type == if (type == BudgetTransactionType.INCOME) BudgetCategoryType.INCOME else BudgetCategoryType.EXPENSE }
    if (available.none { it.id == categoryId }) categoryId = available.firstOrNull()?.id.orEmpty()
    val amount = runCatching { BigDecimal(amountText).movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact() }.getOrNull()
    val date = runCatching { LocalDate.parse(dateText) }.getOrNull()
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Add transaction") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(type == BudgetTransactionType.EXPENSE, { type = BudgetTransactionType.EXPENSE }, label = { Text("Expense") })
                FilterChip(type == BudgetTransactionType.INCOME, { type = BudgetTransactionType.INCOME }, label = { Text("Income") })
            }
            OutlinedTextField(amountText, { amountText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(12) },
                label = { Text("Amount in PKR") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Category", style = MaterialTheme.typography.labelLarge)
            available.chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { category -> FilterChip(categoryId == category.id, { categoryId = category.id }, label = { Text(category.name) }) }
            } }
            OutlinedTextField(dateText, { dateText = it.take(10) }, label = { Text("Date (YYYY-MM-DD)") },
                singleLine = true, isError = date == null, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(note, { note = it.take(120) }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (amountText.isNotBlank() && (amount == null || amount <= 0L)) Text("Enter a positive amount with up to two decimal places.", color = MaterialTheme.colorScheme.error)
            if (date == null) Text("Enter a valid date in YYYY-MM-DD format.", color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = {
        Button(onClick = { onSave(type, amount!!, categoryId, date!!, note.trim()) },
            enabled = amount != null && amount > 0L && date != null && categoryId.isNotBlank()) { Text("Save transaction") }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

private fun money(minor: Long): String {
    val value = BigDecimal.valueOf(minor).movePointLeft(2).setScale(2, RoundingMode.HALF_UP)
    return "Rs " + String.format(Locale.US, "%,.2f", value)
}
