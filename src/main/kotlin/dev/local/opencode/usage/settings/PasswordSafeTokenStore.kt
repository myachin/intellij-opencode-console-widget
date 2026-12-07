package dev.local.opencode.usage.settings

import com.intellij.credentialStore.CredentialAttributes

class PasswordSafeTokenStore(
    private val storage: CredentialStorage = IdeCredentialStorage()
) : TokenStore {
    private val attributes = CredentialAttributes(serviceName = "OpenCode", userName = "api-token")

    override fun getToken(): String? = storage.get(attributes)

    override fun setToken(token: String?) {
        storage.set(attributes, token?.takeIf { it.isNotBlank() })
    }
}
