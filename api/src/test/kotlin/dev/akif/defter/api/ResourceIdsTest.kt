package dev.akif.defter.api

import dev.akif.defter.domain.EntryId
import dev.akif.defter.domain.NotebookId
import dev.akif.tapik.ObjectSchema
import dev.akif.tapik.format
import dev.akif.tapik.format.kotlinx.jsonFormat
import dev.akif.tapik.valuetypes.DecodeError
import dev.akif.tapik.valuetypes.DecodeResult
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant
import kotlin.uuid.Uuid

class ResourceIdsTest {
    @Test
    fun keepsEntryIdsAsUuidStringsInJsonAndPaths() {
        val wireId = "01894f08-5a20-7000-8000-000000000001"
        val id = EntryId.orThrow(Uuid.parse(wireId))
        val entry = EntryResponse(id, null, "Note", Instant.parse("2026-12-20T11:00:00Z"))
        val json = """{"id":"$wireId","title":null,"body":"Note","updatedAt":"2026-12-20T11:00:00Z"}"""

        assertEquals(json, Json.encodeToString(entry))
        assertEquals(entry, Json.decodeFromString<EntryResponse>(json))
        assertEquals(wireId, entryIdFormat.encode(id))
        assertEquals(DecodeResult.Success(id), entryIdFormat.decode(wireId))
        assertEquals(format.uuid.schema, entryIdFormat.schema)
    }

    @Test
    fun keepsNotebookIdsAsUuidStringsInJson() {
        val wireId = "01894f08-5a20-7000-8000-000000000011"
        val notebook = NotebookResponse(NotebookId.orThrow(Uuid.parse(wireId)))
        val json = """{"id":"$wireId"}"""

        assertEquals(json, Json.encodeToString(notebook))
        assertEquals(notebook, Json.decodeFromString<NotebookResponse>(json))
    }

    @Test
    fun keepsTheRawUuidSchemaForRefinedIds() {
        val entry = assertIs<ObjectSchema>(jsonFormat<EntryResponse>(registry = resourceIdSchemas).schema)
        val notebook = assertIs<ObjectSchema>(jsonFormat<NotebookResponse>(registry = resourceIdSchemas).schema)

        assertEquals(format.uuid.schema, entry.properties.getValue("id").schema)
        assertEquals(format.uuid.schema, notebook.properties.getValue("id").schema)
    }

    @Test
    fun rejectsOtherUuidVersionsAndVariantsDuringDecoding() {
        val entry = jsonFormat<EntryResponse>(registry = resourceIdSchemas)
        val notebook = jsonFormat<NotebookResponse>(registry = resourceIdSchemas)
        val uuidV4 = "01894f08-5a20-4000-8000-000000000001"
        val wrongVariant = "01894f08-5a20-7000-c000-000000000001"
        for (invalid in listOf(uuidV4, wrongVariant)) {
            val entryJson = """{"id":"$invalid","title":null,"body":"Note","updatedAt":"2026-12-20T11:00:00Z"}"""
            val notebookJson = """{"id":"$invalid"}"""
            val results = listOf(
                entry.decode(entryJson.encodeToByteArray()),
                notebook.decode(notebookJson.encodeToByteArray()),
                entryIdFormat.decode(invalid)
            )
            for (result in results) {
                val failure = assertIs<DecodeResult.Failure>(result)
                assertEquals(DecodeError("Expected an IETF UUIDv7."), failure.errors.single())
            }
        }
    }

    @Test
    fun rejectsIdsWithoutHyphensInPaths() {
        val failure = assertIs<DecodeResult.Failure>(entryIdFormat.decode("01894f085a2070008000000000000001"))
        assertEquals("Expected a UUID.", failure.errors.single().message)
    }
}
