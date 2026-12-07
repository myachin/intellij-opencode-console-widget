package dev.local.opencode.usage.testutil

import dev.local.opencode.usage.settings.TokenStore

class FakeTokenStore(@JvmField var token: String? = null) : TokenStore {
    override fun getToken(): String? = token
    override fun setToken(token: String?) { this.token = token }
}
