package com.telegramfeed.core.sync

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class KWayMergerTest {

    data class TestMessage(
        val text: String,
        val publishedAt: Long,
        val chatId: Long,
        val messageId: Long,
    )

    @Test
    fun `test k-way merge sorts messages chronologically descending`() {
        // Stream 1 from channel A
        val stream1 = listOf(
            TestMessage("A3", 300L, 1L, 3L),
            TestMessage("A2", 200L, 1L, 2L),
            TestMessage("A1", 100L, 1L, 1L),
        )

        // Stream 2 from channel B
        val stream2 = listOf(
            TestMessage("B4", 400L, 2L, 4L),
            TestMessage("B2", 250L, 2L, 2L),
            TestMessage("B0", 50L, 2L, 1L),
        )

        // Stream 3 from channel C
        val stream3 = listOf(
            TestMessage("C5", 500L, 3L, 5L),
            TestMessage("C3", 200L, 3L, 3L), // Same timestamp as A2, stable tie-break by chatId
        )

        val merged = KWayMerger.merge(
            sourceIterators = listOf(stream1.iterator(), stream2.iterator(), stream3.iterator()),
            extractSortKeys = { Triple(it.publishedAt, it.chatId, it.messageId) },
            targetLimit = 50,
        )

        val expectedOrder = listOf("C5", "B4", "A3", "B2", "C3", "A2", "A1", "B0")
        assertEquals(expectedOrder, merged.map { it.text })
    }

    @Test
    fun `test k-way merge respects target limit`() {
        val stream1 = (100 downTo 1).map { TestMessage("M$it", it.toLong(), 1L, it.toLong()) }
        val stream2 = (100 downTo 1).map { TestMessage("N$it", it.toLong(), 2L, it.toLong()) }

        val merged = KWayMerger.merge(
            sourceIterators = listOf(stream1.iterator(), stream2.iterator()),
            extractSortKeys = { Triple(it.publishedAt, it.chatId, it.messageId) },
            targetLimit = 50,
        )

        assertEquals(50, merged.size)
        // Verify strictly non-increasing timestamps
        for (i in 0 until merged.size - 1) {
            assertTrue(merged[i].publishedAt >= merged[i + 1].publishedAt)
        }
    }
}
