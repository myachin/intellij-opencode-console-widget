package dev.local.opencode.usage.testutil

import dev.local.opencode.usage.refresh.RefreshRunner

class ManualRefreshRunner : RefreshRunner {
    private val tasks = ArrayDeque<() -> Unit>()
    override fun run(task: () -> Unit) { tasks.addLast(task) }
    fun runNext() = tasks.removeFirst().invoke()
    val pending: Int get() = tasks.size
}
