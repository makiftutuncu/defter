package dev.akif.defter.backend.account

import dev.akif.defter.api.Problem
import dev.akif.defter.api.RegistrationRequest
import dev.akif.defter.backend.DefterConfiguration
import dev.akif.defter.backend.configureDefter
import dev.akif.defter.backend.storage.PostgresAccountStore
import dev.akif.defter.backend.storage.PostgresDatabase
import dev.akif.defter.domain.Account
import dev.akif.defter.domain.AccountId
import dev.akif.defter.domain.Email
import dev.akif.defter.domain.Password
import dev.akif.defter.domain.Username
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import io.ktor.server.config.MapApplicationConfig
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.TestInstance
import org.testcontainers.postgresql.PostgreSQLContainer
import kotlin.test.*
import kotlin.time.Clock

@Tag("postgres")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RegistrationTest {
    private val postgres = PostgreSQLContainer("postgres:17")

    @BeforeAll
    fun start() =
        postgres.start()

    @AfterAll
    fun stop() =
        postgres.stop()

    @Test
    fun registersOnceAndStartsARealBrowserSession() =
        testApplication {
            environment {
                config = MapApplicationConfig(
                    "defter.database.jdbcUrl" to postgres.jdbcUrl,
                    "defter.database.username" to postgres.username,
                    "defter.database.password" to postgres.password,
                    "defter.database.maximumPoolSize" to "2",
                    "defter.sessions.browserOrigin" to ORIGIN,
                    "defter.sessions.idleSeconds" to "1800",
                    "defter.sessions.cookieName" to "defter-session"
                )
            }
            application { configureDefter() }

            suspend fun register(
                email: String,
                username: String,
                password: String = "parola test 5",
                origin: String = ORIGIN
            ) =
                client.post("/api/v1/accounts") {
                    header(HttpHeaders.Origin, origin)
                    contentType(ContentType.Application.Json)
                    setBody(Json.encodeToString(RegistrationRequest(email, username, password)))
                }

            val email = "Akif@Example.test"
            val username = "Çığ.AkİF"
            val rejected = register(email, username, origin = "https://elsewhere.test")
            assertEquals(HttpStatusCode.BadRequest, rejected.status)
            assertNull(rejected.headers[HttpHeaders.SetCookie])
            for (password in listOf("parola", "justletters", "12345678", "ab1".repeat(43))) {
                val invalid = register(email, username, password = password)
                assertEquals(HttpStatusCode.UnprocessableEntity, invalid.status)
                assertNull(invalid.headers[HttpHeaders.SetCookie])
            }
            assertEquals(HttpStatusCode.UnprocessableEntity, register(email, "two words").status)
            assertEquals(HttpStatusCode.UnprocessableEntity, register(email, "ş".repeat(33)).status)
            assertEquals(HttpStatusCode.UnprocessableEntity, register("akif@-example.test", username).status)

            val response = register(email, username)
            assertEquals(HttpStatusCode.NoContent, response.status)
            assertEquals("no-store", response.headers[HttpHeaders.CacheControl])
            val cookie = parseServerSetCookieHeader(assertNotNull(response.headers[HttpHeaders.SetCookie]))
            assertTrue(cookie.secure)
            assertTrue(cookie.httpOnly)
            assertEquals(1800, cookie.maxAge)

            val current = client.get("/api/v1/sessions/current") { cookie(cookie.name, cookie.value) }
            assertEquals(HttpStatusCode.NoContent, current.status)
            for ((field, duplicate) in listOf(
                "email" to register("akif@example.test", "Other"),
                "username" to register("other@example.test", "çığ.akif")
            )) {
                assertEquals(HttpStatusCode.Conflict, duplicate.status)
                assertNull(duplicate.headers[HttpHeaders.SetCookie])
                val conflict = Json.decodeFromString<Problem>(duplicate.bodyAsText())
                assertEquals(field, conflict.field)
            }
            assertEquals(HttpStatusCode.NoContent, register("other@example.test", "Other").status)
            assertEquals(HttpStatusCode.NoContent, register("limit@example.test", "ş".repeat(32)).status)
        }

    @Test
    fun rollsBackARegistrationWhenTheSessionCannotBeCreated() =
        runBlocking {
            val config = DefterConfiguration.Database(postgres.jdbcUrl, postgres.username, postgres.password, 2)
            val hash = PasswordHashing.hash(Password.orThrow("parola test 5"))
            val now = Clock.System.now()
            assertNotNull(PostgresDatabase.open(config)).use { database ->
                val store = PostgresAccountStore(database, 1800, Clock.System)
                val first = Account(
                    AccountId.random(),
                    Email.orThrow("first@example.test"),
                    Username.orThrow("first"),
                    now,
                    now
                )
                val second = Account(
                    AccountId.random(),
                    Email.orThrow("second@example.test"),
                    Username.orThrow("second"),
                    now,
                    now
                )
                val digest = "2".repeat(64)
                assertIs<RegistrationResult.Created<Unit>>(store.createWithSession(first, hash, digest))
                assertEquals(RegistrationResult.Error, store.createWithSession(second, hash, digest))
                val results = List(2) { attempt ->
                    async {
                        store.createWithSession(
                            second.copy(id = AccountId.random()),
                            hash,
                            (3 + attempt).toString().repeat(64)
                        )
                    }
                }.awaitAll()
                assertEquals(1, results.count { it is RegistrationResult.Created })
                assertEquals(1, results.count { it is RegistrationResult.Duplicate })
            }
        }

    private companion object {
        const val ORIGIN = "https://notes.example"
    }
}
