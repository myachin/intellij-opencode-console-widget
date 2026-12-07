package dev.local.opencode.usage.testutil

import dev.local.opencode.usage.refresh.RefreshRunner

class DirectRefreshRunner : RefreshRunner {
    override fun run(task: () -> Unit) = task()
}
