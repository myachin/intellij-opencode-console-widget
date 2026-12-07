package dev.local.opencode.usage.refresh

import com.intellij.openapi.Disposable
import com.intellij.util.Alarm

class AlarmRefreshScheduler(parent: Disposable) : RefreshScheduler, Disposable {
    private val alarm = Alarm(Alarm.ThreadToUse.POOLED_THREAD, parent)

    override fun schedule(delayMillis: Long, task: () -> Unit) {
        alarm.cancelAllRequests()
        alarm.addRequest({ task() }, delayMillis)
    }

    override fun cancel() {
        alarm.cancelAllRequests()
    }

    override fun dispose() = cancel()
}
