package dev.local.opencode.usage.domain

import java.time.Instant

data class GoStatus(
    val monthlyUsedMicroCents: Long?,
    val monthlyLimitMicroCents: Long?,
    val monthlyResetsAt: Instant?
)
