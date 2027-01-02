package dev.akif.defter.backend

import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.server.config.MapApplicationConfig
import io.ktor.server.request.receiveText
import io.ktor.server.response.respond
import io.ktor.server.routing.RoutingRoot
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CsrfProtectionTest {
    private val routed = AtomicInteger()

    @Test
    fun rejectsUnsafeMethodsBeforeRoutingOrReadingTheBody() =
        testApplication {
            mount()
            val methods =
                listOf(HttpMethod.Post, HttpMethod.Put, HttpMethod.Patch, HttpMethod.Delete, HttpMethod("COPY"))
            for (verb in methods) {
                val denied = client.request("/write") {
                    method = verb
                    header(HttpHeaders.Referrer, "$ORIGIN/")
                    header("X-Forwarded-Host", "notes.example")
                    accept(ContentType.Text.Plain)
                    setBody("untrusted")
                }
                assertProblem(denied, HttpStatusCode.BadRequest)
                assertEquals(listOf("no-store"), denied.headers.getAll(HttpHeaders.CacheControl))
                assertNull(denied.headers[HttpHeaders.SetCookie])
                assertNull(denied.headers[HttpHeaders.AccessControlAllowOrigin])
                assertNull(denied.headers[HttpHeaders.AccessControlAllowCredentials])
            }
            assertEquals(0, routed.get())

            for (verb in methods) {
                val allowed = client.request("/write") {
                    method = verb
                    header(HttpHeaders.Origin, ORIGIN)
                    setBody("trusted")
                }
                assertEquals(HttpStatusCode.NoContent, allowed.status)
            }
            assertEquals(methods.size, routed.get())
        }

    @Test
    fun leavesSafeMethodsAvailableWithoutGrantingCrossOriginAccess() =
        testApplication {
            mount()
            for (verb in listOf(HttpMethod.Get, HttpMethod.Head, HttpMethod.Options)) {
                for (origin in listOf(null, "https://other.example")) {
                    val response = client.request("/read") {
                        method = verb
                        if (origin != null) header(HttpHeaders.Origin, origin)
                    }
                    assertEquals(HttpStatusCode.NoContent, response.status)
                    assertNull(response.headers[HttpHeaders.AccessControlAllowOrigin])
                    assertNull(response.headers[HttpHeaders.AccessControlAllowCredentials])
                }
            }
        }

    private fun ApplicationTestBuilder.mount() {
        environment { config = MapApplicationConfig() }
        application {
            installCsrfProtection(DefterConfiguration.Sessions(ORIGIN, 600, "defter-session"))
            monitor.subscribe(RoutingRoot.RoutingCallStarted) { routed.incrementAndGet() }
            routing {
                route("/write") {
                    handle {
                        assertEquals("trusted", call.receiveText())
                        call.respond(HttpStatusCode.NoContent)
                    }
                }
                route("/read") {
                    handle { call.respond(HttpStatusCode.NoContent) }
                }
            }
        }
    }

    private companion object {
        const val ORIGIN = "https://notes.example"
    }
}
