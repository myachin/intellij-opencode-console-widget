package dev.local.opencode.usage.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage

@State(name = "OpenCodeSettings", storages = [Storage("opencode.xml")])
class OpenCodeSettings : PersistentStateComponent<OpenCodeSettings.State> {
    data class State(
        var refreshIntervalMinutes: Int = DEFAULT_INTERVAL_MINUTES,
        var show24hSpend: Boolean = true,
        var showMonthlyLimit: Boolean = true
    )

    private var myState = State()

    override fun getState(): State = myState
    override fun loadState(state: State) { myState = state }

    var refreshIntervalMinutes: Int
        get() = myState.refreshIntervalMinutes.coerceIn(MIN_INTERVAL, MAX_INTERVAL)
        set(value) { myState.refreshIntervalMinutes = value.coerceIn(MIN_INTERVAL, MAX_INTERVAL) }

    var show24hSpend: Boolean
        get() = myState.show24hSpend
        set(value) { myState.show24hSpend = value }

    var showMonthlyLimit: Boolean
        get() = myState.showMonthlyLimit
        set(value) { myState.showMonthlyLimit = value }

    companion object {
        const val DEFAULT_INTERVAL_MINUTES = 10
        const val MIN_INTERVAL = 1
        const val MAX_INTERVAL = 60

        fun getInstance(): OpenCodeSettings =
            ApplicationManager.getApplication().getService(OpenCodeSettings::class.java)
    }
}
