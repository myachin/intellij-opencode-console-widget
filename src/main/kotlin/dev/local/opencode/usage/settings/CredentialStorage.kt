package dev.local.opencode.usage.settings

import com.intellij.credentialStore.CredentialAttributes
import com.intellij.ide.passwordSafe.PasswordSafe

interface CredentialStorage {
    fun get(attributes: CredentialAttributes): String?
    fun set(attributes: CredentialAttributes, value: String?)
}

class IdeCredentialStorage : CredentialStorage {
    override fun get(attributes: CredentialAttributes): String? =
        PasswordSafe.instance.getPassword(attributes)

    override fun set(attributes: CredentialAttributes, value: String?) {
        PasswordSafe.instance.setPassword(attributes, value)
    }
}
