package dev.akif.defter.domain

import dev.akif.tapik.valuetypes.DecodeError
import dev.akif.tapik.valuetypes.DecodeResult
import dev.akif.tapik.valuetypes.RefinementException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class ResourceIdTest {
    @Test
    fun acceptsAnExistingUuidV7() {
        val uuid = Uuid.parse("01894f08-5a20-7000-8000-000000000001")
        val entryId = EntryId.orThrow(uuid)
        val notebookId = NotebookId.orThrow(uuid)

        assertEquals(DecodeResult.Success(entryId), EntryId.of(uuid))
        assertEquals(DecodeResult.Success(notebookId), NotebookId.of(uuid))
        assertEquals(uuid, entryId.get)
        assertEquals(uuid, notebookId.get)
    }

    @Test
    fun rejectsOtherVersionsAndVariants() {
        val uuidV4 = Uuid.parse("01894f08-5a20-4000-8000-000000000001")
        val wrongVariant = Uuid.parse("01894f08-5a20-7000-c000-000000000001")
        val error = DecodeError("Expected an IETF UUIDv7.")

        for (invalid in listOf(Uuid.NIL, uuidV4, wrongVariant)) {
            assertEquals(DecodeResult.Failure(error), EntryId.of(invalid))
            assertEquals(DecodeResult.Failure(error), NotebookId.of(invalid))
            assertNull(EntryId.orNull(invalid))
            assertNull(NotebookId.orNull(invalid))
            assertEquals(listOf(error), assertFailsWith<RefinementException> { EntryId.orThrow(invalid) }.errors)
            assertEquals(listOf(error), assertFailsWith<RefinementException> { NotebookId.orThrow(invalid) }.errors)
        }
    }

    @Test
    fun generatesValidIdsInIncreasingOrder() {
        val notebookId = NotebookId.random()
        val entryId = EntryId.random()

        assertEquals(notebookId, NotebookId.orNull(notebookId.get))
        assertEquals(entryId, EntryId.orNull(entryId.get))
        assertTrue(notebookId.get < entryId.get)
    }
}
