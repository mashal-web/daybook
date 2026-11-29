package com.mashal.daybook.budget

import java.math.BigDecimal
import java.time.format.DateTimeFormatter

/**
 * Deterministic, spreadsheet-friendly CSV export of budget transactions.
 * Values are rendered as decimal major currency units; raw minor units are never rounded.
 */
object BudgetCsv {
    private val columns = listOf(
        "Date", "Type", "Amount", "Currency", "Category", "Account",
        "From account", "To account", "Related transaction ID", "Note"
    )

    fun export(
        transactions: List<BudgetTransaction>,
        categories: List<BudgetCategory>,
        accounts: List<BudgetAccount>
    ): String {
        val categoryNames = categories.associate { it.id to it.name }
        val accountNames = accounts.associate { it.id to it.name }
        val rows = transactions.sortedWith(compareBy<BudgetTransaction> { it.date }.thenBy { it.id })
            .map { tx ->
                listOf(
                    tx.date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                    tx.type.name,
                    BigDecimal.valueOf(tx.amountMinor, 2).toPlainString(),
                    tx.currencyCode,
                    tx.categoryId?.let { categoryNames[it] ?: it }.orEmpty(),
                    tx.accountId?.let { accountNames[it] ?: it }.orEmpty(),
                    tx.fromAccountId?.let { accountNames[it] ?: it }.orEmpty(),
                    tx.toAccountId?.let { accountNames[it] ?: it }.orEmpty(),
                    tx.relatedTransactionId.orEmpty(),
                    tx.note
                )
            }
        return (listOf(columns) + rows).joinToString("\\r\\n") { row ->
            row.joinToString(",") { escape(it) }
        } + "\\r\\n"
    }

    private fun escape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\\r' || it == '\\n' }
        return if (needsQuotes) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }
}
