package dev.local.opencode.usage

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.StartupActivity
import dev.local.opencode.usage.refresh.UsageRefreshService

class OpenCodeStartupActivity : StartupActivity {
    override fun runActivity(project: Project) {
        ApplicationManager.getApplication().getService(UsageRefreshService::class.java).start()
    }
}
