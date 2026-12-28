package dev.akif.defter.backend.session

import dev.akif.defter.domain.AccountId
import kotlinx.coroutines.runBlocking
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SessionServiceTest {
    private val store = RecordingSessionStore()
    private val sessions = SessionService(store)
    private val accountId = AccountId.random()

    @Test
    fun issuesIndependentTokensAndStoresOnlyTheirDigests() =
        runBlocking {
            val firstToken = assertNotNull(sessions.issue(accountId))
            val secondToken = assertNotNull(sessions.issue(accountId))

            assertTrue(firstToken.matches(Regex("[A-Za-z0-9_-]{43}")))
            assertNotEquals(firstToken, secondToken)
            assertEquals(setOf(sha256(firstToken), sha256(secondToken)), store.accounts.keys)
            assertAccount(sessions.authenticate(firstToken), accountId)
            assertEquals(false, store.lastRenew)
            assertAccount(sessions.renew(secondToken), accountId)
            assertEquals(true, store.lastRenew)
        }

    @Test
    fun rejectsMalformedTokensAndRevokesOnlyTheCurrentSession() =
        runBlocking {
            val firstToken = assertNotNull(sessions.issue(accountId))
            val secondToken = assertNotNull(sessions.issue(accountId))

            assertEquals(SessionLookup.Inactive, sessions.renew("malformed"))
            assertNull(store.lastRenew)

            assertTrue(sessions.revoke(firstToken))
            assertTrue(sessions.revoke(firstToken))
            assertTrue(sessions.revoke("malformed"))

            assertEquals(SessionLookup.Inactive, sessions.renew(firstToken))
            assertAccount(sessions.authenticate(secondToken), accountId)
        }

    @Test
    fun reportsAnErrorWithoutIssuingOrRevokingAToken() =
        runBlocking {
            val token = assertNotNull(sessions.issue(accountId))
            store.available = false

            assertNull(sessions.issue(accountId))
            assertEquals(SessionLookup.Error, sessions.renew(token))
            assertFalse(sessions.revoke(token))
            assertEquals(1, store.accounts.size)
        }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256").digest(value.encodeToByteArray()).toHexString()

    private class RecordingSessionStore : SessionStore {
        val accounts = mutableMapOf<String, AccountId>()
        var lastRenew: Boolean? = null
        var available = true

        override suspend fun create(accountId: AccountId, tokenDigest: String): Boolean {
            if (!available) return false
            accounts[tokenDigest] = accountId
            return true
        }

        override suspend fun find(tokenDigest: String): SessionLookup =
            lookup(tokenDigest, renew = false)

        override suspend fun renew(tokenDigest: String): SessionLookup =
            lookup(tokenDigest, renew = true)

        private fun lookup(tokenDigest: String, renew: Boolean): SessionLookup {
            if (!available) return SessionLookup.Error
            lastRenew = renew
            return accounts[tokenDigest]?.let(SessionLookup::Active) ?: SessionLookup.Inactive
        }

        override suspend fun revoke(tokenDigest: String): Boolean {
            if (!available) return false
            accounts.remove(tokenDigest)
            return true
        }
    }
}
