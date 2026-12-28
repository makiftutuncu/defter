package dev.akif.defter.backend.session

import dev.akif.defter.domain.AccountId

internal class SessionService(private val store: SessionStore) {
    suspend fun issue(accountId: AccountId): String? {
        val token = SessionToken.generate()
        return if (store.create(accountId, SessionToken.digest(token))) token else null
    }

    suspend fun authenticate(token: String): SessionLookup =
        if (SessionToken.isValid(token)) store.find(SessionToken.digest(token)) else SessionLookup.Inactive

    suspend fun renew(token: String): SessionLookup =
        if (SessionToken.isValid(token)) store.renew(SessionToken.digest(token)) else SessionLookup.Inactive

    suspend fun revoke(token: String): Boolean =
        !SessionToken.isValid(token) || store.revoke(SessionToken.digest(token))
}
