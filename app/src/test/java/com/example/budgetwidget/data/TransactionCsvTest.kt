package com.example.budgetwidget.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets

class TransactionCsvTest {

    @Test
    fun encodeDecodeRoundTrip() {
        val rows = listOf(
            TransactionEntity(id = 1, amount = 150.5, timestamp = 1_700_000_000_000L),
            TransactionEntity(id = 2, amount = 99.99, timestamp = 1_700_000_100_000L),
            TransactionEntity(id = 3, amount = 12.0, timestamp = 1_700_000_200_000L)
        )
        val text = encodeCsv(rows)
        val parsed = decodeCsv(text)

        assertEquals(0, parsed.invalid)
        assertEquals(
            listOf(1_700_000_000_000L to 150.5, 1_700_000_100_000L to 99.99, 1_700_000_200_000L to 12.0),
            parsed.rows
        )
    }

    @Test
    fun encodeSortsByTimestampAndHasNoTrailingBlankLine() {
        val rows = listOf(
            TransactionEntity(id = 1, amount = 2.0, timestamp = 200L),
            TransactionEntity(id = 2, amount = 1.0, timestamp = 100L)
        )
        val text = encodeCsv(rows)

        assertEquals("timestamp,amount\n100,1.0\n200,2.0", text)
    }

    @Test
    fun encodeEmptyListIsHeaderOnly() {
        assertEquals("timestamp,amount", encodeCsv(emptyList()))
    }

    @Test
    fun decodeSkipsHeader() {
        val parsed = decodeCsv("timestamp,amount\n100,5.0")

        assertEquals(0, parsed.invalid)
        assertEquals(listOf(100L to 5.0), parsed.rows)
    }

    @Test
    fun decodeSkipsBlankLines() {
        val parsed = decodeCsv("\n100,5.0\n\n\n200,7.5\n\n")

        assertEquals(0, parsed.invalid)
        assertEquals(listOf(100L to 5.0, 200L to 7.5), parsed.rows)
    }

    @Test
    fun decodeHandlesQuotedCells() {
        val parsed = decodeCsv("timestamp,amount\n\"100\",\"5.5\"\n 200 , 7.5 ")

        assertEquals(0, parsed.invalid)
        assertEquals(listOf(100L to 5.5, 200L to 7.5), parsed.rows)
    }

    @Test
    fun decodeCountsInvalidRows() {
        val parsed = decodeCsv("timestamp,amount\n100,5.0\nabc,5.0\n200\n300,notanumber\n")

        assertEquals(3, parsed.invalid)
        assertEquals(listOf(100L to 5.0), parsed.rows)
    }

    @Test
    fun decodeExtraColumnsUseFirstTwoCells() {
        val parsed = decodeCsv("timestamp,amount,extra\n100,5.0,ignored")

        assertEquals(0, parsed.invalid)
        assertEquals(listOf(100L to 5.0), parsed.rows)
    }

    @Test
    fun decodeEmptyText() {
        val parsed = decodeCsv("")

        assertEquals(0, parsed.invalid)
        assertTrue(parsed.rows.isEmpty())
    }

    @Test
    fun decodeRejectsNegativeTimestamps() {
        val parsed = decodeCsv("timestamp,amount\n-100,5.0\n")

        assertEquals(1, parsed.invalid)
        assertTrue(parsed.rows.isEmpty())
    }

    @Test
    fun decodeRejectsNaNAmount() {
        val parsed = decodeCsv("timestamp,amount\n100,NaN\n")

        assertEquals(1, parsed.invalid)
        assertTrue(parsed.rows.isEmpty())
    }

    @Test
    fun decodeRejectsInfiniteAmount() {
        val parsed = decodeCsv("timestamp,amount\n100,Infinity\n")

        assertEquals(1, parsed.invalid)
        assertTrue(parsed.rows.isEmpty())
    }

    @Test
    fun decodeAcceptsEpochStart() {
        val parsed = decodeCsv("timestamp,amount\n0,5.0\n")

        assertEquals(0, parsed.invalid)
        assertEquals(listOf(0L to 5.0), parsed.rows)
    }

    @Test
    fun readCsvTextRespectsSizeLimit() {
        val small = "a,b\n1,2\n".toByteArray(java.nio.charset.StandardCharsets.UTF_8)
        assertEquals("a,b\n1,2\n", readCsvText(java.io.ByteArrayInputStream(small), 100))

        val over = ("x," + "a".repeat(1000) + "\n").toByteArray(java.nio.charset.StandardCharsets.UTF_8)
        assertEquals(null, readCsvText(java.io.ByteArrayInputStream(over), 10))
    }

    @Test
    fun decodeHandlesZeroAmount() {
        val parsed = decodeCsv("timestamp,amount\n100,0.0\n")

        assertEquals(0, parsed.invalid)
        assertEquals(listOf(100L to 0.0), parsed.rows)
    }

    @Test
    fun decodeSkipsRowsWithMissingColumns() {
        val parsed = decodeCsv("timestamp,amount\n100\n200,5.0\n\n300\n")

        assertEquals(2, parsed.invalid)
        assertEquals(listOf(200L to 5.0), parsed.rows)
    }

    @Test
    fun decodeSkipsRowsWithExtraCommasButValidFirstTwo() {
        val parsed = decodeCsv("timestamp,amount\n100,5.0,extra,ignored\n200,7.5,also,ignored\n")

        assertEquals(0, parsed.invalid)
        assertEquals(listOf(100L to 5.0, 200L to 7.5), parsed.rows)
    }

    @Test
    fun decodeTreatsHeaderOnlyAsNoData() {
        val parsed = decodeCsv("timestamp,amount")

        assertEquals(0, parsed.invalid)
        assertTrue(parsed.rows.isEmpty())
    }

    @Test
    fun encodeSortsUnsortedRowsByTimestamp() {
        val rows = listOf(
            TransactionEntity(id = 3, amount = 3.0, timestamp = 300L),
            TransactionEntity(id = 1, amount = 1.0, timestamp = 100L),
            TransactionEntity(id = 2, amount = 2.0, timestamp = 200L)
        )
        val text = encodeCsv(rows)

        assertEquals("timestamp,amount\n100,1.0\n200,2.0\n300,3.0", text)
    }

    @Test
    fun encodePreservesDuplicateTimestamps() {
        val rows = listOf(
            TransactionEntity(id = 1, amount = 5.0, timestamp = 100L),
            TransactionEntity(id = 2, amount = 7.0, timestamp = 100L)
        )
        val text = encodeCsv(rows)
        val parsed = decodeCsv(text)

        assertEquals(0, parsed.invalid)
        assertEquals(2, parsed.rows.size)
        assertTrue(parsed.rows.all { it.first == 100L })
    }

    @Test
    fun decodeLargeNumberOfRowsDoesNotCrash() {
        val header = "timestamp,amount\n"
        val rows = (1..1000).joinToString("\n") { it.toString() + "," + it.toDouble().toString() }
        val parsed = decodeCsv(header + rows)

        assertEquals(0, parsed.invalid)
        assertEquals(1000, parsed.rows.size)
    }
}
