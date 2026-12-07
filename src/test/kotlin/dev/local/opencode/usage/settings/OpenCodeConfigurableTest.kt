package dev.local.opencode.usage.settings

import com.intellij.util.ui.UIUtil
import dev.local.opencode.usage.testutil.FakeOpenCodeApi
import dev.local.opencode.usage.testutil.FakeTokenStore
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import javax.swing.JButton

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
}
