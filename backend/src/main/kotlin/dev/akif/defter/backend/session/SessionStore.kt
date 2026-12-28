package dev.akif.defter.backend.session

import dev.akif.defter.domain.AccountId

internal interface SessionStore {
    suspend fun create(accountId: AccountId, tokenDigest: String): Boolean

    suspend fun find(tokenDigest: String): SessionLookup

    suspend fun renew(tokenDigest: String): SessionLookup

    suspend fun revoke(tokenDigest: String): Boolean
}
