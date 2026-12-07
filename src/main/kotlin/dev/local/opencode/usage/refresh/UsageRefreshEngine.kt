package dev.local.opencode.usage.refresh

import dev.local.opencode.usage.api.ApiResult
import dev.local.opencode.usage.api.OpenCodeApi
import dev.local.opencode.usage.domain.UsageCalculator
import dev.local.opencode.usage.domain.UsageSnapshot
import dev.local.opencode.usage.settings.OpenCodeSettings
import dev.local.opencode.usage.settings.TokenStore
import dev.local.opencode.usage.state.UsageStateStore
import dev.local.opencode.usage.state.UsageWidgetState
import java.time.Clock
import java.util.concurrent.atomic.AtomicBoolean

class UsageRefreshEngine(
    private val api: OpenCodeApi,
    private val tokenStore: TokenStore,
    private val settings: OpenCodeSettings,
    private val stateStore: UsageStateStore,
    private val scheduler: RefreshScheduler,
    private val runner: RefreshRunner,
    private val clock: Clock = Clock.systemUTC()
) : AutoCloseable {
    private val inFlight = AtomicBoolean(false)
    private val pendingRefresh = AtomicBoolean(false)
    private val started = AtomicBoolean(false)
    private val closed = AtomicBoolean(false)

    @Volatile
    private var lastSnapshot: UsageSnapshot? = null

    fun start() {
        if (started.compareAndSet(false, true)) refresh()
    }

    fun refresh() {
        if (closed.get()) return
        if (!inFlight.compareAndSet(false, true)) {
            pendingRefresh.set(true)
            return
        }
        try {
            runner.run {
                try {
                    if (closed.get()) return@run
                    val token = tokenStore.getToken()
                    if (token.isNullOrBlank()) {
                        stateStore.update(UsageWidgetState.NoToken)
                        scheduleNext()
                        return@run
                    }
                    stateStore.update(UsageWidgetState.Loading(lastSnapshot))
                    when (val result = fetch(token)) {
                        is ApiResult.Success -> {
                            lastSnapshot = result.value
                            stateStore.update(UsageWidgetState.Ready(result.value))
                        }
                        is ApiResult.Failure ->
                            stateStore.update(UsageWidgetState.Error(result.error.message, lastSnapshot))
                    }
                    scheduleNext()
                } finally {
                    inFlight.set(false)
                    if (!closed.get() && pendingRefresh.compareAndSet(true, false)) refresh()
                }
            }
        } catch (failure: Throwable) {
            inFlight.set(false)
            throw failure
        }
    }

    private fun scheduleNext() {
        if (!closed.get()) {
            scheduler.schedule(settings.refreshIntervalMinutes * 60_000L) { refresh() }
        }
    }

    private fun fetch(token: String): ApiResult<UsageSnapshot> {
        val usage = api.fetchUsageSummary(token)
        if (usage is ApiResult.Failure) return usage
        val status = api.fetchGoStatus(token)
        if (status is ApiResult.Failure) return status
        return ApiResult.Success(
            UsageCalculator.snapshot(
                (usage as ApiResult.Success).value,
                (status as ApiResult.Success).value,
                clock.instant()
            )
        )
    }

    override fun close() {
        closed.set(true)
        pendingRefresh.set(false)
        scheduler.cancel()
    }
}
