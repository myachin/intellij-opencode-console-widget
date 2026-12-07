package dev.local.opencode.usage.api

internal data class UsageSummaryDto(val totalCostMicroCents: String?)

internal data class GoStatusDto(val access: AccessDto?)

internal data class AccessDto(val meters: MetersDto?)

internal data class MetersDto(val month: MonthMeterDto?)

internal data class MonthMeterDto(
    val limitMicroCents: String?,
    val usedMicroCents: String?,
    val resetsAt: String?
)
