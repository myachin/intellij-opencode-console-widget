package dev.local.opencode.usage.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant

class UsageCalculatorTest {
    @Test
    fun `converts micro-cents to USD`() {
        assertEquals(BigDecimal("1.19049775"), UsageCalculator.spendUsd(119049775))
    }

    @Test
    fun `zero spend is zero USD`() {
        assertEquals(BigDecimal("0"), UsageCalculator.spendUsd(0))
    }

    @Test
    fun `calculates monthly percentage`() {
        assertEquals(
            BigDecimal("10.42370815"),
            UsageCalculator.monthlyPercent(625422489, 6000000000)
        )
    }

    @Test
    fun `zero limit returns null`() {
        assertNull(UsageCalculator.monthlyPercent(1, 0))
    }

    @Test
    fun `missing usage or limit returns null`() {
        assertNull(UsageCalculator.monthlyPercent(null, 6000000000))
        assertNull(UsageCalculator.monthlyPercent(1, null))
    }

    @Test
    fun `builds snapshot from both responses`() {
        val snapshot = UsageCalculator.snapshot(
            UsageSummary(119049775),
            GoStatus(625422489, 6000000000, Instant.parse("2026-12-24T15:45:03Z")),
            Instant.parse("2026-12-07T10:00:00Z")
        )
        assertEquals(BigDecimal("1.19049775"), snapshot.spendUsd)
        assertEquals(BigDecimal("10.42370815"), snapshot.monthlyPercent)
        assertEquals(Instant.parse("2026-12-07T10:00:00Z"), snapshot.lastUpdated)
    }
}
