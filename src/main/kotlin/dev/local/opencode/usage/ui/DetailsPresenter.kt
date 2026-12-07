package dev.local.opencode.usage.ui

import dev.local.opencode.usage.domain.UsageCalculator
import dev.local.opencode.usage.domain.UsageFormatter
import dev.local.opencode.usage.domain.UsageSnapshot
import dev.local.opencode.usage.state.UsageWidgetState
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class DetailsModel(
    val spend: String,
    val monthlyUsed: String?,
    val monthlyLimit: String?,
    val resetsAt: String?,
    val lastUpdated: String?,
    val error: String?,
    val canRetry: Boolean
)

object DetailsPresenter {
    private val DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private val DATE_TIME_SECONDS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    fun from(state: UsageWidgetState, zone: ZoneId = ZoneId.systemDefault()): DetailsModel =
        when (state) {
            UsageWidgetState.NoToken -> DetailsModel("—", null, null, null, null, "Token is not configured", false)
            is UsageWidgetState.Loading -> fromSnapshot(state.cached, zone, null)
            is UsageWidgetState.Ready -> fromSnapshot(state.snapshot, zone, null)
            is UsageWidgetState.Error -> fromSnapshot(state.cached, zone, state.message)
        }

    private fun fromSnapshot(snapshot: UsageSnapshot?, zone: ZoneId, error: String?): DetailsModel {
        if (snapshot == null) return DetailsModel("—", null, null, null, null, error, error != null)
        fun amount(micro: Long?): String? =
            micro?.let { UsageFormatter.formatSpend(UsageCalculator.spendUsd(it)) }
        return DetailsModel(
            spend = UsageFormatter.formatSpend(snapshot.spendUsd),
            monthlyUsed = amount(snapshot.monthlyUsedMicroCents),
            monthlyLimit = amount(snapshot.monthlyLimitMicroCents),
            resetsAt = snapshot.monthlyResetsAt?.atZone(zone)?.format(DATE_TIME),
            lastUpdated = snapshot.lastUpdated.atZone(zone).format(DATE_TIME_SECONDS),
            error = error,
            canRetry = error != null
        )
    }
}
