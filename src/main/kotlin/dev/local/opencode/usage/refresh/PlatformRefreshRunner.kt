package dev.local.opencode.usage.refresh

import com.intellij.openapi.application.ApplicationManager

class PlatformRefreshRunner : RefreshRunner {
    override fun run(task: () -> Unit) {
        ApplicationManager.getApplication().executeOnPooledThread(Runnable { task() })
    }
}
