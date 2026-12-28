package dev.akif.defter.domain

import dev.akif.tapik.outcome.Outcome
import dev.akif.tapik.outcome.OutcomeError
import dev.akif.tapik.valuetypes.SmartConstructor
import dev.akif.tapik.valuetypes.ValueType
import kotlin.time.Instant

/** A plain-text entry. An empty title becomes null. The title or the body must have content. */
@ConsistentCopyVisibility
data class Entry private constructor(
    val id: EntryId,
    val title: String?,
    val body: String,
    val status: EntryStatus,
    val createdAt: Instant,
    val updatedAt: Instant
) : ValueType<Entry, Entry> {
    override val get: Entry get() = this

    companion object : SmartConstructor<Entry, Entry>(
        constructor = { entry -> entry.copy(title = entry.title?.ifEmpty { null }) },
        validation = { entry ->
            if (entry.title.isNullOrEmpty() && entry.body.isEmpty()) {
                OutcomeError("An entry needs a title or a body.")
            } else {
                null
            }
        }
    ) {
        fun of(
            id: EntryId,
            title: String?,
            body: String,
            status: EntryStatus,
            createdAt: Instant,
            updatedAt: Instant
        ): Outcome<Entry> =
            of(Entry(id, title, body, status, createdAt, updatedAt))
    }
}
