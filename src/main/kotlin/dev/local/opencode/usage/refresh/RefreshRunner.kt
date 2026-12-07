package dev.local.opencode.usage.refresh

interface RefreshRunner {
    fun run(task: () -> Unit)
}
