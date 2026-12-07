package dev.local.opencode.usage.settings

import com.intellij.openapi.options.SearchableConfigurable
import javax.swing.JComponent

class OpenCodeConfigurable(
    private val controller: SettingsController
) : SearchableConfigurable {
    constructor() : this(SettingsController())

    private var panel: SettingsPanel? = null

    override fun getId(): String = "dev.local.opencode.usage.settings"
    override fun getDisplayName(): String = "OpenCode"

    override fun createComponent(): JComponent {
        val created = SettingsPanel(controller, controller.load())
        panel = created
        return created.component
    }

    override fun isModified(): Boolean = panel?.isModified() ?: false

    override fun apply() {
        panel?.apply()?.onSuccess { panel?.reset(controller.load()) }
    }

    override fun reset() {
        panel?.reset(controller.load())
    }

    override fun disposeUIResources() {
        panel = null
    }
}
