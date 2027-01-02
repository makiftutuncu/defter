package dev.akif.defter.backend.storage

import dev.akif.defter.domain.AccountId
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.jdbc.*
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

internal object SessionsTable : Table("sessions") {
    val tokenDigest = varchar("token_digest", 64)
    val accountId = reference("account_id", AccountsTable.id)
    val createdAt = instant("created_at")
    val expiresAt = instant("expires_at")
    override val primaryKey = PrimaryKey(tokenDigest)

    context(_: JdbcTransaction)
    fun insertSession(accountId: AccountId, tokenDigest: String, idleSeconds: Long, now: Instant) {
        SessionsTable.insert {
            it[SessionsTable.tokenDigest] = tokenDigest
            it[SessionsTable.accountId] = accountId.get
            it[SessionsTable.createdAt] = now
            it[SessionsTable.expiresAt] = now + idleSeconds.seconds
        }
    }

    context(_: JdbcTransaction)
    fun findActive(tokenDigest: String, now: Instant): ResultRow? {
        // PostgreSQL stores microseconds. Rounding up could expire the session before its deadline.
        val cutoff = now - (now.nanosecondsOfSecond % 1_000).nanoseconds
        return SessionsTable.select(SessionsTable.accountId)
            .where { (SessionsTable.tokenDigest eq tokenDigest) and (SessionsTable.expiresAt greater cutoff) }
            .singleOrNull()
    }

    context(_: JdbcTransaction)
    fun lockForRenewal(tokenDigest: String): ResultRow? =
        SessionsTable.select(SessionsTable.accountId, SessionsTable.expiresAt)
            .where { SessionsTable.tokenDigest eq tokenDigest }
            .forUpdate()
            .singleOrNull()

    context(_: JdbcTransaction)
    fun updateExpiry(tokenDigest: String, expiresAt: Instant) {
        SessionsTable.update({ SessionsTable.tokenDigest eq tokenDigest }) {
            it[SessionsTable.expiresAt] = expiresAt
        }
    }

    context(_: JdbcTransaction)
    fun deleteSession(tokenDigest: String) {
        SessionsTable.deleteWhere { SessionsTable.tokenDigest eq tokenDigest }
    }
}
