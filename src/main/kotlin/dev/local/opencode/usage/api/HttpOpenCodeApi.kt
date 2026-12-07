package dev.local.opencode.usage.api

import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.intellij.util.io.HttpRequests
import dev.local.opencode.usage.domain.GoStatus
import dev.local.opencode.usage.domain.UsageSummary
import java.io.IOException
import java.net.HttpURLConnection
import java.time.Instant

class HttpOpenCodeApi(
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val gson: Gson = Gson(),
    private val connectTimeoutMs: Int = 5_000,
    private val readTimeoutMs: Int = 10_000
) : OpenCodeApi {
    override fun fetchUsageSummary(token: String): ApiResult<UsageSummary> =
        get("$baseUrl/usage/summary?range=24h", token) { body ->
            val dto = gson.fromJson(body, UsageSummaryDto::class.java)
            val micro = dto?.totalCostMicroCents?.toLongOrNull()
                ?: return@get ApiResult.Failure(ApiError.MalformedResponse("Missing totalCostMicroCents"))
            ApiResult.Success(UsageSummary(micro))
        }

    override fun fetchGoStatus(token: String): ApiResult<GoStatus> =
        get("$baseUrl/go/status", token) { body ->
            val dto = gson.fromJson(body, GoStatusDto::class.java)
            val month = dto?.access?.meters?.month
            val limit = month?.limitMicroCents?.toLongOrNull()
            val used = month?.usedMicroCents?.toLongOrNull()
            val resets = month?.resetsAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
            if (month != null && (limit == null || used == null)) {
                return@get ApiResult.Failure(ApiError.MalformedResponse("Invalid month meter"))
            }
            ApiResult.Success(GoStatus(used, limit, resets))
        }

    override fun validateToken(token: String): ApiResult<Unit> =
        when (val result = fetchGoStatus(token)) {
            is ApiResult.Success -> ApiResult.Success(Unit)
            is ApiResult.Failure -> result
        }

    private fun <T> get(url: String, token: String, parse: (String) -> ApiResult<T>): ApiResult<T> {
        return try {
            HttpRequests.request(url)
                .connectTimeout(connectTimeoutMs)
                .readTimeout(readTimeoutMs)
                .followRedirects(false)
                .throwStatusCodeException(false)
                .tuner { connection ->
                    connection.setRequestProperty("Authorization", "Bearer $token")
                    connection.setRequestProperty("Accept", "application/json")
                }
                .connect { request ->
                    val connection = request.connection as HttpURLConnection
                    when (val status = connection.responseCode) {
                        401 -> ApiResult.Failure(ApiError.Unauthorized())
                        429 -> ApiResult.Failure(ApiError.RateLimited())
                        in 200..299 -> parse(request.readString())
                        in 300..399 -> ApiResult.Failure(ApiError.Server(status, "Redirect not allowed"))
                        in 500..599 -> ApiResult.Failure(ApiError.Server(status))
                        else -> ApiResult.Failure(ApiError.Server(status, "Unexpected status $status"))
                    }
                }
        } catch (e: JsonSyntaxException) {
            ApiResult.Failure(ApiError.MalformedResponse())
        } catch (e: IOException) {
            ApiResult.Failure(ApiError.Network())
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://opencode.ai/console/api"
    }
}
