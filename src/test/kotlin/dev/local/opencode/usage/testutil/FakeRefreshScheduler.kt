package dev.local.opencode.usage.testutil

import dev.local.opencode.usage.refresh.RefreshScheduler

class FakeRefreshScheduler : RefreshScheduler {
    var delayMillis: Long? = null
    var task: (() -> Unit)? = null
    var cancelled = false

    override fun schedule(delayMillis: Long, task: () -> Unit) {
        this.delayMillis = delayMillis
        this.task = task
    }

    override fun cancel() { cancelled = true }
    fun runNext() { task?.invoke() }
}
