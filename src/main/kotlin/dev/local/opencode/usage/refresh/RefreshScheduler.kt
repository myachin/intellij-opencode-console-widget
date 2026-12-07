package dev.local.opencode.usage.refresh

interface RefreshScheduler {
    fun schedule(delayMillis: Long, task: () -> Unit)
    fun cancel()
}
