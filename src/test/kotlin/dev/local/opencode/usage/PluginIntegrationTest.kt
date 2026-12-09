package dev.local.opencode.usage

import com.sun.net.httpserver.HttpServer
import dev.local.opencode.usage.api.HttpOpenCodeApi
import dev.local.opencode.usage.domain.UsageFormatter
import dev.local.opencode.usage.refresh.UsageRefreshEngine
import dev.local.opencode.usage.settings.OpenCodeSettings
import dev.local.opencode.usage.state.UsageStateStore
import dev.local.opencode.usage.state.UsageWidgetState
import dev.local.opencode.usage.testutil.DirectRefreshRunner
import dev.local.opencode.usage.testutil.FakeRefreshScheduler
import dev.local.opencode.usage.testutil.FakeTokenStore
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class PluginIntegrationTest {
    @Test
    fun `engine loads both endpoints`() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/console/api/usage/summary") { exchange ->
            val body = """{"totalCostMicroCents":"119049775"}""".toByteArray()
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.createContext("/console/api/go/status") { exchange ->
            val body = """{"access":{"meters":{"month":{"limitMicroCents":"6000000000","usedMicroCents":"625422489"}}}}""".toByteArray()
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            val stateStore = UsageStateStore()
            val engine = UsageRefreshEngine(
                api = HttpOpenCodeApi(baseUrl = "http://127.0.0.1:${server.address.port}/console/api"),
                tokenStore = FakeTokenStore("token"),
                settings = OpenCodeSettings(),
                stateStore = stateStore,
                scheduler = FakeRefreshScheduler(),
                runner = DirectRefreshRunner(),
                clock = Clock.fixed(Instant.parse("2026-12-07T10:00:00Z"), ZoneOffset.UTC)
            )
            engine.refresh()
            val state = stateStore.state as UsageWidgetState.Ready
            assertEquals(
                "$1.19 · 10.4%",
                UsageFormatter.formatWidget(state.snapshot.spendUsd, state.snapshot.monthlyPercent)
            )
        } finally {
            server.stop(0)
        }
    }
}
