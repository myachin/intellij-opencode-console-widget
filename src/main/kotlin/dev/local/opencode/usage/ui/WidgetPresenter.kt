package dev.local.opencode.usage.ui

import dev.local.opencode.usage.domain.UsageFormatter
import dev.local.opencode.usage.domain.UsageSnapshot
import dev.local.opencode.usage.state.UsageWidgetState

data class WidgetRender(
    val text: String,
    val tooltip: String,
    val isError: Boolean = false
)

data class WidgetDisplayOptions(
    val showSpend: Boolean = true,
    val showMonthlyLimit: Boolean = true
) {
    val hasVisibleIndicators: Boolean get() = showSpend || showMonthlyLimit
}

object WidgetPresenter {
    private const val NEUTRAL_LABEL = "OpenCode"

    fun render(
        state: UsageWidgetState,
        options: WidgetDisplayOptions = WidgetDisplayOptions()
    ): WidgetRender = when (state) {
        UsageWidgetState.NoToken -> WidgetRender(
            if (options.hasVisibleIndicators) "Set token" else NEUTRAL_LABEL,
            "Configure the OpenCode token in Settings → Tools → OpenCode"
        )
        is UsageWidgetState.Loading -> WidgetRender(
            state.cached?.let { snapshotText(it, options) }
                ?: if (options.hasVisibleIndicators) "Loading…" else NEUTRAL_LABEL,
            "Refreshing OpenCode usage"
        )
        is UsageWidgetState.Ready -> WidgetRender(
            snapshotText(state.snapshot, options),
            "Updated ${state.snapshot.lastUpdated}"
        )
        is UsageWidgetState.Error -> WidgetRender(
            state.cached?.let { snapshotText(it, options) }
                ?: if (options.hasVisibleIndicators) "Error" else NEUTRAL_LABEL,
            state.message,
            isError = true
        )
    }

    private fun snapshotText(snapshot: UsageSnapshot, options: WidgetDisplayOptions): String =
        UsageFormatter.formatWidget(
            snapshot.spendUsd,
            snapshot.monthlyPercent,
            options.showSpend,
            options.showMonthlyLimit
        ).ifEmpty { NEUTRAL_LABEL }
}
