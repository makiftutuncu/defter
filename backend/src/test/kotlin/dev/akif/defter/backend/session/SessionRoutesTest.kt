package dev.akif.defter.backend.session

import dev.akif.defter.api.NotebookResponse
import dev.akif.defter.api.Problem
import dev.akif.defter.backend.DefterConfiguration
import dev.akif.defter.backend.InfoHandler
import dev.akif.defter.backend.ProblemResponses
import dev.akif.defter.backend.assertProblem
import dev.akif.defter.backend.generated.info.infoRoutes
import dev.akif.defter.backend.generated.notebooks.GetDefaultResponse
import dev.akif.defter.backend.generated.notebooks.NotebooksServer
import dev.akif.defter.backend.generated.notebooks.notebooksRoutes
import dev.akif.defter.backend.generated.sessions.sessionsRoutes
import dev.akif.defter.backend.installCsrfProtection
import dev.akif.defter.domain.AccountId
import dev.akif.defter.domain.AppInfo
import dev.akif.defter.domain.NotebookId
import dev.akif.tapik.common.server.selectResponseMediaType
import dev.akif.tapik.target.ktor.server.ktorAccept
import dev.akif.tapik.target.ktor.server.ktorNotAcceptable
import io.ktor.client.request.*
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.ApplicationCallPipeline
import io.ktor.server.application.call
import io.ktor.server.config.MapApplicationConfig
import io.ktor.server.response.respond
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.*
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.test.*
import kotlin.time.Instant

class SessionRoutesTest {
    private val store = TestStore()
    private val service = SessionService(store)
    private val account = AccountId.random()

    @Test
    fun issuesAPersistentCookieAndChecksTheSessionWithoutRenewingIt() =
        testApplication {
            mount("$ORIGIN:443")
            val issued = client.post(ISSUE) { header(HttpHeaders.Origin, ORIGIN) }
            assertEmpty(issued)
            val cookie = assertSessionCookie(issued)
            assertAccount(service.authenticate(cookie.value), account)

            repeat(2) {
                val probe = client.get(CURRENT) { cookie(NAME, cookie.value) }
                assertEmpty(probe)
                assertNull(probe.headers[HttpHeaders.SetCookie])
            }
            assertEquals(0, store.renewals.get())
        }

    @Test
    fun leavesPublicInfoIndependentOfTheSession() =
        testApplication {
            mount()
            val token = assertNotNull(store.issueToken(account))
            val info = client.get("/api/v1/info") { cookie(NAME, token) }
            assertEquals(HttpStatusCode.OK, info.status)
            assertNull(info.headers[HttpHeaders.SetCookie])
            assertNull(info.headers[HttpHeaders.CacheControl])
            assertEquals(0, store.lookups.get())
        }

    @Test
    fun rejectsMissingMalformedAmbiguousAndUnknownCredentials() =
        testApplication {
            mount()
            val token = assertNotNull(store.issueToken(account))
            for (cookies in listOf(null, "$NAME=%", "$NAME=${"a".repeat(43)}", "$NAME=$token; $NAME=$token")) {
                val response = client.get(CURRENT) {
                    if (cookies != null) header(HttpHeaders.Cookie, cookies)
                    header("X-Account-Id", account.get.toString())
                }
                assertProblem(response, HttpStatusCode.Unauthorized)
                assertEquals("no-store", response.headers[HttpHeaders.CacheControl])
                assertNull(response.headers[HttpHeaders.SetCookie])
            }
        }

    @Test
    fun revokesOnlyTheCurrentSessionAndAlwaysExpiresItsCookie() =
        testApplication {
            mount()
            val token = assertNotNull(store.issueToken(account))
            val other = assertNotNull(store.issueToken(account))
            for (current in listOf(token, token, "malformed", null)) {
                val logout = client.delete(CURRENT) {
                    header(HttpHeaders.Origin, ORIGIN)
                    if (current != null) cookie(NAME, current)
                }
                assertEmpty(logout)
                assertEquals("", assertSessionCookie(logout, maxAge = 0).value)
                assertProblem(client.get(CURRENT) { cookie(NAME, token) }, HttpStatusCode.Unauthorized)
                assertEmpty(client.get(CURRENT) { cookie(NAME, other) })
            }
        }

