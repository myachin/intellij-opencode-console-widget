package dev.local.opencode.usage.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class UsageFormatterTest {
    @Test
    fun `formats spend with two decimals`() {
        assertEquals("$1.19", UsageFormatter.formatSpend(BigDecimal("1.19049775")))
    }

    @Test
    fun `formats zero spend`() {
        assertEquals("$0.00", UsageFormatter.formatSpend(BigDecimal.ZERO))
    }

    @Test
    fun `formats percentage with one decimal`() {
        assertEquals("10.4%", UsageFormatter.formatPercent(BigDecimal("10.42370815")))
    }

    @Test
    fun `formats zero percentage`() {
        assertEquals("0.0%", UsageFormatter.formatPercent(BigDecimal.ZERO))
    }

    @Test
    fun `formats tiny non-zero percentage`() {
        assertEquals("<0.1%", UsageFormatter.formatPercent(BigDecimal("0.04")))
    }

    @Test
    fun `formats boundary percentage`() {
        assertEquals("0.1%", UsageFormatter.formatPercent(BigDecimal("0.05")))
    }

    @Test
    fun `does not cap percentage above one hundred`() {
        assertEquals("105.6%", UsageFormatter.formatPercent(BigDecimal("105.55")))
    }

    @Test
    fun `formats unavailable percentage`() {
        assertEquals("—", UsageFormatter.formatPercent(null))
    }

    @Test
    fun `formats widget text`() {
        assertEquals(
            "$1.19 · 10.4%",
            UsageFormatter.formatWidget(BigDecimal("1.19049775"), BigDecimal("10.42370815"))
        )
    }

    @Test
    fun `formats widget text with spend only`() {
        assertEquals(
            "$1.19",
            UsageFormatter.formatWidget(
                BigDecimal("1.19049775"),
                BigDecimal("10.42370815"),
                showSpend = true,
                showMonthlyLimit = false
            )
        )
    }

    @Test
    fun `formats widget text with monthly limit only`() {
        assertEquals(
            "10.4%",
            UsageFormatter.formatWidget(
                BigDecimal("1.19049775"),
                BigDecimal("10.42370815"),
                showSpend = false,
                showMonthlyLimit = true
            )
        )
    }

    @Test
    fun `formats widget text with no indicators`() {
        assertEquals(
            "",
            UsageFormatter.formatWidget(
                BigDecimal("1.19049775"),
                BigDecimal("10.42370815"),
                showSpend = false,
                showMonthlyLimit = false
            )
        )
    }

    @Test
    fun `formats unavailable percentage when only monthly limit is enabled`() {
        assertEquals(
            "—",
            UsageFormatter.formatWidget(
                BigDecimal("1.19049775"),
                null,
                showSpend = false,
                showMonthlyLimit = true
            )
        )
    }
}
