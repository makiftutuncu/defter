package dev.akif.defter.backend

import io.ktor.server.config.ApplicationConfig
import io.ktor.server.config.getAs
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DefterConfigurationTest {
    @Test
    fun mapsPackagedYamlToDataClasses() {
        val yaml = ApplicationConfig("application.yaml").config("defter")
        val config = yaml.getAs<DefterConfiguration>()

        assertEquals(yaml.property("database.jdbcUrl").getString(), config.database.jdbcUrl)
        assertEquals(yaml.property("sessions.browserOrigin").getString(), config.sessions.browserOrigin)
    }

    @Test
    fun mapsCustomDatabaseAndSessionSettings(@TempDir tempDir: Path) {
        val file = tempDir.resolve("defter.yaml")
        file.writeText(
            """
            defter:
              database:
                jdbcUrl: jdbc:postgresql://localhost/defter
                username: defter
                password: test-database-secret
                maximumPoolSize: 2
              sessions:
                browserOrigin: https://notes.example
                idleSeconds: 1800
                cookieName: my-session
                secure: false
            """.trimIndent()
        )

        val config = ApplicationConfig(file.toString()).config("defter").getAs<DefterConfiguration>()
        assertEquals(2, config.database.maximumPoolSize)
        assertEquals("test-database-secret", config.database.password)
        assertFalse(config.toString().contains(config.database.password))
        assertEquals("my-session", config.sessions.cookieName)
        assertEquals(1800L, config.sessions.idleSeconds)
        assertEquals("https://notes.example", config.sessions.browserOrigin)
        assertTrue(config.sessions.secure)
    }
}
