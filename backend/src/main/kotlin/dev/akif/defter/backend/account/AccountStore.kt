package dev.akif.defter.backend.account

import dev.akif.defter.domain.Account
import dev.akif.defter.domain.PasswordHash

internal interface AccountStore {
    suspend fun createWithSession(
        account: Account,
        passwordHash: PasswordHash,
        tokenDigest: String
    ): RegistrationResult<Unit>
}
