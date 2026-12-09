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

    @Test
    fun `loading state with cache shows only enabled indicator`() {
        val render = WidgetPresenter.render(
            UsageWidgetState.Loading(snapshot),
            WidgetDisplayOptions(showSpend = true, showMonthlyLimit = false)
        )
        assertEquals("$1.19", render.text)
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

    @Test
    fun `ready state shows only spend when monthly limit is disabled`() {
        val render = WidgetPresenter.render(
            UsageWidgetState.Ready(snapshot),
            WidgetDisplayOptions(showSpend = true, showMonthlyLimit = false)
        )
        assertEquals("$1.19", render.text)
    }

    @Test
    fun `ready state shows only percentage when spend is disabled`() {
        val render = WidgetPresenter.render(
            UsageWidgetState.Ready(snapshot),
            WidgetDisplayOptions(showSpend = false, showMonthlyLimit = true)
        )
        assertEquals("10.4%", render.text)
    }

    @Test
    fun `ready state shows neutral label when both indicators are disabled`() {
        val render = WidgetPresenter.render(
            UsageWidgetState.Ready(snapshot),
            WidgetDisplayOptions(showSpend = false, showMonthlyLimit = false)
        )
        assertEquals("OpenCode", render.text)
    }

    @Test
    fun `no token state shows neutral label when both indicators are disabled`() {
        val render = WidgetPresenter.render(
            UsageWidgetState.NoToken,
            WidgetDisplayOptions(showSpend = false, showMonthlyLimit = false)
        )
        assertEquals("OpenCode", render.text)
    }

    @Test
    fun `loading without cache shows neutral label when both indicators are disabled`() {
        val render = WidgetPresenter.render(
            UsageWidgetState.Loading(),
            WidgetDisplayOptions(showSpend = false, showMonthlyLimit = false)
        )
        assertEquals("OpenCode", render.text)
    }

    @Test
    fun `error keeps enabled cached indicator and warning`() {
        val render = WidgetPresenter.render(
            UsageWidgetState.Error("Network error", snapshot),
            WidgetDisplayOptions(showSpend = true, showMonthlyLimit = false)
        )
        assertEquals("$1.19", render.text)
        assertTrue(render.isError)
        assertEquals("Network error", render.tooltip)
    }

    @Test
    fun `monthly limit only without percentage shows dash`() {
        val noPercent = snapshot.copy(monthlyPercent = null)
        val render = WidgetPresenter.render(
            UsageWidgetState.Ready(noPercent),
            WidgetDisplayOptions(showSpend = false, showMonthlyLimit = true)
        )
        assertEquals("—", render.text)
    }
}
