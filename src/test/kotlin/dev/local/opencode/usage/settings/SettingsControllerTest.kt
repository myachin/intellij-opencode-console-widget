package dev.local.opencode.usage.settings

import dev.local.opencode.usage.api.ApiError
import dev.local.opencode.usage.api.ApiResult
import dev.local.opencode.usage.testutil.FakeOpenCodeApi
import dev.local.opencode.usage.testutil.FakeTokenStore
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SettingsControllerTest {
    private val tokenStore = FakeTokenStore()
    private val settings = OpenCodeSettings()
    private val api = FakeOpenCodeApi()
    private var applied = 0
    private val controller = SettingsController(tokenStore, settings, api) { applied++ }

    @Test
    fun `load returns stored token, interval and display settings`() {
        tokenStore.setToken("saved")
        settings.refreshIntervalMinutes = 20
        settings.show24hSpend = false
        settings.showMonthlyLimit = true

        val model = controller.load()

        assertEquals("saved", model.token)
        assertEquals(20, model.intervalMinutes)
        assertFalse(model.show24hSpend)
        assertTrue(model.showMonthlyLimit)
    }

    @Test
    fun `apply saves token and interval`() {
        val result = controller.apply("secret", 15, show24hSpend = false, showMonthlyLimit = true)
        assertTrue(result.isSuccess)
        assertEquals("secret", tokenStore.token)
        assertEquals(15, settings.refreshIntervalMinutes)
        assertFalse(settings.show24hSpend)
        assertTrue(settings.showMonthlyLimit)
        assertEquals(1, applied)
    }

    @Test
    fun `invalid interval is rejected without saving token`() {
        val result = controller.apply("secret", 0, show24hSpend = false, showMonthlyLimit = false)
        assertTrue(result.isFailure)
        assertEquals(null, tokenStore.token)
        assertTrue(settings.show24hSpend)
        assertTrue(settings.showMonthlyLimit)
        assertEquals(0, applied)
    }

    @Test
    fun `valid token check succeeds`() {
        assertTrue(controller.checkToken("secret") is ApiResult.Success)
    }

    @Test
    fun `invalid token check fails`() {
        api.validate = ApiResult.Failure(ApiError.Unauthorized())
        assertTrue(controller.checkToken("secret") is ApiResult.Failure)
    }

    @Test
    fun `network failure does not discard stored token`() {
        tokenStore.setToken("saved")
        api.validate = ApiResult.Failure(ApiError.Network())
        assertTrue(controller.checkToken("secret") is ApiResult.Failure)
        assertEquals("saved", tokenStore.token)
    }
}
