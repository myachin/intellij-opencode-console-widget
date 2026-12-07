package dev.local.opencode.usage.ui

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.Presentation
import com.intellij.openapi.actionSystem.ex.CustomComponentAction
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.util.Disposer
import javax.swing.JComponent

class OpenCodeUsageWidgetAction : AnAction(), CustomComponentAction {
    override fun createCustomComponent(presentation: Presentation, place: String): JComponent {
        val component = UsageWidgetComponent()
        Disposer.register(ApplicationManager.getApplication(), component)
        return component
    }

    override fun actionPerformed(e: AnActionEvent) = Unit

    override fun update(e: AnActionEvent) {
        e.presentation.isEnabledAndVisible = true
    }
}
