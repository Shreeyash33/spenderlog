package com.example.budgetwidget.data

fun encodeCsv(rows: List<TransactionEntity>): String {
    val sorted = rows.sortedBy { it.timestamp }
    val builder = StringBuilder("timestamp,amount")
    sorted.forEach { row ->
        builder.append('\n')
        builder.append(row.timestamp)
        builder.append(',')
        builder.append(row.amount)
    }
    return builder.toString()
}

data class ParsedCsv(val rows: List<Pair<Long, Double>>, val invalid: Int)

fun decodeCsv(text: String): ParsedCsv {
    val rows = mutableListOf<Pair<Long, Double>>()
    var invalid = 0
    var isFirstLine = true
    for (rawLine in text.split('\n')) {
        val line = rawLine.trim()
        if (line.isEmpty()) continue
        val cells = line.split(',').map { cleanCell(it) }
        if (isFirstLine) {
            isFirstLine = false
            if (cells[0].toLongOrNull() == null) continue
        }
        if (cells.size < 2) {
            invalid++
            continue
        }
        val timestamp = cells[0].toLongOrNull()
        val amount = cells[1].toDoubleOrNull()
        if (timestamp == null || amount == null) {
            invalid++
            continue
        }
        rows.add(timestamp to amount)
    }
    return ParsedCsv(rows = rows, invalid = invalid)
}

private fun cleanCell(cell: String): String {
    var value = cell.trim()
    if (value.length >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
        value = value.substring(1, value.length - 1).trim()
    }
    return value
}
