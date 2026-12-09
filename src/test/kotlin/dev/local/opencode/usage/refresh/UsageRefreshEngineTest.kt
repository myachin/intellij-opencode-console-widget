package dev.local.opencode.usage.refresh

import dev.local.opencode.usage.api.ApiError
import dev.local.opencode.usage.api.ApiResult
import dev.local.opencode.usage.domain.GoStatus
import dev.local.opencode.usage.domain.UsageFormatter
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
        assertEquals(
            "$1.19 · 10.4%",
            UsageFormatter.formatWidget(state.snapshot.spendUsd, state.snapshot.monthlyPercent)
        )
        assertEquals(10 * 60_000L, scheduler.delayMillis)
    }

    @Test
    fun `no token shows no-token state, skips api and reschedules`() {
        tokenStore.token = null
        engine.refresh()
        runner.runNext()
        assertEquals(UsageWidgetState.NoToken, stateStore.state)
        assertEquals(0, api.calls)
        assertEquals(10 * 60_000L, scheduler.delayMillis)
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
        assertEquals(
            "$1.19 · 10.4%",
            state.cached?.let { UsageFormatter.formatWidget(it.spendUsd, it.monthlyPercent) }
        )
    }

    @Test
    fun `second endpoint failure preserves cached snapshot and never applies ready`() {
        api.usage = ApiResult.Success(UsageSummary(119049775))
        api.status = ApiResult.Success(GoStatus(625422489, 6000000000, null))
        engine.refresh()
        runner.runNext()
        val previous = (stateStore.state as UsageWidgetState.Ready).snapshot

        val transitions = mutableListOf<UsageWidgetState>()
        stateStore.addListener { transitions += it.newValue as UsageWidgetState }

        api.status = ApiResult.Failure(ApiError.Network())
        engine.refresh()
        runner.runNext()

        val state = stateStore.state as UsageWidgetState.Error
        assertEquals(previous, state.cached)
        assertEquals(
            "$1.19 · 10.4%",
            state.cached?.let { UsageFormatter.formatWidget(it.spendUsd, it.monthlyPercent) }
        )
        assertTrue(transitions.none { it is UsageWidgetState.Ready })
        assertTrue(transitions.last() is UsageWidgetState.Error)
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
        assertEquals(
            "$1.19 · 10.4%",
            state.cached?.let { UsageFormatter.formatWidget(it.spendUsd, it.monthlyPercent) }
        )
    }

    @Test
    fun `second refresh while in flight does not start a concurrent request`() {
        engine.refresh()
        engine.refresh()
        assertEquals(1, runner.pending)
    }

    @Test
    fun `refresh requested while in flight queues one follow-up refresh`() {
        api.usage = ApiResult.Success(UsageSummary(119049775))
        api.status = ApiResult.Success(GoStatus(625422489, 6000000000, null))
        engine.refresh()
        engine.refresh()
        assertEquals(1, runner.pending)

        runner.runNext()
        assertEquals(2, api.calls)
        assertEquals(1, runner.pending)

        runner.runNext()
        assertEquals(4, api.calls)
        assertEquals(0, runner.pending)
    }

    @Test
    fun `scheduled callback triggers next refresh`() {
        api.usage = ApiResult.Success(UsageSummary(119049775))
        api.status = ApiResult.Success(GoStatus(625422489, 6000000000, null))
        engine.refresh()
        runner.runNext()
        assertEquals(2, api.calls)

        scheduler.delayMillis = null
        scheduler.runNext()
        assertEquals(1, runner.pending)
        runner.runNext()

        assertEquals(4, api.calls)
        assertEquals(10 * 60_000L, scheduler.delayMillis)
    }

    @Test
    fun `close stops refresh`() {
        engine.close()
        val callsBefore = api.calls
        engine.refresh()
        assertEquals(0, runner.pending)
        assertEquals(callsBefore, api.calls)
        assertEquals(UsageWidgetState.NoToken, stateStore.state)
    }

    @Test
    fun `already queued refresh does not run after close`() {
        engine.refresh()
        engine.close()
        runner.runNext()
        assertEquals(0, api.calls)
        assertEquals(UsageWidgetState.NoToken, stateStore.state)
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
