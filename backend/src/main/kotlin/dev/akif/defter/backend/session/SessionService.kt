package dev.akif.defter.backend.session

import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

internal class SessionService(private val store: SessionStore) {
    suspend fun authenticate(token: String): SessionLookup =
        lookup(token, store::find)

    suspend fun renew(token: String): SessionLookup =
        lookup(token, store::renew)

    suspend fun revoke(token: String): Boolean =
        !SessionToken.isValid(token) || store.revoke(SessionToken.digest(token))

    private suspend fun lookup(token: String, resolve: suspend (String) -> SessionLookup): SessionLookup {
        val result = if (SessionToken.isValid(token)) resolve(SessionToken.digest(token)) else SessionLookup.Inactive
        if (result == SessionLookup.Inactive) {
            logger.debug { "Session authentication rejected an invalid or expired session" }
        }
        return result
    }
}
