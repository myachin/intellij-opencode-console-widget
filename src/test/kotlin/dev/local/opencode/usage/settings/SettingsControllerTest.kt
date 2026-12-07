package dev.local.opencode.usage.settings

import dev.local.opencode.usage.api.ApiError
import dev.local.opencode.usage.api.ApiResult
import dev.local.opencode.usage.testutil.FakeOpenCodeApi
import dev.local.opencode.usage.testutil.FakeTokenStore
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SettingsControllerTest {
    private val tokenStore = FakeTokenStore()
    private val settings = OpenCodeSettings()
    private val api = FakeOpenCodeApi()
    private var applied = 0
    private val controller = SettingsController(tokenStore, settings, api) { applied++ }

    @Test
    fun `load returns stored token and interval`() {
        tokenStore.setToken("saved")
        settings.refreshIntervalMinutes = 20

        val model = controller.load()

        assertEquals("saved", model.token)
        assertEquals(20, model.intervalMinutes)
    }

    @Test
    fun `apply saves token and interval`() {
        val result = controller.apply("secret", 15)
        assertTrue(result.isSuccess)
        assertEquals("secret", tokenStore.token)
        assertEquals(15, settings.refreshIntervalMinutes)
        assertEquals(1, applied)
    }

    @Test
    fun `invalid interval is rejected without saving token`() {
        val result = controller.apply("secret", 0)
        assertTrue(result.isFailure)
        assertEquals(null, tokenStore.token)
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
