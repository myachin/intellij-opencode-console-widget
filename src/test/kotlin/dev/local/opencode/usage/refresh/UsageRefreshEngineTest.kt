package dev.local.opencode.usage.refresh

import dev.local.opencode.usage.api.ApiError
import dev.local.opencode.usage.api.ApiResult
import dev.local.opencode.usage.domain.GoStatus
import dev.local.opencode.usage.domain.UsageSummary
import dev.local.opencode.usage.settings.OpenCodeSettings
import dev.local.opencode.usage.state.UsageStateStore
import dev.local.opencode.usage.state.UsageWidgetState
import dev.local.opencode.usage.testutil.FakeOpenCodeApi
import dev.local.opencode.usage.testutil.FakeRefreshScheduler
import dev.local.opencode.usage.testutil.FakeTokenStore
import dev.local.opencode.usage.testutil.ManualRefreshRunner
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class UsageRefreshEngineTest {
    private val api = FakeOpenCodeApi()
    private val tokenStore = FakeTokenStore("token")
    private val settings = OpenCodeSettings().apply { refreshIntervalMinutes = 10 }
    private val stateStore = UsageStateStore()
    private val scheduler = FakeRefreshScheduler()
    private val runner = ManualRefreshRunner()
    private val engine = UsageRefreshEngine(
        api, tokenStore, settings, stateStore, scheduler, runner,
        Clock.fixed(Instant.parse("2026-12-07T10:00:00Z"), ZoneOffset.UTC)
    )

    @Test
    fun `success updates ready state`() {
        api.usage = ApiResult.Success(UsageSummary(119049775))
        api.status = ApiResult.Success(GoStatus(625422489, 6000000000, null))
        engine.refresh()
        runner.runNext()
        val state = stateStore.state as UsageWidgetState.Ready
        assertEquals("$1.19 · 10.4%", state.snapshot.widgetText)
        assertEquals(10 * 60_000L, scheduler.delayMillis)
    }

    @Test
    fun `no token shows no-token state and skips api`() {
        tokenStore.token = null
        engine.refresh()
        runner.runNext()
        assertEquals(UsageWidgetState.NoToken, stateStore.state)
        assertEquals(0, api.calls)
    }

    @Test
    fun `failure preserves cached snapshot`() {
        api.usage = ApiResult.Success(UsageSummary(119049775))
        api.status = ApiResult.Success(GoStatus(625422489, 6000000000, null))
        engine.refresh()
        runner.runNext()
        api.usage = ApiResult.Failure(ApiError.Network())
        engine.refresh()
        runner.runNext()
        val state = stateStore.state as UsageWidgetState.Error
        assertEquals("$1.19 · 10.4%", state.cached?.widgetText)
    }

    @Test
    fun `rate limited failure preserves cached snapshot`() {
        api.usage = ApiResult.Success(UsageSummary(119049775))
        api.status = ApiResult.Success(GoStatus(625422489, 6000000000, null))
        engine.refresh()
        runner.runNext()
        api.usage = ApiResult.Failure(ApiError.RateLimited())
        engine.refresh()
        runner.runNext()
        val state = stateStore.state as UsageWidgetState.Error
        assertEquals("Rate limit exceeded", state.message)
        assertEquals("$1.19 · 10.4%", state.cached?.widgetText)
    }

    @Test
    fun `second refresh while in flight is ignored`() {
        engine.refresh()
        engine.refresh()
        assertEquals(1, runner.pending)
    }

    @Test
    fun `start triggers refresh`() {
        engine.start()
        assertEquals(1, runner.pending)
        runner.runNext()
        assertTrue(stateStore.state is UsageWidgetState.Ready)
    }

    @Test
    fun `close cancels scheduler`() {
        engine.close()
        assertTrue(scheduler.cancelled)
    }
}
