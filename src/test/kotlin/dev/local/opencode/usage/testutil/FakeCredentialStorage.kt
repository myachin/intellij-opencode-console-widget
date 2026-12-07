package dev.local.opencode.usage.testutil

import com.intellij.credentialStore.CredentialAttributes
import dev.local.opencode.usage.settings.CredentialStorage

class FakeCredentialStorage : CredentialStorage {
    var value: String? = null
    override fun get(attributes: CredentialAttributes): String? = value
    override fun set(attributes: CredentialAttributes, value: String?) { this.value = value }
}
