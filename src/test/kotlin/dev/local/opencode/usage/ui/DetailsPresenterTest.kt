package dev.local.opencode.usage.ui

import dev.local.opencode.usage.domain.UsageSnapshot
import dev.local.opencode.usage.state.UsageWidgetState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneOffset

class DetailsPresenterTest {
    private val snapshot = UsageSnapshot(
        spendUsd = BigDecimal("1.19049775"),
        monthlyPercent = BigDecimal("10.42370815"),
        monthlyUsedMicroCents = 625422489,
        monthlyLimitMicroCents = 6000000000,
        monthlyResetsAt = Instant.parse("2026-12-24T15:45:03Z"),
        lastUpdated = Instant.parse("2026-12-07T10:00:00Z")
    )

    @Test fun `ready state exposes details`() {
        val model = DetailsPresenter.from(UsageWidgetState.Ready(snapshot), ZoneOffset.UTC)
        assertEquals("$1.19", model.spend)
        assertEquals("$6.25", model.monthlyUsed)
        assertEquals("$60.00", model.monthlyLimit)
        assertEquals("2026-12-24 15:45", model.resetsAt)
        assertEquals("2026-12-07 10:00:00", model.lastUpdated)
        assertEquals(null, model.error)
    }

    @Test fun `error state exposes retry`() {
        val model = DetailsPresenter.from(UsageWidgetState.Error("Network error", snapshot), ZoneOffset.UTC)
        assertEquals("Network error", model.error)
        assertTrue(model.canRetry)
    }
}
