package dev.akif.defter.backend.storage

import dev.akif.defter.domain.Account
import dev.akif.defter.domain.PasswordHash
import dev.akif.defter.domain.Username
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.insert

internal object AccountsTable : Table("accounts") {
    const val EMAIL_UNIQUE = "accounts_email_key"
    const val USERNAME_UNIQUE = "accounts_username_key"

    val id = uuid("id")
    val email = text("email").uniqueIndex(EMAIL_UNIQUE)
    val username = varchar("username", Username.MAX_LENGTH).uniqueIndex(USERNAME_UNIQUE)
    val passwordHash = text("password_hash")
    val createdAt = instant("created_at")
    val updatedAt = instant("updated_at")
    override val primaryKey = PrimaryKey(id)

    context(_: JdbcTransaction)
    fun insertAccount(account: Account, passwordHash: PasswordHash) {
        AccountsTable.insert {
            it[AccountsTable.id] = account.id.get
            it[AccountsTable.email] = account.email.get
            it[AccountsTable.username] = account.username.get
            it[AccountsTable.passwordHash] = passwordHash.get
            it[AccountsTable.createdAt] = account.createdAt
            it[AccountsTable.updatedAt] = account.updatedAt
        }
    }
}
