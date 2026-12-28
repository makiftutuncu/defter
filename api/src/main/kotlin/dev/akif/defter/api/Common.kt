package dev.akif.defter.api

import dev.akif.tapik.MediaType
import dev.akif.tapik.Status
import dev.akif.tapik.format
import dev.akif.tapik.format.kotlinx.KotlinxSchemaRegistry
import dev.akif.tapik.format.kotlinx.jsonBody
import dev.akif.tapik.with
import kotlin.uuid.Uuid

internal val uuidFormat = format.string.transform(
    decode = { requireNotNull(Uuid.parseHexDashOrNull(it)) { "Expected a UUID." } },
    encode = Uuid::toHexDashString
).copy(schema = format.uuid.schema)

internal val resourceIdSchemas = KotlinxSchemaRegistry.Default.withSchema<Uuid>(uuidFormat.schema)

val problemBody = jsonBody<Problem>(mediaType = MediaType.ProblemJson)

internal val authenticationRequired = (Status.Unauthorized with problemBody)
    .description("A signed-in account is required.")

internal val internalError = (Status.InternalServerError with problemBody)
    .description("The server could not complete the request.")
