package dev.local.opencode.usage.domain

import java.math.BigDecimal
import java.math.RoundingMode

object UsageFormatter {
    private val TINY_THRESHOLD = BigDecimal("0.05")

    fun formatSpend(spendUsd: BigDecimal): String =
        "$" + spendUsd.setScale(2, RoundingMode.HALF_UP).toPlainString()

    fun formatPercent(percent: BigDecimal?): String {
        if (percent == null) return "—"
        if (percent > BigDecimal.ZERO && percent < TINY_THRESHOLD) return "<0.1%"
        return percent.setScale(1, RoundingMode.HALF_UP).toPlainString() + "%"
    }

    fun formatWidget(spendUsd: BigDecimal, percent: BigDecimal?): String =
        formatSpend(spendUsd) + " · " + formatPercent(percent)
}
