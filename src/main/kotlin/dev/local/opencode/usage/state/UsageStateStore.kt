package dev.local.opencode.usage.state

import java.beans.PropertyChangeListener
import java.beans.PropertyChangeSupport

class UsageStateStore {
    private val support = PropertyChangeSupport(this)

    @Volatile
    var state: UsageWidgetState = UsageWidgetState.NoToken
        private set

    fun update(newState: UsageWidgetState) {
        state = newState
        support.firePropertyChange(PROP_STATE, null, newState)
    }

    fun addListener(listener: PropertyChangeListener) =
        support.addPropertyChangeListener(PROP_STATE, listener)

    fun removeListener(listener: PropertyChangeListener) =
        support.removePropertyChangeListener(PROP_STATE, listener)

    companion object { const val PROP_STATE = "state" }
}