    @Test
    fun rejectsDuplicateSessionCookiesOnSignOutWithoutChangingEitherSession() =
        testApplication {
            mount()
            val first = assertNotNull(store.issueToken(account))
            val second = assertNotNull(store.issueToken(AccountId.random()))
            for (duplicate in listOf(first, second)) {
                for (origin in listOf(ORIGIN, "https://evil.test")) {
                    val logout = client.delete(CURRENT) {
                        header(HttpHeaders.Origin, origin)
                        header(HttpHeaders.Cookie, "$NAME=$first; $NAME=$duplicate")
                    }
                    assertProblem(logout, HttpStatusCode.BadRequest)
                    assertNull(logout.headers[HttpHeaders.SetCookie])
                    assertEquals("no-store", logout.headers[HttpHeaders.CacheControl])
                    assertEmpty(client.get(CURRENT) { cookie(NAME, first) })
                    assertEmpty(client.get(CURRENT) { cookie(NAME, second) })
                }
            }
        }

    @Test
    fun refusesToCreateOrRevokeSessionsWithoutOneExactOrigin() =
        testApplication {
            mount()
            val token = assertNotNull(store.issueToken(account))
            for (origins in listOf(
                emptyList(),
                listOf("null"),
                listOf("$ORIGIN.evil.test"),
                listOf("$ORIGIN:8443"),
                listOf("http://notes.example"),
                listOf(ORIGIN, ORIGIN),
                listOf(ORIGIN, "https://evil.test")
            )) {
                val request: HttpRequestBuilder.() -> Unit = {
                    cookie(NAME, token)
                    origins.forEach { header(HttpHeaders.Origin, it) }
                    header("X-Forwarded-Host", "notes.example")
                    header("X-Forwarded-Proto", "https")
                }
                val logout = client.delete(CURRENT, request)
                assertProblem(logout, HttpStatusCode.BadRequest)
                assertEquals("no-store", logout.headers[HttpHeaders.CacheControl])
                assertNull(logout.headers[HttpHeaders.SetCookie])
                val issue = client.post(ISSUE, request)
                assertProblem(issue, HttpStatusCode.BadRequest)
                assertEquals(listOf("no-store"), issue.headers.getAll(HttpHeaders.CacheControl))
                assertNull(issue.headers[HttpHeaders.SetCookie])
                assertEquals(1, store.accounts.size)
                assertEmpty(client.get(CURRENT) { cookie(NAME, token) })
            }
        }

    @Test
    fun usesTheConfiguredLoopbackOriginBehindAProxy() =
        testApplication {
            val origin = "http://localhost:5173"
            mount(origin)
            val issued = client.post(ISSUE) { header(HttpHeaders.Origin, origin) }
            val token = assertSessionCookie(issued, secure = false).value
            val logout = client.delete(CURRENT) {
                header(HttpHeaders.Origin, origin)
                cookie(NAME, token)
            }
            assertSessionCookie(logout, secure = false, maxAge = 0)
        }

    @Test
    fun rejectsInsecureOrMalformedBrowserOrigins() {
        for (invalid in listOf(
            "http://notes.example", "http://localhost.evil.test", "http://127.0.0.1@evil.test",
            "https://user@notes.example", "$ORIGIN/path", "$ORIGIN?x", "$ORIGIN#x", "$ORIGIN:99999",
            "null", "file:///tmp", "https://", ""
        )) {
            assertFailsWith<IllegalArgumentException>(invalid) {
                DefterConfiguration.Sessions(invalid, 604800, NAME)
            }
        }
        assertFalse(DefterConfiguration.Sessions("http://127.0.0.1:5173", 604800, NAME).secure)
        assertFalse(DefterConfiguration.Sessions("http://[::1]:5173", 604800, NAME).secure)
    }

    @Test
    fun checksNegotiationBeforeRenewingAndRejectsRevokedSessions() =
        testApplication {
            mount()
            val token = assertNotNull(store.issueToken(account))
            val unacceptable = client.get(NOTEBOOK) {
                cookie(NAME, token)
                accept(ContentType.Text.Plain)
            }
            assertProblem(unacceptable, HttpStatusCode.NotAcceptable)
            assertEquals(0, store.renewals.get())
            assertNull(unacceptable.headers[HttpHeaders.SetCookie])
            assertTrue(service.revoke(token))
            val revoked = client.get(NOTEBOOK) { cookie(NAME, token) }
            assertProblem(revoked, HttpStatusCode.Unauthorized)
            assertNull(revoked.headers[HttpHeaders.SetCookie])
        }

