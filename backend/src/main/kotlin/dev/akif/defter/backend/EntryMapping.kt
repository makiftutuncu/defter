package dev.akif.defter.backend

import dev.akif.defter.api.EntryRequest
import dev.akif.defter.api.EntryResponse
import dev.akif.defter.api.NotebookResponse
import dev.akif.defter.domain.Entry
import dev.akif.defter.domain.EntryId
import dev.akif.defter.domain.EntryStatus
import dev.akif.defter.domain.Notebook
import dev.akif.tapik.outcome.Outcome
import kotlin.time.Instant

internal fun EntryRequest.toDomain(
    id: EntryId,
    status: EntryStatus,
    createdAt: Instant,
    updatedAt: Instant
): Outcome<Entry> =
    Entry.of(id, title, body, status, createdAt, updatedAt)

internal fun Entry.toResponse(): EntryResponse =
    EntryResponse(
        id = id,
        title = title,
        body = body,
        status = status,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

internal fun Notebook.toResponse(): NotebookResponse =
    NotebookResponse(id, createdAt, updatedAt)
