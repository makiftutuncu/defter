package dev.akif.defter.backend

import dev.akif.defter.api.EntryRequest
import dev.akif.defter.api.EntryResponse
import dev.akif.defter.api.NotebookResponse
import dev.akif.defter.domain.Entry
import dev.akif.defter.domain.EntryId
import dev.akif.defter.domain.Notebook
import dev.akif.tapik.valuetypes.DecodeResult
import kotlin.time.Instant

internal fun EntryRequest.toDomain(id: EntryId, updatedAt: Instant): DecodeResult<Entry> =
    Entry.of(id, title, body, updatedAt)

internal fun Entry.toResponse(): EntryResponse = EntryResponse(
    id = id,
    title = title,
    body = body,
    updatedAt = updatedAt
)

internal fun Notebook.toResponse(): NotebookResponse = NotebookResponse(id)
