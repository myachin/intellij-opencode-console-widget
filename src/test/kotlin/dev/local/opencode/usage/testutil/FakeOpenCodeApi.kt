package dev.local.opencode.usage.testutil

import dev.local.opencode.usage.api.ApiResult
import dev.local.opencode.usage.api.OpenCodeApi
import dev.local.opencode.usage.domain.GoStatus
import dev.local.opencode.usage.domain.UsageSummary

class FakeOpenCodeApi(
    var usage: ApiResult<UsageSummary> = ApiResult.Success(UsageSummary(0)),
    var status: ApiResult<GoStatus> = ApiResult.Success(GoStatus(null, null, null)),
    var validate: ApiResult<Unit> = ApiResult.Success(Unit)
) : OpenCodeApi {
    var calls: Int = 0

    override fun fetchUsageSummary(token: String): ApiResult<UsageSummary> {
        calls++
        return usage
    }

    override fun fetchGoStatus(token: String): ApiResult<GoStatus> {
        calls++
        return status
    }

    override fun validateToken(token: String): ApiResult<Unit> {
        calls++
        return validate
    }
}
