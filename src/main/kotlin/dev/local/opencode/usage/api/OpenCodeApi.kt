package dev.local.opencode.usage.api

import dev.local.opencode.usage.domain.GoStatus
import dev.local.opencode.usage.domain.UsageSummary

interface OpenCodeApi {
    fun fetchUsageSummary(token: String): ApiResult<UsageSummary>
    fun fetchGoStatus(token: String): ApiResult<GoStatus>
    fun validateToken(token: String): ApiResult<Unit>
}
