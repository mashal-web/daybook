package com.mashal.daybook.budget

import java.math.BigDecimal
import java.time.format.DateTimeFormatter

/** Deterministic CSV export; amounts retain their exact two-decimal currency representation. */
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
                    safeText(tx.currencyCode),
                    safeText(tx.categoryId?.let { categoryNames[it] ?: it }.orEmpty()),
                    safeText(tx.accountId?.let { accountNames[it] ?: it }.orEmpty()),
                    safeText(tx.fromAccountId?.let { accountNames[it] ?: it }.orEmpty()),
                    safeText(tx.toAccountId?.let { accountNames[it] ?: it }.orEmpty()),
                    safeText(tx.relatedTransactionId.orEmpty()),
                    safeText(tx.note)
                )
            }
        return (listOf(columns) + rows).joinToString("\r\n") { row ->
            row.joinToString(",") { escape(it) }
        } + "\r\n"
    }

    /**
     * Prefix user-controlled text that spreadsheet programs may interpret as formulas.
     * Numeric/date/type columns remain machine-readable and are not prefixed.
     */
    private fun safeText(value: String): String {
        val firstMeaningful = value.firstOrNull { it != ' ' && it != '\\t' }
        return if (firstMeaningful == '=' || firstMeaningful == '+' ||
            firstMeaningful == '-' || firstMeaningful == '@' ||
            firstMeaningful == '\\t' || firstMeaningful == '\\r') {
            "'$value"
        } else {
            value
        }
    }

    private fun escape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\r' || it == '\n' }
        return if (needsQuotes) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }
}
