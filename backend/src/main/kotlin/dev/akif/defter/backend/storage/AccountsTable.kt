package dev.akif.defter.backend.storage

import org.jetbrains.exposed.v1.core.Table

internal object AccountsTable : Table("accounts") {
    val id = uuid("id")
    override val primaryKey = PrimaryKey(id)
}
