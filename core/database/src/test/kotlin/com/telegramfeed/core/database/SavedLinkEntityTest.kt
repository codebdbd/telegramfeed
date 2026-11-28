package com.telegramfeed.core.database

import com.telegramfeed.core.database.entity.SavedLinkEntity
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class SavedLinkEntityTest {

    @Test
    fun `test formatted line has provider, url, and benefit separated by delimiter on single line`() {
        val link = SavedLinkEntity(
            id = 1,
            accountId = "acc_1",
            provider = "Хабр Тест",
            url = "https://habr.com/ru/post/12345/",
            benefit = "Интересная статья про Kotlin Multiplatform\nВторая строка описания",
        )

        val formattedLine = link.toFormattedLine("\t")

        // Should not contain internal newlines - strictly one line!
        assertFalse(formattedLine.contains("\n"))
        assertFalse(formattedLine.contains("\r"))

        val parts = formattedLine.split("\t")
        assertEquals(3, parts.size)
        assertEquals("Хабр Тест", parts[0])
        assertEquals("https://habr.com/ru/post/12345/", parts[1])
        assertEquals("Интересная статья про Kotlin Multiplatform Вторая строка описания", parts[2])
    }

    @Test
    fun `test multiple links formatted with newline separator produces one line per item`() {
        val links = listOf(
            SavedLinkEntity(
                id = 1,
                accountId = "acc_1",
                provider = "Канал Скидки",
                url = "https://example.com/deal",
                benefit = "Промокод 20%",
            ),
            SavedLinkEntity(
                id = 2,
                accountId = "acc_1",
                provider = "AI News",
                url = "https://openai.com",
                benefit = "Релиз новой модели",
            )
        )

        val text = links.joinToString("\n") { it.toFormattedLine("\t") }
        val lines = text.lines()

        assertEquals(2, lines.size)
        assertEquals("Канал Скидки\thttps://example.com/deal\tПромокод 20%", lines[0])
        assertEquals("AI News\thttps://openai.com\tРелиз новой модели", lines[1])
    }
}
