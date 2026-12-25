package dev.akif.defter.domain

import dev.akif.tapik.valuetypes.DecodeError
import dev.akif.tapik.valuetypes.DecodeResult
import dev.akif.tapik.valuetypes.RefinementException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

class EntryTest {
    private val id = EntryId.orThrow(Uuid.parse("01894f08-5a20-7000-8000-000000000001"))
    private val updatedAt = Instant.parse("2026-12-20T11:00:00Z")

    @Test
    fun treatsNullAndEmptyTitlesAsUntitled() {
        val body = "İlk satır\n- [ ] Çağrı"

        for (title in listOf(null, "")) {
            val entry = assertIs<DecodeResult.Success<Entry>>(Entry.of(id, title, body, updatedAt)).value
            assertNull(entry.title)
            assertEquals(body, entry.body)
        }
    }

    @Test
    fun requiresContentInAtLeastOneField() {
        val error = DecodeError("An entry needs a title or a body.")

        assertEquals(DecodeResult.Failure(error), Entry.of(id, null, "", updatedAt))
        assertNull(Entry.orNull(id, "", "", updatedAt))
        val exception = assertFailsWith<RefinementException> { Entry.orThrow(id, "", "", updatedAt) }
        assertEquals(listOf(error), exception.errors)

        val entry = Entry.orThrow(id, "Başlık", "", updatedAt)
        assertEquals("Başlık", entry.title)
        assertEquals("", entry.body)
    }
}
