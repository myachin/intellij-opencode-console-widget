package dev.local.opencode.usage.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant

object UsageCalculator {
    private val MICRO_CENTS_PER_USD = BigDecimal(100_000_000)
    private val HUNDRED = BigDecimal(100)

    fun spendUsd(totalCostMicroCents: Long): BigDecimal =
        BigDecimal(totalCostMicroCents).divide(MICRO_CENTS_PER_USD)

    fun monthlyPercent(usedMicroCents: Long?, limitMicroCents: Long?): BigDecimal? {
        if (usedMicroCents == null || limitMicroCents == null || limitMicroCents == 0L) return null
        return BigDecimal(usedMicroCents)
            .multiply(HUNDRED)
            .divide(BigDecimal(limitMicroCents), 8, RoundingMode.HALF_UP)
    }

    fun snapshot(usage: UsageSummary, status: GoStatus, now: Instant): UsageSnapshot =
        UsageSnapshot(
            spendUsd = spendUsd(usage.totalCostMicroCents),
            monthlyPercent = monthlyPercent(status.monthlyUsedMicroCents, status.monthlyLimitMicroCents),
            monthlyUsedMicroCents = status.monthlyUsedMicroCents,
            monthlyLimitMicroCents = status.monthlyLimitMicroCents,
            monthlyResetsAt = status.monthlyResetsAt,
            lastUpdated = now
        )
}
