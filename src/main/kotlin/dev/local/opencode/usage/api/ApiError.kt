package dev.local.opencode.usage.api

sealed class ApiError(open val message: String) {
    data class Unauthorized(override val message: String = "Token is invalid or expired") : ApiError(message)
    data class RateLimited(override val message: String = "Rate limit exceeded") : ApiError(message)
    data class Network(override val message: String = "Network error") : ApiError(message)
    data class MalformedResponse(override val message: String = "Malformed response") : ApiError(message)
    data class Server(val status: Int, override val message: String = "Server error") : ApiError(message)
}