    @Test
    fun negotiatesTheProblemForInvalidSessionsWithoutRenewingAnySession() =
        testApplication {
            mount()
            val active = assertNotNull(store.issueToken(account))
            val revoked = assertNotNull(store.issueToken(account))
            assertTrue(service.revoke(revoked))
            for (token in listOf(null, "malformed", "a".repeat(43), revoked, active)) {
                val response = client.get(NOTEBOOK) {
                    if (token != null) cookie(NAME, token)
                    accept(ContentType.parse("application/problem+json"))
                }
                val status = if (token == active) HttpStatusCode.NotAcceptable else HttpStatusCode.Unauthorized
                assertProblem(response, status)
                assertNull(response.headers[HttpHeaders.SetCookie])
            }
            assertEquals(0, store.renewals.get())
        }

    @Test
    fun keepsVerifiedAccountsAndRenewalCookiesSeparateAcrossSuspension() =
        testApplication {
            val other = AccountId.random()
            val firstToken = assertNotNull(store.issueToken(account))
            val secondToken = assertNotNull(store.issueToken(other))
            val entered = CompletableDeferred<Unit>()
            val release = CompletableDeferred<Unit>()
            Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher().use { dispatcher ->
                mount {
                    if (entered.complete(Unit)) release.await()
                    val before = currentSessionRequest()
                    withContext(dispatcher) {
                        assertTrue(Thread.currentThread().isVirtual)
                        assertSame(before, currentSessionRequest())
                    }
                }
                startApplication()
                withTimeout(10_000) {
                    val first = async { client.get(NOTEBOOK) { cookie(NAME, firstToken) } }
                    entered.await()
                    val second = client.get(NOTEBOOK) { cookie(NAME, secondToken) }
                    release.complete(Unit)
                    for ((response, token, owner) in listOf(
                        Triple(first.await(), firstToken, account),
                        Triple(second, secondToken, other)
                    )) {
                        assertEquals(HttpStatusCode.OK, response.status)
                        assertEquals(token, assertSessionCookie(response).value)
                        assertEquals(owner.get, Json.decodeFromString<NotebookResponse>(response.bodyAsText()).id.get)
                    }
                    assertProblem(client.get(NOTEBOOK), HttpStatusCode.Unauthorized)
                    assertEquals(2, store.renewals.get())
                }
            }
        }

    @Test
    fun usesTheConfiguredCookieNameAndLifetime() =
        testApplication {
            val name = "my-session"
            mount(cookieName = name, idleSeconds = 1200)
            val issued = client.post(ISSUE) { header(HttpHeaders.Origin, ORIGIN) }
            val token = assertSessionCookie(issued, maxAge = 1200, name = name).value

            assertProblem(client.get(CURRENT) { cookie(NAME, token) }, HttpStatusCode.Unauthorized)
            assertEmpty(client.get(CURRENT) { cookie(name, token) })
            val logout = client.delete(CURRENT) {
                header(HttpHeaders.Origin, ORIGIN)
                cookie(name, token)
            }
            assertSessionCookie(logout, maxAge = 0, name = name)
        }

    @Test
    fun reportsAnInternalErrorWithoutChangingTheCookie() =
        testApplication {
            mount()
            val token = assertNotNull(store.issueToken(account))
            store.available = false

            val issue = client.post(ISSUE) { header(HttpHeaders.Origin, ORIGIN) }
            assertEquals(HttpStatusCode.InternalServerError, issue.status)
            assertNull(issue.headers[HttpHeaders.SetCookie])
            val probe = client.get(CURRENT) { cookie(NAME, token) }
            val logout = client.delete(CURRENT) {
                header(HttpHeaders.Origin, ORIGIN)
                cookie(NAME, token)
            }
            for (response in listOf(probe, logout)) {
                assertProblem(response, HttpStatusCode.InternalServerError)
                assertNull(response.headers[HttpHeaders.SetCookie])
                assertEquals("no-store", response.headers[HttpHeaders.CacheControl])
            }
            store.available = true
            assertEmpty(client.get(CURRENT) { cookie(NAME, token) })
        }

