package dev.akif.defter.backend

import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.assertEquals

internal suspend fun assertProblem(
    response: HttpResponse,
    status: HttpStatusCode,
    title: String = status.description,
    detail: String? = null
) {
    assertEquals(status, response.status)
    assertEquals(ContentType.parse("application/problem+json"), response.contentType()?.withoutParameters())
    val expected = buildJsonObject {
        put("title", title)
        put("status", status.value)
        detail?.let { put("detail", it) }
    }
    assertEquals(expected, Json.parseToJsonElement(response.bodyAsText()))
}
