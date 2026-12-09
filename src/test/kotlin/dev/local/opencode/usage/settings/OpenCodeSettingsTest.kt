package dev.local.opencode.usage.settings

import com.intellij.openapi.util.JDOMUtil
import com.intellij.util.xmlb.XmlSerializer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OpenCodeSettingsTest {
    @Test
    fun `default interval is ten minutes`() {
        assertEquals(10, OpenCodeSettings().refreshIntervalMinutes)
    }

    @Test
    fun `clamps interval to valid range`() {
        val settings = OpenCodeSettings()
        settings.refreshIntervalMinutes = 0
        assertEquals(1, settings.refreshIntervalMinutes)
        settings.refreshIntervalMinutes = 61
        assertEquals(60, settings.refreshIntervalMinutes)
    }

    @Test
    fun `state has no token field`() {
        val names = OpenCodeSettings.State::class.java.declaredFields.map { it.name.lowercase() }
        assertFalse(names.any { it.contains("token") })
    }

    @Test
    fun `widget display settings are enabled by default`() {
        val settings = OpenCodeSettings()
        assertTrue(settings.show24hSpend)
        assertTrue(settings.showMonthlyLimit)
    }

    @Test
    fun `state defaults enable both widget indicators`() {
        val state = OpenCodeSettings.State()
        assertTrue(state.show24hSpend)
        assertTrue(state.showMonthlyLimit)
    }

    @Test
    fun `old state xml without display fields enables both indicators`() {
        val element = JDOMUtil.load(
            """<state><option name="refreshIntervalMinutes" value="25" /></state>"""
        )

        val state = XmlSerializer.deserialize(element, OpenCodeSettings.State::class.java)

        assertEquals(25, state.refreshIntervalMinutes)
        assertTrue(state.show24hSpend)
        assertTrue(state.showMonthlyLimit)
    }

    @Test
    fun `stores widget display settings independently`() {
        val settings = OpenCodeSettings()
        settings.show24hSpend = false
        assertFalse(settings.show24hSpend)
        assertTrue(settings.showMonthlyLimit)

        settings.showMonthlyLimit = false
        assertFalse(settings.showMonthlyLimit)
    }
}
