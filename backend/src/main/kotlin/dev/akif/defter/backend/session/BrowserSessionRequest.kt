package dev.akif.defter.backend.session

import dev.akif.defter.backend.DefterConfiguration
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.server.application.ApplicationCall
import kotlinx.coroutines.currentCoroutineContext
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

internal suspend fun currentSessionRequest(): BrowserSessionRequest =
    checkNotNull(currentCoroutineContext()[BrowserSessionRequest])

internal class BrowserSessionRequest(private val call: ApplicationCall, sessions: DefterConfiguration.Sessions) :
    AbstractCoroutineContextElement(Key) {
    companion object Key : CoroutineContext.Key<BrowserSessionRequest> {
        private val logger = KotlinLogging.logger {}
    }

    private val cookie = SessionCookie(sessions.cookieName, sessions.secure, sessions.idleSeconds)

    fun sessionTokens(): List<String> {
        val tokens = cookie.tokens(call)
        when {
            tokens.isEmpty() -> logger.debug { "Request has no session cookie" }
            tokens.size > 1 -> logger.warn { "Request rejected because it contains multiple session cookies" }
        }
        return tokens
    }

    fun writeSessionCookie(token: String?) {
        cookie.write(call, token)
    }
}
