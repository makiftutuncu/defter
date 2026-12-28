package dev.akif.defter.backend.storage

import dev.akif.defter.backend.session.SessionLookup
import dev.akif.defter.backend.session.SessionStore
import dev.akif.defter.domain.AccountId
import io.github.oshai.kotlinlogging.KotlinLogging
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.*
import java.sql.SQLException
import java.time.Clock
import java.time.OffsetDateTime

internal class PostgresSessionStore(
    private val database: PostgresDatabase,
    private val idleSeconds: Long,
    private val clock: Clock
) : SessionStore {
    override suspend fun create(accountId: AccountId, tokenDigest: String): Boolean =
        transaction("create", onFailure = false) {
            val now = OffsetDateTime.now(clock)
            SessionsTable.insert {
                it[SessionsTable.tokenDigest] = tokenDigest
                it[SessionsTable.accountId] = accountId.get
                it[SessionsTable.createdAt] = now
                it[SessionsTable.expiresAt] = now.plusSeconds(idleSeconds)
            }
            true
        }

    override suspend fun find(tokenDigest: String): SessionLookup =
        transaction("read", SessionLookup.Error) {
            val row = SessionsTable.select(SessionsTable.accountId)
                .where {
                    (SessionsTable.tokenDigest eq tokenDigest) and
                        SessionsTable.activeAt(OffsetDateTime.now(clock))
                }
                .singleOrNull()
            if (row == null) SessionLookup.Inactive else account(row)
        }

    override suspend fun renew(tokenDigest: String): SessionLookup =
        transaction("renew", SessionLookup.Error) {
            val row = SessionsTable.select(SessionsTable.accountId, SessionsTable.expiresAt)
                .where { SessionsTable.tokenDigest eq tokenDigest }
                .forUpdate().singleOrNull() ?: return@transaction SessionLookup.Inactive
            // A request can wait for the row lock until after the session expires.
            val now = OffsetDateTime.now(clock)
            val expiresAt = row[SessionsTable.expiresAt]
            if (!expiresAt.isAfter(now)) return@transaction SessionLookup.Inactive

            val result = account(row)
            if (result is SessionLookup.Active) {
                SessionsTable.update({ SessionsTable.tokenDigest eq tokenDigest }) {
                    it[SessionsTable.expiresAt] = maxOf(expiresAt, now.plusSeconds(idleSeconds))
                }
            }
            result
        }

    override suspend fun revoke(tokenDigest: String): Boolean =
        transaction("revoke", onFailure = false) {
            SessionsTable.deleteWhere { SessionsTable.tokenDigest eq tokenDigest }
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
            val state = failure.sqlState?.takeIf { it.matches(Regex("[A-Z0-9]{5}")) } ?: "unknown"
            logger.error { "Session database $operation failed (SQLSTATE $state)" }
            onFailure
        }

    private companion object {
        val logger = KotlinLogging.logger {}
    }
}
