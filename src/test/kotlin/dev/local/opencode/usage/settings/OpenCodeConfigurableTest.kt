package dev.local.opencode.usage.settings

import com.intellij.ui.TitledSeparator
import com.intellij.util.ui.UIUtil
import dev.local.opencode.usage.testutil.FakeOpenCodeApi
import dev.local.opencode.usage.testutil.FakeTokenStore
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import javax.swing.JButton
import javax.swing.JCheckBox

class OpenCodeConfigurableTest {
    @Test
    fun `settings expose only expected controls`() {
        val controller = SettingsController(FakeTokenStore(), OpenCodeSettings(), FakeOpenCodeApi()) {}
        val component = OpenCodeConfigurable(controller).createComponent()
        val labels = UIUtil.findComponentsOfType(component, JButton::class.java)
            .mapNotNull { it.text?.takeIf(String::isNotBlank) }
        assertTrue(labels.contains("Check token"))
        assertFalse(labels.any { it.contains("top-up", true) || it.contains("key", true) || it.contains("plan", true) })
    }

    @Test
    fun `settings show widget display controls`() {
        val controller = SettingsController(FakeTokenStore(), OpenCodeSettings(), FakeOpenCodeApi()) {}
        val component = OpenCodeConfigurable(controller).createComponent()

        val checkboxes = UIUtil.findComponentsOfType(component, JCheckBox::class.java)
            .associateBy { it.text }

        assertTrue(checkboxes.containsKey("Show 24-hour spend"))
        assertTrue(checkboxes.containsKey("Show monthly limit"))
        assertTrue(checkboxes.values.all { it.isSelected })

        val separator = UIUtil.findComponentOfType(component, TitledSeparator::class.java)
        assertEquals("Widget settings", separator?.text)
    }

    @Test
    fun `resetting display settings restores saved values`() {
        val settings = OpenCodeSettings()
        val controller = SettingsController(FakeTokenStore(), settings, FakeOpenCodeApi()) {}
        val configurable = OpenCodeConfigurable(controller)
        val component = configurable.createComponent()
        val spend = UIUtil.findComponentsOfType(component, JCheckBox::class.java)
            .first { it.text == "Show 24-hour spend" }

        spend.isSelected = false
        assertTrue(configurable.isModified())

        configurable.reset()

        assertFalse(configurable.isModified())
        assertTrue(spend.isSelected)
    }

    @Test
    fun `applying display settings persists them`() {
        val settings = OpenCodeSettings()
        var applied = 0
        val controller = SettingsController(FakeTokenStore(), settings, FakeOpenCodeApi()) { applied++ }
        val configurable = OpenCodeConfigurable(controller)
        val component = configurable.createComponent()
        val limit = UIUtil.findComponentsOfType(component, JCheckBox::class.java)
            .first { it.text == "Show monthly limit" }

        limit.isSelected = false
        configurable.apply()

        assertTrue(settings.show24hSpend)
        assertFalse(settings.showMonthlyLimit)
        assertEquals(1, applied)
    }
}
