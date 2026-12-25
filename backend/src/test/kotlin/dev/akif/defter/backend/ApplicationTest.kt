package dev.akif.defter.backend

import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals

class ApplicationTest {
    @Test
    fun returnsAppNameAndBuildVersion() = testApplication {
        application { module() }

        val response = client.get("/api/v1/info")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(ContentType.Application.Json, response.contentType()?.withoutParameters())
        val expected = buildJsonObject {
            put("name", "Defter")
            put("version", System.getProperty("defter.version"))
        }
        assertEquals(expected, Json.parseToJsonElement(response.bodyAsText()))
    }

    @Test
    fun rejectsUnsupportedResponseFormats() = testApplication {
        application { module() }

        val response = client.get("/api/v1/info") { accept(ContentType.Text.Plain) }

        assertProblem(response, HttpStatusCode.NotAcceptable)
    }
}
