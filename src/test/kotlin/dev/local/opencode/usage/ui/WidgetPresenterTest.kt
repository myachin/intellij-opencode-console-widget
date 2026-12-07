package dev.local.opencode.usage.ui

import dev.local.opencode.usage.domain.UsageSnapshot
import dev.local.opencode.usage.state.UsageWidgetState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant

class WidgetPresenterTest {
    private val snapshot = UsageSnapshot(
        spendUsd = BigDecimal("1.19049775"),
        monthlyPercent = BigDecimal("10.42370815"),
        monthlyUsedMicroCents = 625422489,
        monthlyLimitMicroCents = 6000000000,
        monthlyResetsAt = Instant.parse("2026-12-24T15:45:03Z"),
        lastUpdated = Instant.parse("2026-12-07T10:00:00Z")
    )

    @Test fun `ready state shows formatted values`() {
        assertEquals("$1.19 · 10.4%", WidgetPresenter.render(UsageWidgetState.Ready(snapshot)).text)
    }

    @Test fun `loading state without cache shows placeholder`() {
        assertEquals("Loading…", WidgetPresenter.render(UsageWidgetState.Loading()).text)
    }

    @Test fun `no token state prompts settings`() {
        assertEquals("Set token", WidgetPresenter.render(UsageWidgetState.NoToken).text)
    }

    @Test fun `error state keeps cached value`() {
        val render = WidgetPresenter.render(UsageWidgetState.Error("Network error", snapshot))
        assertEquals("$1.19 · 10.4%", render.text)
        assertTrue(render.isError)
    }

    @Test fun `error state without cache shows error`() {
        val render = WidgetPresenter.render(UsageWidgetState.Error("Network error"))
        assertEquals("Error", render.text)
        assertTrue(render.isError)
    }
}
