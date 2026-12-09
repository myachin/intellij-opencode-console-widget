package dev.local.opencode.usage.settings

import com.intellij.openapi.application.ApplicationManager
import dev.local.opencode.usage.api.ApiResult
import dev.local.opencode.usage.api.HttpOpenCodeApi
import dev.local.opencode.usage.api.OpenCodeApi
import dev.local.opencode.usage.refresh.UsageRefreshService

data class SettingsModel(
    val token: String?,
    val intervalMinutes: Int,
    val show24hSpend: Boolean = true,
    val showMonthlyLimit: Boolean = true
) {
    override fun toString(): String =
        "SettingsModel(token=<redacted>, intervalMinutes=$intervalMinutes, " +
            "show24hSpend=$show24hSpend, showMonthlyLimit=$showMonthlyLimit)"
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

    fun load(): SettingsModel = SettingsModel(
        token = tokenStore.getToken(),
        intervalMinutes = settings.refreshIntervalMinutes,
        show24hSpend = settings.show24hSpend,
        showMonthlyLimit = settings.showMonthlyLimit
    )

    fun apply(
        token: String?,
        intervalMinutes: Int,
        show24hSpend: Boolean,
        showMonthlyLimit: Boolean
    ): Result<Unit> {
        if (intervalMinutes !in OpenCodeSettings.MIN_INTERVAL..OpenCodeSettings.MAX_INTERVAL) {
            return Result.failure(IllegalArgumentException("Interval must be between 1 and 60 minutes"))
        }
        tokenStore.setToken(token)
        settings.refreshIntervalMinutes = intervalMinutes
        settings.show24hSpend = show24hSpend
        settings.showMonthlyLimit = showMonthlyLimit
        onApplied()
        return Result.success(Unit)
    }

    fun checkToken(token: String): ApiResult<Unit> = api.validateToken(token)
}
