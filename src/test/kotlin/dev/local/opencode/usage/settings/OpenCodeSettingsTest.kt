package dev.local.opencode.usage.settings

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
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
}
