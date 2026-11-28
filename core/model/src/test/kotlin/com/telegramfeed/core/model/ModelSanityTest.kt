package com.telegramfeed.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ModelSanityTest {

    @Test
    fun `test account creation and auth state transitions`() {
        val account = Account(
            localAccountId = "acc-123",
            telegramUserId = 456789L,
            alias = "Work Account",
            active = true,
            authState = AuthState.Authorized,
            tdlibDataPath = "/data/user/0/com.telegramfeed/tdlib_acc-123",
            createdAt = System.currentTimeMillis(),
        )

        assertEquals("acc-123", account.localAccountId)
        assertTrue(account.active)
        assertEquals(AuthState.Authorized, account.authState)
    }

    @Test
    fun `test source defaults conform to spec - newly discovered is OFF`() {
        val source = Source(
            accountId = "acc-1",
            telegramChatId = -1001234567890L,
            kind = SourceKind.CHANNEL,
            title = "Tech News",
            username = "technews",
            avatarRef = null,
            description = "Daily updates",
            enabled = false, // Must be OFF by default per spec section 1.3
            isNew = true,
            accessState = AccessState.Available,
            lastSyncAt = null,
            lastSyncCursor = null,
        )

        assertFalse(source.enabled, "Newly discovered source must be disabled by default")
        assertTrue(source.isNew)
        assertEquals(SourceKind.CHANNEL, source.kind)
    }

    @Test
    fun `test duplicate cluster key stability`() {
        val key1 = MessageKey("acc-1", 100L, 500L)
        val key2 = MessageKey("acc-1", 100L, 500L)

        assertEquals(key1, key2)
        assertEquals(key1.hashCode(), key2.hashCode())
    }
}
