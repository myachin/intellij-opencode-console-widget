package dev.local.opencode.usage.refresh

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.util.Disposer
import dev.local.opencode.usage.api.HttpOpenCodeApi
import dev.local.opencode.usage.settings.OpenCodeSettings
import dev.local.opencode.usage.settings.PasswordSafeTokenStore
import dev.local.opencode.usage.state.UsageStateStore

class UsageRefreshService : Disposable {
    private val disposable = Disposer.newDisposable("OpenCodeUsageRefresh")
    private var engine: UsageRefreshEngine? = null

    private fun engine(): UsageRefreshEngine {
        engine?.let { return it }
        val created = UsageRefreshEngine(
            api = HttpOpenCodeApi(),
            tokenStore = PasswordSafeTokenStore(),
            settings = OpenCodeSettings.getInstance(),
            stateStore = ApplicationManager.getApplication().getService(UsageStateStore::class.java),
            scheduler = AlarmRefreshScheduler(disposable),
            runner = PlatformRefreshRunner()
        )
        engine = created
        return created
    }

    fun start() = engine().start()
    fun refresh() = engine().refresh()

    override fun dispose() {
        engine?.close()
        Disposer.dispose(disposable)
    }
}
