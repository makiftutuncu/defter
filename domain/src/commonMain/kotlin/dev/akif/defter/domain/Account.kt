package dev.akif.defter.domain

import kotlin.time.Instant

data class Account(
    val id: AccountId,
    val email: Email,
    val username: Username,
    val createdAt: Instant,
    val updatedAt: Instant
)
