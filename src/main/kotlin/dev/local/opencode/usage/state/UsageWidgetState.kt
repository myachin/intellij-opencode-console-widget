package dev.local.opencode.usage.state

import dev.local.opencode.usage.domain.UsageSnapshot

sealed interface UsageWidgetState {
    data object NoToken : UsageWidgetState
    data class Loading(val cached: UsageSnapshot? = null) : UsageWidgetState
    data class Ready(val snapshot: UsageSnapshot) : UsageWidgetState
    data class Error(val message: String, val cached: UsageSnapshot? = null) : UsageWidgetState
}
