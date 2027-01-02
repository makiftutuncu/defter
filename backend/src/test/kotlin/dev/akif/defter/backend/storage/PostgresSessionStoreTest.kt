package dev.akif.defter.backend.storage

import dev.akif.defter.api.AppInfoResponse
import dev.akif.defter.backend.DefterConfiguration
import dev.akif.defter.backend.account.PasswordHashing
import dev.akif.defter.backend.account.RegistrationResult
import dev.akif.defter.backend.configureDefter
import dev.akif.defter.backend.session.SessionLookup
import dev.akif.defter.backend.session.assertAccount
import dev.akif.defter.backend.session.issueToken
import dev.akif.defter.domain.Account
import dev.akif.defter.domain.AccountId
import dev.akif.defter.domain.Email
import dev.akif.defter.domain.Password
import dev.akif.defter.domain.Username
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.config.MapApplicationConfig
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.flywaydb.core.Flyway
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.*
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.TestInstance
import org.testcontainers.postgresql.PostgreSQLContainer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@Tag("postgres")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PostgresSessionStoreTest {
    private val postgres = PostgreSQLContainer("postgres:17")
    private val clock = Clock.System

    @BeforeAll
    fun start() =
        postgres.start()

    @AfterAll
    fun stop() =
        postgres.stop()

    @Test
    fun createsAFreshSchemaAndDoesNotRepeatMigrations() {
        val flyway = Flyway.configure()
            .dataSource(postgres.jdbcUrl, postgres.username, postgres.password)
            .schemas("fresh")
            .load()
        assertEquals(1, flyway.migrate().migrationsExecuted)
        assertEquals(0, flyway.migrate().migrationsExecuted)
    }

    @Test
    fun requiresCredentialsAndTimestampsForEveryAccount() =
        runBlocking {
            open().use { database ->
                val required = database.transaction {
                    exec(
                        """
                        SELECT column_name FROM information_schema.columns
                        WHERE table_schema = CURRENT_SCHEMA AND table_name = 'accounts' AND is_nullable = 'NO'
                        """.trimIndent()
                    ) { rows ->
                        buildSet {
                            while (rows.next()) add(rows.getString("column_name"))
                        }
                    }
                }
                assertEquals(setOf("id", "email", "username", "password_hash", "created_at", "updated_at"), required)
            }
        }

    @Test
    fun preservesAccountInstantsAndStartsTheSessionWithItsOwnDeadline() =
        runBlocking {
            open().use { database ->
                val id = AccountId.random()
                val createdAt = Instant.parse("2026-03-29T00:59:59.123456Z")
                val updatedAt = createdAt + 1.microseconds
                val account = account(id, createdAt, updatedAt)
                val digest = "6".repeat(64)
                val sessionCreatedAt = createdAt + 2.seconds
                val store = PostgresAccountStore(database, 1, FixedClock(sessionCreatedAt))
                assertTrue(store.createWithSession(account, passwordHash(), digest) is RegistrationResult.Created)

                val session = database.session(digest)
                assertEquals(sessionCreatedAt, session[SessionsTable.createdAt])
                assertEquals(sessionCreatedAt + 1.seconds, session[SessionsTable.expiresAt])
                database.transaction {
                    val row = AccountsTable.select(AccountsTable.createdAt, AccountsTable.updatedAt)
                        .where { AccountsTable.id eq id.get }
                        .single()
                    assertEquals(createdAt, row[AccountsTable.createdAt])
                    assertEquals(updatedAt, row[AccountsTable.updatedAt])
                }
            }
        }

    @Test
    fun reportsInvalidDatabaseCredentialsAsAStartupFailure() {
        val config = databaseConfig().copy(password = "invalid-test-password")
        assertNull(PostgresDatabase.open(config))
    }

    @Test
    fun restartingTheAppKeepsTheCookieValidUntilSignOut() =
        runBlocking {
            val path = "/api/v1/sessions/current"
            val origin = "http://localhost:5173"
            val cookieName = "defter-session"
            val config = MapApplicationConfig(
                "defter.database.jdbcUrl" to postgres.jdbcUrl,
                "defter.database.username" to postgres.username,
                "defter.database.password" to postgres.password,
                "defter.database.maximumPoolSize" to "2",
                "defter.sessions.browserOrigin" to origin,
                "defter.sessions.idleSeconds" to IDLE_SECONDS.toString(),
                "defter.sessions.cookieName" to cookieName
            )
            val token = open().use { database ->
                val account = AccountId.random()
                database.addAccount(account)
                assertNotNull(PostgresSessionStore(database, IDLE_SECONDS, clock).issueToken(account))
            }

            fun runApp(block: suspend ApplicationTestBuilder.() -> Unit) {
                testApplication {
                    environment { this.config = config }
                    application { configureDefter() }
                    block()
                }
            }

            runApp {
                val response = client.get("/api/v1/info")
                assertEquals(HttpStatusCode.OK, response.status)
                val version = assertNotNull(System.getProperty("defter.version"))
                assertEquals(
                    AppInfoResponse("Defter", version),
                    Json.decodeFromString<AppInfoResponse>(response.bodyAsText())
                )
                assertEquals(HttpStatusCode.NoContent, client.get(path) { cookie(cookieName, token) }.status)
                val logout = client.delete(path) {
                    header(HttpHeaders.Origin, origin)
                    cookie(cookieName, token)
                }
                assertEquals(HttpStatusCode.NoContent, logout.status)
            }
            runApp {
                assertEquals(HttpStatusCode.Unauthorized, client.get(path) { cookie(cookieName, token) }.status)
            }
        }

    @Test
    fun requiresAnExistingAccountAndKeepsEachDigestBoundToOneOwner() =
        runBlocking {
            val firstDigest = "1".repeat(64)
            val secondDigest = "2".repeat(64)
            val first = AccountId.random()
            val second = AccountId.random()
            open().use { database ->
                database.addAccount(first)
                database.addAccount(second)
                val store = PostgresSessionStore(database, IDLE_SECONDS, clock)
                assertFalse(store.create(AccountId.random(), firstDigest))
                assertTrue(store.create(first, firstDigest))
                assertFalse(store.create(second, firstDigest))
                assertTrue(store.create(second, secondDigest))
                assertAccount(store.find(firstDigest), first)
                assertAccount(store.renew(secondDigest), second)
                assertTrue(store.revoke(firstDigest))
                assertEquals(SessionLookup.Inactive, store.renew(firstDigest))
                assertAccount(store.find(secondDigest), second)
            }
        }

    @Test
    fun usesTheApplicationClockAtTheExactExpiryBoundary() =
        runBlocking {
            open().use { database ->
                val account = AccountId.random()
                val digest = "5".repeat(64)
                database.addAccount(account)
                val createdAt = Instant.parse("2026-03-29T00:59:59.123456Z")
                val store = PostgresSessionStore(database, IDLE_SECONDS, FixedClock(createdAt))
                assertTrue(store.create(account, digest))
                val expiry = database.session(digest)[SessionsTable.expiresAt]
                assertEquals(createdAt + IDLE_SECONDS.seconds, expiry)
                val beforeExpiry = PostgresSessionStore(database, IDLE_SECONDS, FixedClock(expiry - 1.nanoseconds))
                val atExpiry = PostgresSessionStore(database, IDLE_SECONDS, FixedClock(expiry))

                assertAccount(beforeExpiry.find(digest), account)
                assertEquals(SessionLookup.Inactive, atExpiry.find(digest))
                assertEquals(SessionLookup.Inactive, atExpiry.renew(digest))
                assertAccount(beforeExpiry.renew(digest), account)
            }
        }

    @Test
    fun onlyActivityRenewsALiveSessionAndNeverShortensItsDeadline() =
        runBlocking {
            open().use { database ->
                val store = PostgresSessionStore(database, IDLE_SECONDS, clock)
                val account = AccountId.random()
                val digest = "3".repeat(64)
                database.addAccount(account)
                assertTrue(store.create(account, digest))
                val created = database.session(digest)
                val expiry = created[SessionsTable.expiresAt]
                assertEquals(IDLE_SECONDS.seconds, expiry - created[SessionsTable.createdAt])
                assertAccount(store.find(digest), account)
                assertEquals(expiry, database.session(digest)[SessionsTable.expiresAt])
                assertAccount(store.renew(digest), account)
                assertTrue(database.session(digest)[SessionsTable.expiresAt] > expiry)

                val later = expiry + 1.hours
                database.transaction { SessionsTable.updateExpiry(digest, later) }
                assertAccount(store.renew(digest), account)
                assertEquals(later, database.session(digest)[SessionsTable.expiresAt])
                database.transaction { SessionsTable.updateExpiry(digest, clock.now() - 1.seconds) }
                assertEquals(SessionLookup.Inactive, store.find(digest))
                assertEquals(SessionLookup.Inactive, store.renew(digest))
            }
        }

    @Test
    fun concurrentActivityCannotUndoSignOut() =
        runBlocking {
            open().use { database ->
                val store = PostgresSessionStore(database, IDLE_SECONDS, clock)
                val account = AccountId.random()
                val digest = "4".repeat(64)
                database.addAccount(account)
                assertTrue(store.create(account, digest))
                val activity = List(8) { async { store.renew(digest) } }
                val signOut = async { store.revoke(digest) }
                activity.awaitAll().forEach { assertTrue(it != SessionLookup.Error) }
                assertTrue(signOut.await())
                assertEquals(SessionLookup.Inactive, store.renew(digest))
            }
        }

    @Test
    fun runsJdbcOnVirtualThreadsWithinTheConnectionLimit() =
        runBlocking {
            open(poolSize = 1).use { database ->
                val pids = List(4) {
                    async {
                        database.transaction {
                            assertTrue(Thread.currentThread().isVirtual)
                            exec("SELECT PG_BACKEND_PID()") {
                                assertTrue(it.next())
                                it.getInt(1)
                            }
                        }
                    }
                }.awaitAll()
                assertEquals(1, pids.distinct().size)
            }
        }

    private fun open(poolSize: Int = 2) =
        assertNotNull(PostgresDatabase.open(databaseConfig(poolSize)))

    private fun databaseConfig(poolSize: Int = 2) =
        DefterConfiguration.Database(postgres.jdbcUrl, postgres.username, postgres.password, poolSize)

    private companion object {
        const val IDLE_SECONDS = 1800L
    }

    private class FixedClock(private val time: Instant) : Clock {
        override fun now() =
            time
    }

    private fun account(id: AccountId, createdAt: Instant = clock.now(), updatedAt: Instant = createdAt): Account {
        val name = id.get.toHexString()
        return Account(id, Email.orThrow("$name@example.test"), Username.orThrow(name), createdAt, updatedAt)
    }

    private suspend fun passwordHash() =
        PasswordHashing.hash(Password.orThrow("Session test 42!"))

    private suspend fun PostgresDatabase.addAccount(id: AccountId) {
        val account = account(id)
        val passwordHash = passwordHash()
        transaction { AccountsTable.insertAccount(account, passwordHash) }
    }

    private suspend fun PostgresDatabase.session(digest: String) =
        transaction {
            SessionsTable.selectAll().where { SessionsTable.tokenDigest eq digest }.single()
        }
}
