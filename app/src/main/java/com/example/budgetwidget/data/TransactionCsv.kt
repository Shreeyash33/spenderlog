package com.example.budgetwidget.data

import java.io.ByteArrayOutputStream
import java.io.InputStream

const val MIN_IMPORT_TIMESTAMP = 0L
const val MAX_IMPORT_TIMESTAMP = Long.MAX_VALUE - 86_400_000L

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
        if (timestamp == null || amount == null || !amount.isFinite() ||
            timestamp < MIN_IMPORT_TIMESTAMP || timestamp > MAX_IMPORT_TIMESTAMP
        ) {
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

/** Reads at most [maxBytes] bytes; returns null when the stream is larger than the limit. */
fun readCsvText(input: InputStream, maxBytes: Long): String? {
    val out = ByteArrayOutputStream(maxBytes.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
    val buffer = ByteArray(8192)
    var total = 0L
    while (true) {
        val read = input.read(buffer)
        if (read == -1) break
        total += read
        if (total > maxBytes) return null
        out.write(buffer, 0, read)
    }
    return out.toString(Charsets.UTF_8)
}
