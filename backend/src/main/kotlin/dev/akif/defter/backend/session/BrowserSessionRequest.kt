package dev.akif.defter.backend.session

import dev.akif.defter.backend.DefterConfiguration
import dev.akif.defter.domain.AccountId
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.server.application.ApplicationCall
import kotlinx.coroutines.currentCoroutineContext
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

internal suspend fun currentSessionRequest(): BrowserSessionRequest =
    checkNotNull(currentCoroutineContext()[BrowserSessionRequest])

internal enum class StartSessionResult { STARTED, FORBIDDEN, ERROR }

internal enum class SignOutResult { SIGNED_OUT, DUPLICATE_COOKIES, FORBIDDEN, ERROR }

internal class BrowserSessionRequest(
    private val call: ApplicationCall,
    private val service: SessionService,
    private val sessions: DefterConfiguration.Sessions
) : AbstractCoroutineContextElement(Key) {
    companion object Key : CoroutineContext.Key<BrowserSessionRequest> {
        private val logger = KotlinLogging.logger {}
    }

    val cookie = SessionCookie(sessions.cookieName, sessions.secure, sessions.idleSeconds)

    suspend fun findAccount(): SessionLookup {
        val token = sessionToken() ?: return SessionLookup.Inactive
        return logInactive(service.authenticate(token))
    }

    suspend fun renew(): SessionLookup {
        val token = sessionToken() ?: return SessionLookup.Inactive
        val result = logInactive(service.renew(token))
        if (result is SessionLookup.Active) cookie.write(call, token)
        return result
    }

    suspend fun start(accountId: AccountId): StartSessionResult {
        if (!sessions.matchesBrowserOrigin(call)) {
            logger.warn { "Session creation rejected for an untrusted browser origin" }
            return StartSessionResult.FORBIDDEN
        }
        val token = service.issue(accountId) ?: return StartSessionResult.ERROR
        cookie.write(call, token)
        return StartSessionResult.STARTED
    }

    suspend fun signOut(): SignOutResult {
        if (!sessions.matchesBrowserOrigin(call)) {
            logger.warn { "Sign-out rejected for an untrusted browser origin" }
            return SignOutResult.FORBIDDEN
        }
        val tokens = cookie.tokens(call)
        if (tokens.size > 1) {
            logger.warn { "Sign-out rejected because the request contains multiple session cookies" }
            return SignOutResult.DUPLICATE_COOKIES
        }
        val token = tokens.singleOrNull()
        if (token != null && !service.revoke(token)) return SignOutResult.ERROR
        cookie.write(call, null)
        return SignOutResult.SIGNED_OUT
    }

    private fun sessionToken(): String? {
        val tokens = cookie.tokens(call)
        when {
            tokens.isEmpty() -> logger.debug { "Session authentication requires a cookie" }
            tokens.size > 1 -> logger.warn { "Session authentication rejected multiple session cookies" }
        }
        return tokens.singleOrNull()
    }

    private fun logInactive(result: SessionLookup): SessionLookup {
        if (result == SessionLookup.Inactive) {
            logger.debug { "Session authentication rejected an invalid or expired session" }
        }
        return result
    }
}
