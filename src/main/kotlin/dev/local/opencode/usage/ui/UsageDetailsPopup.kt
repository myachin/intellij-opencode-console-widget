package dev.local.opencode.usage.ui

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBUI
import dev.local.opencode.usage.refresh.UsageRefreshService
import dev.local.opencode.usage.settings.OpenCodeConfigurable
import dev.local.opencode.usage.state.UsageStateStore
import java.awt.BorderLayout
import java.awt.FlowLayout
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel

object UsageDetailsPopup {
    fun show(anchor: JComponent) {
        val state = ApplicationManager.getApplication().getService(UsageStateStore::class.java).state
        val model = DetailsPresenter.from(state)
        val text = buildString {
            append("24h spend: ").append(model.spend).append("<br/>")
            if (model.monthlyUsed != null) append("Monthly used: ").append(model.monthlyUsed).append("<br/>")
            if (model.monthlyLimit != null) append("Monthly limit: ").append(model.monthlyLimit).append("<br/>")
            if (model.resetsAt != null) append("Resets at: ").append(model.resetsAt).append("<br/>")
            if (model.lastUpdated != null) append("Updated: ").append(model.lastUpdated).append("<br/>")
            if (model.error != null) append("<b>").append(model.error).append("</b>")
        }
        val refresh = JButton(if (model.canRetry) "Retry" else "Refresh")
        refresh.addActionListener {
            ApplicationManager.getApplication().getService(UsageRefreshService::class.java).refresh()
        }
        val settings = JButton("Settings")
        settings.addActionListener {
            ShowSettingsUtil.getInstance().showSettingsDialog(null, OpenCodeConfigurable::class.java)
        }
        val buttons = JPanel(FlowLayout(FlowLayout.RIGHT)).apply {
            add(refresh)
            add(settings)
        }
        val panel = JPanel(BorderLayout(0, 8)).apply {
            border = JBUI.Borders.empty(12)
            add(JBLabel("<html>$text</html>"), BorderLayout.CENTER)
            add(buttons, BorderLayout.SOUTH)
        }
        JBPopupFactory.getInstance()
            .createComponentPopupBuilder(panel, null)
            .setTitle("OpenCode Usage")
            .setResizable(false)
            .createPopup()
            .showUnderneathOf(anchor)
    }
}
