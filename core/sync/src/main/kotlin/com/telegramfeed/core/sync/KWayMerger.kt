package com.telegramfeed.core.sync

import java.util.PriorityQueue

/**
 * Comparator and k-way merge implementation for multi-channel feed.
 * Stable sort order: (publishedAt DESC, chatId DESC, messageId DESC)
 * Ensures that messages from different sources are merged chronologically
 * without skipping intermediate posts even with uneven channel sync speeds.
 */
object KWayMerger {

    data class MergeItem<T>(
        val item: T,
        val publishedAt: Long,
        val chatId: Long,
        val messageId: Long,
        val sourceIndex: Int,
    )

    fun <T> merge(
        sourceIterators: List<Iterator<T>>,
        extractSortKeys: (T) -> Triple<Long, Long, Long>, // (publishedAt, chatId, messageId)
        targetLimit: Int = 50,
    ): List<T> {
        val comparator = Comparator<MergeItem<T>> { a, b ->
            // Descending order by publishedAt
            val dateComp = b.publishedAt.compareTo(a.publishedAt)
            if (dateComp != 0) return@Comparator dateComp

            // Stable tie-breakers
            val chatComp = b.chatId.compareTo(a.chatId)
            if (chatComp != 0) return@Comparator chatComp

            b.messageId.compareTo(a.messageId)
        }

        val pq = PriorityQueue(maxOf(1, sourceIterators.size), comparator)

        // Seed the priority queue with one head element from each iterator
        for (i in sourceIterators.indices) {
            val it = sourceIterators[i]
            if (it.hasNext()) {
                val elem = it.next()
                val (pubAt, chatId, msgId) = extractSortKeys(elem)
                pq.add(MergeItem(elem, pubAt, chatId, msgId, i))
            }
        }

        val result = ArrayList<T>(minOf(targetLimit, 100))

        while (pq.isNotEmpty() && result.size < targetLimit) {
            val top = pq.poll() ?: break
            result.add(top.item)

            val it = sourceIterators[top.sourceIndex]
            if (it.hasNext()) {
                val nextElem = it.next()
                val (pubAt, chatId, msgId) = extractSortKeys(nextElem)
                pq.add(MergeItem(nextElem, pubAt, chatId, msgId, top.sourceIndex))
            }
        }

        return result
    }
}
