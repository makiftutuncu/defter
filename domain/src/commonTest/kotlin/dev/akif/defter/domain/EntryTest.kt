package dev.akif.defter.domain

import dev.akif.tapik.outcome.Outcome
import dev.akif.tapik.outcome.OutcomeError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

class EntryTest {
    private val id = EntryId.orThrow(Uuid.parse("01894f08-5a20-7000-8000-000000000001"))
    private val createdAt = Instant.parse("2026-12-20T11:00:00Z")
    private val updatedAt = Instant.parse("2026-12-20T12:00:00Z")

    @Test
    fun treatsNullAndEmptyTitlesAsUntitled() {
        val body = "İlk satır\n- [ ] Çağrı"

        for (title in listOf(null, "")) {
            val entry = assertIs<Outcome.Success<Entry>>(entryOf(title, body)).value
            assertNull(entry.title)
            assertEquals(body, entry.body)
        }
    }

    @Test
    fun requiresContentInAtLeastOneField() {
        val error = OutcomeError("An entry needs a title or a body.")
        for (title in listOf(null, "")) {
            assertEquals(Outcome.Failure(error), entryOf(title, ""))
        }

        val entry = assertIs<Outcome.Success<Entry>>(entryOf("Başlık", "")).value
        assertEquals("Başlık", entry.title)
        assertEquals("", entry.body)
    }

    @Test
    fun keepsItsStatusAndTimestamps() {
        val entry = assertIs<Outcome.Success<Entry>>(entryOf(null, "Not", EntryStatus.DELETED)).value

        assertEquals(EntryStatus.DELETED, entry.status)
        assertEquals(createdAt, entry.createdAt)
        assertEquals(updatedAt, entry.updatedAt)
    }

    private fun entryOf(title: String?, body: String, status: EntryStatus = EntryStatus.ACTIVE): Outcome<Entry> =
        Entry.of(id, title, body, status, createdAt, updatedAt)
}
