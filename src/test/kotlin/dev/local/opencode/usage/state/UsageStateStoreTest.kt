package dev.local.opencode.usage.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.beans.PropertyChangeListener

class UsageStateStoreTest {
    @Test
    fun `notifies listeners on update`() {
        val store = UsageStateStore()
        var received: UsageWidgetState? = null
        val listener = PropertyChangeListener { received = it.newValue as UsageWidgetState }
        store.addListener(listener)
        store.update(UsageWidgetState.NoToken)
        assertEquals(UsageWidgetState.NoToken, received)
        store.removeListener(listener)
    }
}
