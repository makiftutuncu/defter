@file:UseSerializers(EntryIdSerializer::class)

package dev.akif.defter.api

import dev.akif.defter.domain.EntryId
import dev.akif.defter.domain.EntryStatus
import dev.akif.defter.domain.NotebookId
import dev.akif.tapik.*
import dev.akif.tapik.common.format.refined
import dev.akif.tapik.format.kotlinx.ValueTypeSerializer
import dev.akif.tapik.format.kotlinx.jsonBody
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import kotlinx.serialization.serializer
import kotlin.time.Instant
import kotlin.uuid.Uuid

internal object EntryIdSerializer : ValueTypeSerializer<Uuid, EntryId>(serializer<Uuid>(), EntryId)

/** Missing, null, and empty titles are untitled. At least one field must have content. */
@Serializable
data class EntryRequest(val body: String, val title: String? = null)

/** A saved entry. Timestamps use ISO 8601 in UTC. */
@Serializable
data class EntryResponse(
    val id: EntryId,
    val title: String?,
    val body: String,
    val status: EntryStatus,
    val createdAt: Instant,
    val updatedAt: Instant
)

@Serializable
data class EntryListResponse(val entries: List<EntryResponse>)

/** Returns the canonical path of an entry, as sent in the `Location` header. */
fun entryLocation(notebookId: NotebookId, entryId: EntryId): String =
    Entries.read.uri.toString()
        .replace("{${Entries.notebookId.name}}", Entries.notebookId.format.encode(notebookId))
        .replace("{${Entries.entryId.name}}", Entries.entryId.format.encode(entryId))

/** Active entries in one of the current account's notebooks. */
object Entries : Api() {
    internal val notebookId = path("notebookId", uuidFormat.refined(NotebookId)).description("UUIDv7 of the notebook.")
    internal val entryId = path("entryId", uuidFormat.refined(EntryId)).description("UUIDv7 of the entry.")
    internal val base = Notebooks.base / notebookId / "entries"

    private val entryResponse = jsonBody<EntryResponse>(registry = resourceIdSchemas)
    private val location = Header.Location.description("Path of the created entry.")
    private val accessDenied = (Status.Forbidden with problemBody)
        .description("The notebook belongs to another account.")
    private val entryNotFound = (Status.NotFound with problemBody)
        .description("The notebook does not exist or has no active entry with that identifier.")
    private val notebookNotFound = (Status.NotFound with problemBody)
        .description("The notebook does not exist.")
    private val invalidEntry = (Status.UnprocessableContent with problemBody)
        .description("An entry must have a title, body, or both.")

    val create by post(base)
        .summary("Create an entry")
        .description("Saves a new plain-text entry in the notebook.")
        .tag("Entries")
        .input(jsonBody<EntryRequest>(), description = "The plain-text body and an optional title.")
        .output((Status.Created with entryResponse with headersOf(location)).description("The saved entry."))
        .output(authenticationRequired)
        .output(accessDenied)
        .output(notebookNotFound)
        .output(invalidEntry)

    val list by get(base)
        .summary("List entries")
        .description("Lists active entries in the notebook, with the most recently updated first.")
        .tag("Entries")
        .output(
            (Status.Ok with jsonBody<EntryListResponse>(registry = resourceIdSchemas))
                .description("The ordered list of active entries.")
        )
        .output(authenticationRequired)
        .output(accessDenied)
        .output(notebookNotFound)

    val read by get(base / entryId)
        .summary("Get an entry")
        .description("Returns one active entry from the notebook.")
        .tag("Entries")
        .output((Status.Ok with entryResponse).description("The saved entry."))
        .output(authenticationRequired)
        .output(accessDenied)
        .output(entryNotFound)

    val update by put(base / entryId)
        .summary("Update an entry")
        .description("Replaces both text fields of an active entry and keeps its identifier.")
        .tag("Entries")
        .input(
            jsonBody<EntryRequest>(),
            description = "The new plain-text body and title. Omit the title to clear it."
        )
        .output((Status.Ok with entryResponse).description("The updated entry."))
        .output(authenticationRequired)
        .output(accessDenied)
        .output(entryNotFound)
        .output(invalidEntry)

    val delete by delete(base / entryId)
        .summary("Delete an entry")
        .description("Removes an active entry from normal access in the notebook.")
        .tag("Entries")
        .output((Status.NoContent with noBody).description("The entry was deleted. There is no response body."))
        .output(authenticationRequired)
        .output(accessDenied)
        .output(entryNotFound)
}
