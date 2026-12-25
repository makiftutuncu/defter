package dev.akif.defter.api

import dev.akif.defter.domain.EntryId
import dev.akif.tapik.*
import dev.akif.tapik.format.kotlinx.jsonBody
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** Missing, null, and empty titles are untitled. At least one field must have content. */
@Serializable
data class EntryRequest(val body: String, val title: String? = null)

/** A saved entry. [updatedAt] is an ISO 8601 timestamp in UTC. */
@Serializable
data class EntryResponse(
    @Serializable(with = EntryIdSerializer::class) val id: EntryId,
    val title: String?,
    val body: String,
    val updatedAt: Instant
)

@Serializable
data class EntryListResponse(val entries: List<EntryResponse>)

/** Active entries in the current account's default notebook. */
object Entries : Api() {
    private val entriesPath = defaultNotebookPath / "entries"
    private val entryPath = entriesPath / path("entryId", entryIdFormat).description("UUIDv7 of the entry.")
    private val entryResponse = jsonBody<EntryResponse>(registry = resourceIdSchemas)
    private val entryNotFound = (Status.NotFound with problemBody)
        .description("No active entry with that identifier is available to the signed-in account.")
    private val invalidEntry = (Status.UnprocessableContent with problemBody)
        .description("An entry must have a title, body, or both.")

    val create by post(entriesPath)
        .summary("Create an entry")
        .description("Saves a new plain-text entry in the signed-in account's default notebook.")
        .tag("Entries")
        .input(jsonBody<EntryRequest>(), description = "The plain-text body and an optional title.")
        .output((Status.Created with entryResponse).description("The saved entry."))
        .output(authenticationRequired)
        .output(invalidEntry)

    val list by get(entriesPath)
        .summary("List entries")
        .description("Lists active entries in the default notebook, with the most recently updated first.")
        .tag("Entries")
        .output(
            (Status.Ok with jsonBody<EntryListResponse>(registry = resourceIdSchemas))
                .description("The ordered list of active entries.")
        )
        .output(authenticationRequired)

    val read by get(entryPath)
        .summary("Get an entry")
        .description("Returns one active entry from the signed-in account's default notebook.")
        .tag("Entries")
        .output((Status.Ok with entryResponse).description("The saved entry."))
        .output(authenticationRequired)
        .output(entryNotFound)

    val update by put(entryPath)
        .summary("Update an entry")
        .description("Replaces both text fields of an active entry and keeps its identifier.")
        .tag("Entries")
        .input(
            jsonBody<EntryRequest>(),
            description = "The new plain-text body and title. Omit the title to clear it."
        )
        .output((Status.Ok with entryResponse).description("The updated entry."))
        .output(authenticationRequired)
        .output(entryNotFound)
        .output(invalidEntry)

    val delete by delete(entryPath)
        .summary("Delete an entry")
        .description("Removes an active entry from normal access in the signed-in account's default notebook.")
        .tag("Entries")
        .output((Status.NoContent with noBody).description("The entry was deleted. There is no response body."))
        .output(authenticationRequired)
        .output(entryNotFound)
}
