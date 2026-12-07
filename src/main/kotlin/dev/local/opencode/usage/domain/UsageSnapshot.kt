package dev.local.opencode.usage.domain

import java.math.BigDecimal
import java.time.Instant

data class UsageSnapshot(
    val spendUsd: BigDecimal,
    val monthlyPercent: BigDecimal?,
    val monthlyUsedMicroCents: Long?,
    val monthlyLimitMicroCents: Long?,
    val monthlyResetsAt: Instant?,
    val lastUpdated: Instant
) {
    val widgetText: String get() = UsageFormatter.formatWidget(spendUsd, monthlyPercent)
}
