package dev.local.opencode.usage.settings

interface TokenStore {
    fun getToken(): String?
    fun setToken(token: String?)
}
