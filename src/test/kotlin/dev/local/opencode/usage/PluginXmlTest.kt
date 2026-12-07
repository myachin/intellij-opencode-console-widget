package dev.local.opencode.usage

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PluginXmlTest {
    private val pluginXml: String = requireNotNull(
        javaClass.classLoader.getResource("META-INF/plugin.xml")
    ).readText()

    @Test
    fun `main toolbar actions target a registered new UI group`() {
        assertTrue(pluginXml.contains("id=\"OpenCode.UsageWidget\""))
        assertTrue(pluginXml.contains("id=\"OpenCode.Refresh\""))
        assertTrue(
            pluginXml.contains("group-id=\"MainToolbarRight\""),
            "WebStorm 2026.3 registers MainToolbarNewUI/MainToolbarRight, not MainToolbar"
        )
        assertFalse(pluginXml.contains("group-id=\"MainToolbar\""))
    }
}