    private fun ApplicationTestBuilder.mount(
        origin: String = ORIGIN,
        cookieName: String = NAME,
        idleSeconds: Long = 604800,
        beforeRead: suspend () -> Unit = {}
    ) {
        environment { config = MapApplicationConfig() }
        application {
            val sessions = DefterConfiguration.Sessions(origin, idleSeconds, cookieName)
            installCsrfProtection(sessions)
            intercept(ApplicationCallPipeline.Plugins) {
                val sessionRequest = BrowserSessionRequest(call, sessions)
                withContext(TestCall(call) + sessionRequest) { proceed() }
            }
            routing {
                install(ProblemResponses)
                infoRoutes(InfoHandler(AppInfo("Defter", "0.1.0")))
                createChild(SessionResponseRoute).apply {
                    install(SessionCacheControl)
                    sessionsRoutes(SessionHandler(service))
                    post(ISSUE) {
                        val request = currentSessionRequest()
                        val token = store.issueToken(account)
                            ?: return@post call.respond(HttpStatusCode.InternalServerError)
                        request.writeSessionCookie(token)
                        call.respond(HttpStatusCode.NoContent)
                    }
                    notebooksRoutes(object : NotebooksServer {
                        override suspend fun getDefault(): GetDefaultResponse {
                            beforeRead()
                            val request = currentSessionRequest()
                            // A body-bearing endpoint can check its own success representation before renewing.
                            val call = checkNotNull(currentCoroutineContext()[TestCall]).call
                            val accept = ktorAccept(call.request.headers)
                            val type = notebooksApi.getDefault.outputs._1.bodies._1.mediaType
                            val acceptable = selectResponseMediaType(accept, listOf(type)) != null
                            val token = request.sessionTokens().singleOrNull()
                                ?: return GetDefaultResponse.Unauthorized(Problem("Unauthorized", 401))
                            val session = if (acceptable) service.renew(token) else service.authenticate(token)
                            if (session !is SessionLookup.Active) {
                                return GetDefaultResponse.Unauthorized(Problem("Unauthorized", 401))
                            }
                            if (!acceptable) ktorNotAcceptable(accept, "notebook")
                            request.writeSessionCookie(token)
                            val time = Instant.fromEpochSeconds(0)
                            return GetDefaultResponse.Ok(
                                NotebookResponse(NotebookId.orThrow(session.accountId.get), time, time)
                            )
                        }
                    })
                }
            }
        }
    }

    private class TestCall(val call: ApplicationCall) : AbstractCoroutineContextElement(Key) {
        companion object Key : CoroutineContext.Key<TestCall>
    }

    private class TestStore : SessionStore {
        val accounts = ConcurrentHashMap<String, AccountId>()
        val lookups = AtomicInteger()
        val renewals = AtomicInteger()

        @Volatile var available = true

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
            lookups.incrementAndGet()
            val account = accounts[tokenDigest] ?: return SessionLookup.Inactive
            if (renew) renewals.incrementAndGet()
            return SessionLookup.Active(account)
        }

        override suspend fun revoke(tokenDigest: String): Boolean {
            if (!available) return false
            accounts.remove(tokenDigest)
            return true
        }
    }

    private companion object {
        const val NAME = "defter-session"
        const val ORIGIN = "https://notes.example"
        const val CURRENT = "/api/v1/sessions/current"
        const val NOTEBOOK = "/api/v1/notebooks/default"
        const val ISSUE = "/api/v1/test-session"

        suspend fun assertEmpty(response: HttpResponse) {
            assertEquals(HttpStatusCode.NoContent, response.status)
            assertEquals("no-store", response.headers[HttpHeaders.CacheControl])
            assertEquals("", response.bodyAsText())
        }

        fun assertSessionCookie(
            response: HttpResponse,
            secure: Boolean = true,
            maxAge: Int = 604800,
            name: String = NAME
        ): Cookie {
            assertEquals("no-store", response.headers[HttpHeaders.CacheControl])
            val header = assertNotNull(response.headers.getAll(HttpHeaders.SetCookie)).single()
            val cookie = parseServerSetCookieHeader(header)
            assertEquals(name, cookie.name)
            assertEquals("/api/v1", cookie.path)
            assertNull(cookie.domain)
            assertEquals(secure, cookie.secure)
            assertTrue(cookie.httpOnly)
            assertEquals("Lax", cookie.extensions["SameSite"])
            assertEquals(maxAge, cookie.maxAge)
            return cookie
        }
    }
}
