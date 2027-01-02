package dev.akif.defter.backend

import dev.akif.defter.backend.generated.info.infoRoutes
import dev.akif.defter.domain.AppInfo
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.config.MapApplicationConfig
import io.ktor.server.routing.routing
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals

class InfoHandlerTest {
    private val info = AppInfo(name = "Defter", version = "0.1.0")

    @Test
    fun returnsAppNameAndVersion() =
        testApplication {
            mountInfoRoute()
            val response = client.get("/api/v1/info")
            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals(ContentType.Application.Json, response.contentType()?.withoutParameters())
            val expected = buildJsonObject {
                put("name", info.name)
                put("version", info.version)
            }
            assertEquals(expected, Json.parseToJsonElement(response.bodyAsText()))
        }

    @Test
    fun rejectsUnsupportedResponseFormats() =
        testApplication {
            mountInfoRoute()
            val response = client.get("/api/v1/info") { accept(ContentType.Text.Plain) }
            assertProblem(response, HttpStatusCode.NotAcceptable)
        }

    private fun ApplicationTestBuilder.mountInfoRoute() {
        environment { config = MapApplicationConfig() }
        application {
            routing {
                install(ProblemResponses)
                infoRoutes(InfoHandler(info))
            }
        }
    }
}
