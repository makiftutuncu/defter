package dev.akif.defter.backend.storage

import dev.akif.defter.backend.session.SessionLookup
import dev.akif.defter.backend.session.SessionStore
import dev.akif.defter.domain.AccountId
import io.github.oshai.kotlinlogging.KotlinLogging
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import java.sql.SQLException
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

internal class PostgresSessionStore(
    private val database: PostgresDatabase,
    private val idleSeconds: Long,
    private val clock: Clock
) : SessionStore {
    override suspend fun create(accountId: AccountId, tokenDigest: String): Boolean =
        transaction("create", onFailure = false) {
            SessionsTable.insertSession(accountId, tokenDigest, idleSeconds, clock.now())
            true
        }

    override suspend fun find(tokenDigest: String): SessionLookup =
        transaction("read", SessionLookup.Error) {
            val row = SessionsTable.findActive(tokenDigest, clock.now())
            if (row == null) SessionLookup.Inactive else account(row)
        }

    override suspend fun renew(tokenDigest: String): SessionLookup =
        transaction("renew", SessionLookup.Error) {
            val row = SessionsTable.lockForRenewal(tokenDigest) ?: return@transaction SessionLookup.Inactive
            // A request can wait for the row lock until after the session expires.
            val now = clock.now()
            val expiresAt = row[SessionsTable.expiresAt]
            if (expiresAt <= now) return@transaction SessionLookup.Inactive

            val result = account(row)
            if (result is SessionLookup.Active) {
                SessionsTable.updateExpiry(tokenDigest, maxOf(expiresAt, now + idleSeconds.seconds))
            }
            result
        }

    override suspend fun revoke(tokenDigest: String): Boolean =
        transaction("revoke", onFailure = false) {
            SessionsTable.deleteSession(tokenDigest)
            true
        }

    private fun account(row: ResultRow): SessionLookup {
        val accountId = AccountId.orNull(row[SessionsTable.accountId])
        if (accountId != null) return SessionLookup.Active(accountId)
        logger.error { "Invalid account identifier in the session database" }
        return SessionLookup.Error
    }

    private suspend fun <T> transaction(operation: String, onFailure: T, block: JdbcTransaction.() -> T): T =
        try {
            database.transaction(block)
        } catch (failure: SQLException) {
            logger.error(failure) { "Session database $operation failed" }
            onFailure
        }

    private companion object {
        val logger = KotlinLogging.logger {}
    }
}
