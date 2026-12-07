package dev.local.opencode.usage.ui

import dev.local.opencode.usage.state.UsageWidgetState

data class WidgetRender(
    val text: String,
    val tooltip: String,
    val isError: Boolean = false
)

object WidgetPresenter {
    fun render(state: UsageWidgetState): WidgetRender = when (state) {
        UsageWidgetState.NoToken -> WidgetRender(
            "Set token",
            "Configure the OpenCode token in Settings → Tools → OpenCode"
        )
        is UsageWidgetState.Loading -> WidgetRender(
            state.cached?.widgetText ?: "Loading…",
            "Refreshing OpenCode usage"
        )
        is UsageWidgetState.Ready -> WidgetRender(
            state.snapshot.widgetText,
            "Updated ${state.snapshot.lastUpdated}"
        )
        is UsageWidgetState.Error -> WidgetRender(
            state.cached?.widgetText ?: "Error",
            state.message,
            isError = true
        )
    }
}
