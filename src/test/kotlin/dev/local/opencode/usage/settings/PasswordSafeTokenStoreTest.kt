package dev.local.opencode.usage.settings

import dev.local.opencode.usage.testutil.FakeCredentialStorage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PasswordSafeTokenStoreTest {
    @Test
    fun `saves reads and removes token`() {
        val storage = FakeCredentialStorage()
        val store = PasswordSafeTokenStore(storage)
        store.setToken("secret")
        assertEquals("secret", store.getToken())
        store.setToken(null)
        assertNull(store.getToken())
    }

    @Test
    fun `blank token removes stored value`() {
        val storage = FakeCredentialStorage()
        val store = PasswordSafeTokenStore(storage)
        store.setToken("secret")
        store.setToken("  ")
        assertNull(store.getToken())
    }

    @Test
    fun `token survives restart`() {
        val storage = FakeCredentialStorage()
        PasswordSafeTokenStore(storage).setToken("secret")

        val restarted = PasswordSafeTokenStore(storage)

        assertEquals("secret", restarted.getToken())
    }
}
