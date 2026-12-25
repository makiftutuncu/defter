@file:UseSerializers(NotebookIdSerializer::class)

package dev.akif.defter.api

import dev.akif.defter.domain.NotebookId
import dev.akif.tapik.*
import dev.akif.tapik.format.kotlinx.ValueTypeSerializer
import dev.akif.tapik.format.kotlinx.jsonBody
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import kotlinx.serialization.serializer
import kotlin.time.Instant
import kotlin.uuid.Uuid

internal object NotebookIdSerializer : ValueTypeSerializer<Uuid, NotebookId>(serializer<Uuid>(), NotebookId)

/** A notebook. Timestamps use ISO 8601 in UTC. */
@Serializable
data class NotebookResponse(val id: NotebookId, val createdAt: Instant, val updatedAt: Instant)

/** Notebooks of the current account. */
object Notebooks : Api() {
    internal val base = root / "api" / "v1" / "notebooks"

    val getDefault by get(base / "default")
        .summary("Get the default notebook")
        .description("Returns the single default notebook associated with the signed-in account.")
        .tag("Notebooks")
        .output(
            (Status.Ok with jsonBody<NotebookResponse>(registry = resourceIdSchemas))
                .description("The signed-in account's default notebook.")
        )
        .output(authenticationRequired)
}
