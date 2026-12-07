package dev.local.opencode.usage.ui

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.application.ApplicationManager
import dev.local.opencode.usage.refresh.UsageRefreshService

class RefreshUsageAction : AnAction() {
    override fun actionPerformed(e: AnActionEvent) {
        ApplicationManager.getApplication().getService(UsageRefreshService::class.java).refresh()
    }
}
