package dev.akif.defter.backend.storage

import dev.akif.defter.backend.account.AccountField
import dev.akif.defter.backend.account.AccountStore
import dev.akif.defter.backend.account.RegistrationResult
import dev.akif.defter.domain.Account
import dev.akif.defter.domain.PasswordHash
import io.github.oshai.kotlinlogging.KotlinLogging
import org.postgresql.util.PSQLException
import org.postgresql.util.PSQLState
import java.sql.SQLException
import kotlin.time.Clock

internal class PostgresAccountStore(
    private val database: PostgresDatabase,
    private val idleSeconds: Long,
    private val clock: Clock
) : AccountStore {
    override suspend fun createWithSession(
        account: Account,
        passwordHash: PasswordHash,
        tokenDigest: String
    ): RegistrationResult<Unit> =
        try {
            database.transaction {
                maxAttempts = 1
                AccountsTable.insertAccount(account, passwordHash)
                SessionsTable.insertSession(account.id, tokenDigest, idleSeconds, clock.now())
                RegistrationResult.Created(Unit)
            }
        } catch (failure: SQLException) {
            val field = failure.duplicateField()
            if (field != null) {
                RegistrationResult.Duplicate(field)
            } else {
                logger.error(failure) { "Account registration failed" }
                RegistrationResult.Error
            }
        }

    private fun SQLException.duplicateField(): AccountField? {
        val postgres = this as? PSQLException ?: cause as? PSQLException ?: return null
        if (postgres.sqlState != PSQLState.UNIQUE_VIOLATION.state) return null
        return when (postgres.serverErrorMessage?.constraint) {
            AccountsTable.EMAIL_UNIQUE -> AccountField.EMAIL
            AccountsTable.USERNAME_UNIQUE -> AccountField.USERNAME
            else -> null
        }
    }

    private companion object {
        val logger = KotlinLogging.logger {}
    }
}
