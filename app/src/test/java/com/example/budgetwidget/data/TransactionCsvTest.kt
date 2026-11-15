package com.example.budgetwidget.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
