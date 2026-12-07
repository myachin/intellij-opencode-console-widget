package dev.local.opencode.usage.settings

import dev.local.opencode.usage.api.ApiResult
import dev.local.opencode.usage.api.OpenCodeApi

data class SettingsModel(val token: String?, val intervalMinutes: Int)

class SettingsController(
    private val tokenStore: TokenStore,
    private val settings: OpenCodeSettings,
    private val api: OpenCodeApi,
    private val onApplied: () -> Unit
) {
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
