package dev.akif.defter.api

import dev.akif.defter.domain.EntryId
import dev.akif.defter.domain.EntryStatus
import dev.akif.defter.domain.NotebookId
import dev.akif.tapik.ObjectSchema
import dev.akif.tapik.format
import dev.akif.tapik.format.kotlinx.jsonFormat
import dev.akif.tapik.outcome.Outcome
import dev.akif.tapik.outcome.OutcomeError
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
        val entry = EntryResponse(id, null, "Note", EntryStatus.ACTIVE, createdAt, updatedAt)
        val json = """{"id":"$wireId","title":null,"body":"Note","status":"ACTIVE",$TIMESTAMPS}"""

        assertEquals(json, Json.encodeToString(entry))
        assertEquals(entry, Json.decodeFromString<EntryResponse>(json))
        assertEquals(wireId, Entries.entryId.format.encode(id))
        assertEquals(Outcome.Success(id), Entries.entryId.format.decode(wireId))
        assertEquals(format.uuid.schema, Entries.entryId.format.schema)
    }

    @Test
    fun keepsNotebookIdsAsUuidStringsInJson() {
        val wireId = "01894f08-5a20-7000-8000-000000000011"
        val notebook = NotebookResponse(NotebookId.orThrow(Uuid.parse(wireId)), createdAt, updatedAt)
        val json = """{"id":"$wireId",$TIMESTAMPS}"""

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
            val entryJson = """{"id":"$invalid","title":null,"body":"Note","status":"ACTIVE",$TIMESTAMPS}"""
            val notebookJson = """{"id":"$invalid",$TIMESTAMPS}"""
            val results = listOf(
                entry.decode(entryJson.encodeToByteArray()),
                notebook.decode(notebookJson.encodeToByteArray()),
                Entries.entryId.format.decode(invalid)
            )
            for (result in results) {
                val failure = assertIs<Outcome.Failure>(result)
                assertEquals(OutcomeError("Expected an IETF UUIDv7."), failure.errors.single())
            }
        }
    }

    @Test
    fun rejectsIdsWithoutHyphensInPaths() {
        val failure = assertIs<Outcome.Failure>(Entries.entryId.format.decode("01894f085a2070008000000000000001"))
        assertEquals("Expected a UUID.", failure.errors.single().message)
    }

    @Test
    fun buildsEntryLocationsFromTheContractPath() {
        val notebookId = NotebookId.orThrow(Uuid.parse("01894f08-5a20-7000-8000-000000000011"))
        val entryId = EntryId.orThrow(Uuid.parse("01894f08-5a20-7000-8000-000000000001"))

        assertEquals(
            "/api/v1/notebooks/${notebookId.get}/entries/${entryId.get}",
            entryLocation(notebookId, entryId)
        )
    }

    private companion object {
        val createdAt = Instant.parse("2026-12-20T11:00:00Z")
        val updatedAt = Instant.parse("2026-12-20T12:00:00Z")
        const val TIMESTAMPS = """"createdAt":"2026-12-20T11:00:00Z","updatedAt":"2026-12-20T12:00:00Z""""
    }
}
