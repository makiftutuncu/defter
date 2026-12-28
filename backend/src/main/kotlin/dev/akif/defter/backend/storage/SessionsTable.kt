package dev.akif.defter.backend.storage

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone
import java.time.OffsetDateTime

internal object SessionsTable : Table("sessions") {
    val tokenDigest = varchar("token_digest", 64)
    val accountId = reference("account_id", AccountsTable.id)
    val createdAt = timestampWithTimeZone("created_at")
    val expiresAt = timestampWithTimeZone("expires_at")
    override val primaryKey = PrimaryKey(tokenDigest)

    fun activeAt(time: OffsetDateTime) =
        expiresAt greater time
}
