package dev.akif.defter.backend.account

import dev.akif.defter.backend.session.SessionToken
import dev.akif.defter.domain.Account
import dev.akif.defter.domain.AccountId
import dev.akif.defter.domain.Email
import dev.akif.defter.domain.Password
import dev.akif.defter.domain.Username
import kotlin.time.Instant

internal class AccountService(private val store: AccountStore) {
    suspend fun register(
        email: Email,
        username: Username,
        password: Password,
        now: Instant
    ): RegistrationResult<String> {
        val account = Account(AccountId.random(), email, username, createdAt = now, updatedAt = now)
        val passwordHash = PasswordHashing.hash(password)
        val token = SessionToken.generate()
        return when (val result = store.createWithSession(account, passwordHash, SessionToken.digest(token))) {
            is RegistrationResult.Created -> RegistrationResult.Created(token)
            is RegistrationResult.Duplicate -> result
            RegistrationResult.Error -> RegistrationResult.Error
        }
    }
}
