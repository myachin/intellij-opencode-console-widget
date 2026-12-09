package dev.local.opencode.usage.ui

import com.intellij.icons.AllIcons
import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.util.IconLoader
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBUI
import dev.local.opencode.usage.refresh.UsageRefreshService
import dev.local.opencode.usage.settings.OpenCodeSettings
import dev.local.opencode.usage.state.UsageStateStore
import dev.local.opencode.usage.state.UsageWidgetState
import java.awt.BorderLayout
import java.awt.Cursor
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.beans.PropertyChangeListener
import javax.swing.JLabel
import javax.swing.JPanel

class UsageWidgetComponent(
    private val store: UsageStateStore = ApplicationManager.getApplication().getService(UsageStateStore::class.java),
    private val refreshOnDisplay: () -> Unit = {
        ApplicationManager.getApplication().getService(UsageRefreshService::class.java).refresh()
    },
    private val settings: OpenCodeSettings = OpenCodeSettings.getInstance()
) : JPanel(BorderLayout()), Disposable {
    private val label = JBLabel()
    private val logo = JLabel(IconLoader.getIcon(LOGO_PATH, UsageWidgetComponent::class.java)).apply {
        name = LOGO_NAME
        isOpaque = false
        border = JBUI.Borders.emptyRight(4)
    }
    private val listener = PropertyChangeListener {
        ApplicationManager.getApplication().invokeLater { render() }
    }

    init {
        isOpaque = false
        border = JBUI.Borders.empty(0, 8)
        add(logo, BorderLayout.WEST)
        add(label, BorderLayout.CENTER)
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) = UsageDetailsPopup.show(this@UsageWidgetComponent)
        })
        store.addListener(listener)
        render()
        if (store.state is UsageWidgetState.NoToken) {
            refreshOnDisplay()
        }
    }

    private fun render() {
        val render = WidgetPresenter.render(store.state, displayOptions())
        label.text = render.text
        label.icon = if (render.isError) AllIcons.General.Warning else null
        toolTipText = render.tooltip
    }

    private fun displayOptions() = WidgetDisplayOptions(
        showSpend = settings.show24hSpend,
        showMonthlyLimit = settings.showMonthlyLimit
    )

    override fun dispose() {
        store.removeListener(listener)
    }

    companion object {
        const val LOGO_NAME = "opencode.usage.logo"
        private const val LOGO_PATH = "/dev/local/opencode/usage/icons/opencode.svg"
    }
}
