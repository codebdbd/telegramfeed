package com.telegramfeed.core.designsystem

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LinkHandlerTest {

    @Test
    fun `test extraction of standard https and http urls`() {
        val text = "Check out https://telegram.org and http://example.com for more info."
        val links = LinkHandler.extractLinks(text)

        assertEquals(2, links.size)
        assertEquals("https://telegram.org", links[0].displayText)
        assertEquals("https://telegram.org", links[0].targetUrl)
        assertEquals("http://example.com", links[1].displayText)
        assertEquals("http://example.com", links[1].targetUrl)
    }

    @Test
    fun `test extraction of www urls`() {
        val text = "Visit www.android.com today!"
        val links = LinkHandler.extractLinks(text)

        assertEquals(1, links.size)
        assertEquals("www.android.com", links[0].displayText)
        assertEquals("https://www.android.com", links[0].targetUrl)
    }

    @Test
    fun `test extraction of telegram t-me links`() {
        val text = "Follow us at t.me/durov or https://t.me/c/12345/67"
        val links = LinkHandler.extractLinks(text)

        assertEquals(2, links.size)
        assertEquals("t.me/durov", links[0].displayText)
        assertEquals("https://t.me/durov", links[0].targetUrl)
        assertEquals("https://t.me/c/12345/67", links[1].displayText)
        assertEquals("https://t.me/c/12345/67", links[1].targetUrl)
    }

    @Test
    fun `test extraction of telegram username mentions`() {
        val text = "Contact @support or channel @tech_news."
        val links = LinkHandler.extractLinks(text)

        assertEquals(2, links.size)
        assertEquals("@support", links[0].displayText)
        assertEquals("https://t.me/support", links[0].targetUrl)
        assertEquals("@tech_news", links[1].displayText)
        assertEquals("https://t.me/tech_news", links[1].targetUrl)
    }

    @Test
    fun `test trailing punctuation is excluded from urls`() {
        val text = "Is this https://example.com/test? Yes, see https://kotlinlang.org/! Also (https://github.com)."
        val links = LinkHandler.extractLinks(text)

        assertEquals(3, links.size)
        assertEquals("https://example.com/test", links[0].displayText)
        assertEquals("https://kotlinlang.org/", links[1].displayText)
        assertEquals("https://github.com", links[2].displayText)
    }

    @Test
    fun `test empty or text without links returns empty list`() {
        val text = "Just a regular telegram message without links or mentions."
        val links = LinkHandler.extractLinks(text)

        assertTrue(links.isEmpty())
    }
}
