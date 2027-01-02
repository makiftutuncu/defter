package dev.akif.defter.backend

import io.ktor.server.config.MapApplicationConfig
import io.ktor.server.config.getAs
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith

class ApplicationTest {
    private val settings = mapOf(
        "defter.database.jdbcUrl" to "jdbc:postgresql://127.0.0.1:1/defter",
        "defter.database.username" to "defter",
        "defter.database.password" to "test-password",
        "defter.database.maximumPoolSize" to "10",
        "defter.sessions.browserOrigin" to "http://localhost:5173",
        "defter.sessions.idleSeconds" to "604800",
        "defter.sessions.cookieName" to "defter-session"
    )

    @Test
    fun refusesToDecodeIncompleteOrMalformedSettings() {
        for (missingKey in settings.keys) {
            val config = MapApplicationConfig(*(settings - missingKey).toList().toTypedArray())
            assertFails(missingKey) { config.config("defter").getAs<DefterConfiguration>() }
        }
        val invalid = settings + ("defter.sessions.idleSeconds" to "invalid")
        val config = MapApplicationConfig(*invalid.toList().toTypedArray())
        assertFailsWith<NumberFormatException> { config.config("defter").getAs<DefterConfiguration>() }
    }

    @Test
    fun validatesSessionSettingsBeforeOpeningPostgresql() {
        val invalidSettings = listOf(
            "defter.sessions.browserOrigin" to "http://notes.example",
            "defter.sessions.idleSeconds" to "0",
            "defter.sessions.idleSeconds" to "2147483648",
            "defter.sessions.cookieName" to "one=two",
            "defter.sessions.cookieName" to $$"$session",
            "defter.sessions.cookieName" to "__Host-session",
            "defter.sessions.cookieName" to "__Secure-session",
            "defter.sessions.cookieName" to "__Http-session"
        )
        for (setting in invalidSettings) {
            val failure = assertFailsWith<IllegalArgumentException> { start(settings + setting) }
            assertEquals("Invalid session configuration.", failure.message)
        }
    }

    @Test
    fun validatesDatabaseSettingsBeforeConnecting() {
        val jdbcUrl = settings.getValue("defter.database.jdbcUrl")
        val invalidSettings = listOf(
            "defter.database.maximumPoolSize" to "0",
            "defter.database.jdbcUrl" to "$jdbcUrl?password=test-password",
            "defter.database.jdbcUrl" to "$jdbcUrl?sslmode=require&user=test-user"
        )
        for (setting in invalidSettings) {
            val failure = assertFailsWith<IllegalArgumentException> { start(settings + setting) }
            assertEquals("Invalid database configuration.", failure.message)
        }
    }

    private fun start(settings: Map<String, String>) =
        testApplication {
            environment { config = MapApplicationConfig(*settings.toList().toTypedArray()) }
            application { configureDefter() }
            startApplication()
        }
}
