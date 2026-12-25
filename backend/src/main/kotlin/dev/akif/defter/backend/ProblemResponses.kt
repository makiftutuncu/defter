package dev.akif.defter.backend

import dev.akif.defter.api.Problem
import dev.akif.defter.api.problemBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.ByteArrayContent
import io.ktor.server.application.createRouteScopedPlugin
import io.ktor.server.application.hooks.ResponseBodyReadyForSend

private val tapikErrorStatuses = setOf(
    HttpStatusCode.BadRequest,
    HttpStatusCode.NotAcceptable,
    HttpStatusCode.UnsupportedMediaType
)
private val problemContentType = ContentType.parse(problemBody.mediaType.value)

/**
 * Tapik sends plain-text request and negotiation errors outside the declared endpoint responses.
 * Replace those responses with Problem Details before Ktor sends them, without copying request data into the body.
 */
internal val ProblemResponses = createRouteScopedPlugin("ProblemResponses") {
    on(ResponseBodyReadyForSend) { _, content ->
        val status = content.status ?: return@on
        if (status in tapikErrorStatuses && content.contentType?.match(ContentType.Text.Plain) == true) {
            val problem = Problem(title = status.description, status = status.value)
            transformBodyTo(ByteArrayContent(problemBody.format.encode(problem), problemContentType, status))
        }
    }
}
