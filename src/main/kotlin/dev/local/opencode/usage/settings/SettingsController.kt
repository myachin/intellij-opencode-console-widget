package dev.local.opencode.usage.settings

import com.intellij.openapi.application.ApplicationManager
import dev.local.opencode.usage.api.ApiResult
import dev.local.opencode.usage.api.HttpOpenCodeApi
import dev.local.opencode.usage.api.OpenCodeApi
import dev.local.opencode.usage.refresh.UsageRefreshService

data class SettingsModel(val token: String?, val intervalMinutes: Int) {
    override fun toString(): String = "SettingsModel(token=<redacted>, intervalMinutes=$intervalMinutes)"
}

class SettingsController(
    private val tokenStore: TokenStore,
    private val settings: OpenCodeSettings,
    private val api: OpenCodeApi,
    private val onApplied: () -> Unit
) {
    constructor() : this(
        PasswordSafeTokenStore(),
        OpenCodeSettings.getInstance(),
        HttpOpenCodeApi(),
        onApplied = {
            ApplicationManager.getApplication().getService(UsageRefreshService::class.java).refresh()
        }
    )

    fun load(): SettingsModel = SettingsModel(tokenStore.getToken(), settings.refreshIntervalMinutes)

    fun apply(token: String?, intervalMinutes: Int): Result<Unit> {
        if (intervalMinutes !in OpenCodeSettings.MIN_INTERVAL..OpenCodeSettings.MAX_INTERVAL) {
            return Result.failure(IllegalArgumentException("Interval must be between 1 and 60 minutes"))
        }
        tokenStore.setToken(token)
        settings.refreshIntervalMinutes = intervalMinutes
        onApplied()
        return Result.success(Unit)
    }

    fun checkToken(token: String): ApiResult<Unit> = api.validateToken(token)
}
