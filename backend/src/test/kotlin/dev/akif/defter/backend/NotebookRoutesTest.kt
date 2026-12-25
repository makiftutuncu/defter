package dev.akif.defter.backend

import dev.akif.defter.api.EntryListResponse
import dev.akif.defter.api.EntryRequest
import dev.akif.defter.api.Problem
import dev.akif.defter.backend.generated.entries.*
import dev.akif.defter.backend.generated.notebooks.GetDefaultResponse
import dev.akif.defter.backend.generated.notebooks.NotebooksServer
import dev.akif.defter.backend.generated.notebooks.notebooksRoutes
import dev.akif.defter.domain.Entry
import dev.akif.defter.domain.EntryId
import dev.akif.defter.domain.Notebook
import dev.akif.defter.domain.NotebookId
import dev.akif.tapik.valuetypes.DecodeResult
import io.ktor.client.request.*
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.routing.routing
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlin.test.*
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.Uuid

class NotebookRoutesTest {
    @Test
    fun preservesTurkishTextInEntriesWithAnOmittedNullOrEmptyTitle() = testApplication {
        mountRoutes(Account.OWNER)

        val requests = listOf(
            """{"body":"İlk satır\n- [ ] Çağrı"}""",
            """{"body":"İlk satır\n- [ ] Çağrı","title":null}""",
            """{"body":"İlk satır\n- [ ] Çağrı","title":""}"""
        )
        requests.forEachIndexed { index, request ->
            val id = entryId(index + 1).get
            val expected = """
                {"id":"$id","title":null,"body":"İlk satır\n- [ ] Çağrı","updatedAt":"${start + index.seconds}"}
            """.trimIndent()
            val created = client.post(ENTRIES_PATH) { jsonBody(request) }
            assertJson(created, HttpStatusCode.Created, expected)
            assertJson(client.get("$ENTRIES_PATH/$id"), HttpStatusCode.OK, expected)
        }
    }

    @Test
    fun updatesAndDeletesEntriesInTheDefaultNotebook() = testApplication {
        mountRoutes(Account.OWNER)

        assertJson(client.get(NOTEBOOK_PATH), HttpStatusCode.OK, """{"id":"$OWNER_NOTEBOOK_ID"}""")
        val first = client.post(ENTRIES_PATH) { jsonBody("""{"title":"Toplantı","body":"İlk not"}""") }
        val second = client.post(ENTRIES_PATH) { jsonBody("""{"body":"İkinci not"}""") }
        val firstEntry = """
            {"id":"$firstEntryId","title":"Toplantı","body":"İlk not","updatedAt":"$start"}
        """.trimIndent()
        val secondEntry = """
            {"id":"${entryId(2).get}","title":null,"body":"İkinci not","updatedAt":"${start + 1.seconds}"}
        """.trimIndent()
        assertJson(first, HttpStatusCode.Created, firstEntry)
        assertJson(second, HttpStatusCode.Created, secondEntry)
        assertJson(client.get(ENTRIES_PATH), HttpStatusCode.OK, """{"entries":[$secondEntry,$firstEntry]}""")

        val updated = client.put("$ENTRIES_PATH/$firstEntryId") { jsonBody("""{"body":"Güncel not"}""") }
        val updatedEntry = """
            {"id":"$firstEntryId","title":null,"body":"Güncel not","updatedAt":"${start + 2.seconds}"}
        """.trimIndent()
        assertJson(updated, HttpStatusCode.OK, updatedEntry)
        assertJson(client.get(ENTRIES_PATH), HttpStatusCode.OK, """{"entries":[$updatedEntry,$secondEntry]}""")

        assertEmpty(client.delete("$ENTRIES_PATH/$firstEntryId"), HttpStatusCode.NoContent)
        assertProblem(client.get("$ENTRIES_PATH/$firstEntryId"), HttpStatusCode.NotFound)
        assertJson(client.get(ENTRIES_PATH), HttpStatusCode.OK, """{"entries":[$secondEntry]}""")
    }

    @Test
    fun rejectsInvalidTextWithProblemDetails() = testApplication {
        mountRoutes(Account.OWNER, listOf(ownerEntry))

        assertProblem(
            client.post(ENTRIES_PATH) { jsonBody("""{"title":"","body":""}""") },
            HttpStatusCode.UnprocessableEntity,
            title = "Unprocessable Content",
            detail = "An entry needs a title or a body."
        )
        assertProblem(
            client.put("$ENTRIES_PATH/$firstEntryId") { jsonBody("""{"body":""}""") },
            HttpStatusCode.UnprocessableEntity,
            title = "Unprocessable Content",
            detail = "An entry needs a title or a body."
        )
    }

    @Test
    fun rejectsMalformedJsonAndUnsupportedMediaWithGenericProblemDetails() = testApplication {
        mountRoutes(Account.OWNER)

        val malformed = client.post(ENTRIES_PATH) { jsonBody("""{"body":"Özel not içeriği","title":[}""") }
        assertProblem(malformed, HttpStatusCode.BadRequest)

        val unsupported = client.post(ENTRIES_PATH) {
            contentType(ContentType.Text.Plain)
            setBody("Özel not içeriği")
        }
        assertProblem(unsupported, HttpStatusCode.UnsupportedMediaType)
    }

    @Test
    fun rejectsInvalidEntryIdsWithProblemDetails() = testApplication {
        mountRoutes(Account.OWNER, listOf(ownerEntry))

        val invalidIds = listOf(
            "01894f08-5a20-7000-8000-1",
            "01894f08-5a20-4000-8000-000000000001",
            "01894f08-5a20-7000-0000-000000000001"
        )
        for (invalidId in invalidIds) {
            val path = "$ENTRIES_PATH/$invalidId"
            assertProblem(client.get(path), HttpStatusCode.BadRequest)
            assertProblem(client.put(path) { jsonBody("""{"body":"Changed text"}""") }, HttpStatusCode.BadRequest)
            assertProblem(client.delete(path), HttpStatusCode.BadRequest)
        }

        val original = client.get("$ENTRIES_PATH/$firstEntryId")
        val expected = """{"id":"$firstEntryId","title":null,"body":"Not","updatedAt":"$start"}"""
        assertJson(original, HttpStatusCode.OK, expected)
    }

    @Test
    fun reportsUnauthorizedWhenTheHandlerHasNoAccount() = testApplication {
        mountRoutes(account = null, initialEntries = listOf(ownerEntry))

        val json = """{"body":"Çağrı"}"""
        assertProblem(client.get(NOTEBOOK_PATH), HttpStatusCode.Unauthorized)
        assertProblem(client.post(ENTRIES_PATH) { jsonBody(json) }, HttpStatusCode.Unauthorized)
        assertProblem(client.get(ENTRIES_PATH), HttpStatusCode.Unauthorized)
        assertProblem(client.get("$ENTRIES_PATH/$firstEntryId"), HttpStatusCode.Unauthorized)
        assertProblem(client.put("$ENTRIES_PATH/$firstEntryId") { jsonBody(json) }, HttpStatusCode.Unauthorized)
        assertProblem(client.delete("$ENTRIES_PATH/$firstEntryId"), HttpStatusCode.Unauthorized)
    }

    @Test
    fun reportsNotFoundForAnEntryOwnedByAnotherAccount() = testApplication {
        mountRoutes(Account.OTHER, listOf(ownerEntry))

        assertJson(client.get(NOTEBOOK_PATH), HttpStatusCode.OK, """{"id":"$OTHER_NOTEBOOK_ID"}""")
        assertJson(client.get(ENTRIES_PATH), HttpStatusCode.OK, """{"entries":[]}""")
        assertProblem(client.get("$ENTRIES_PATH/$firstEntryId"), HttpStatusCode.NotFound)
        assertProblem(
            client.put("$ENTRIES_PATH/$firstEntryId") { jsonBody("""{"body":"Çağrı"}""") },
            HttpStatusCode.NotFound
        )
        assertProblem(client.delete("$ENTRIES_PATH/$firstEntryId"), HttpStatusCode.NotFound)
    }

    private fun ApplicationTestBuilder.mountRoutes(account: Account?, initialEntries: List<OwnedEntry> = emptyList()) {
        application {
            routing {
                install(ProblemResponses)
                notebooksRoutes(
                    object : NotebooksServer {
                        override suspend fun getDefault(): GetDefaultResponse =
                            account?.let { GetDefaultResponse.Ok(it.notebook.toResponse()) }
                                ?: GetDefaultResponse.Unauthorized(unauthorized)
                    }
                )
                entriesRoutes(TestEntries(account, initialEntries))
            }
        }
    }

    private class TestEntries(private val account: Account?, initialEntries: List<OwnedEntry>) : EntriesServer {
        private val entries = initialEntries.associateBy { it.entry.id }.toMutableMap()
        private var nextId = initialEntries.size + 1
        private var writes = 0

        override suspend fun create(body: EntryRequest): CreateResponse {
            if (account == null) return CreateResponse.Unauthorized(unauthorized)
            val entry = when (val result = body.toDomain(entryId(nextId), start + writes.seconds)) {
                is DecodeResult.Success -> result.value
                is DecodeResult.Failure -> return CreateResponse.UnprocessableContent(invalidEntry(result))
            }
            nextId++
            writes++
            entries[entry.id] = OwnedEntry(account, entry)
            return CreateResponse.Created(entry.toResponse())
        }

        override suspend fun list(): ListResponse {
            if (account == null) return ListResponse.Unauthorized(unauthorized)
            val results = entries.values.filter { it.account == account }
                .sortedByDescending { it.entry.updatedAt }
                .map { it.entry.toResponse() }
            return ListResponse.Ok(EntryListResponse(results))
        }

        override suspend fun read(entryId: EntryId): ReadResponse {
            if (account == null) return ReadResponse.Unauthorized(unauthorized)
            val entry = findOwnedEntry(entryId) ?: return ReadResponse.NotFound(notFound)
            return ReadResponse.Ok(entry.toResponse())
        }

        override suspend fun update(entryId: EntryId, body: EntryRequest): UpdateResponse {
            if (account == null) return UpdateResponse.Unauthorized(unauthorized)
            val entry = findOwnedEntry(entryId) ?: return UpdateResponse.NotFound(notFound)
            val updated = when (val result = body.toDomain(entry.id, start + writes.seconds)) {
                is DecodeResult.Success -> result.value
                is DecodeResult.Failure -> return UpdateResponse.UnprocessableContent(invalidEntry(result))
            }
            writes++
            entries[entry.id] = OwnedEntry(account, updated)
            return UpdateResponse.Ok(updated.toResponse())
        }

        override suspend fun delete(entryId: EntryId): DeleteResponse {
            if (account == null) return DeleteResponse.Unauthorized(unauthorized)
            val entry = findOwnedEntry(entryId) ?: return DeleteResponse.NotFound(notFound)
            entries.remove(entry.id)
            return DeleteResponse.NoContent
        }

        private fun findOwnedEntry(id: EntryId): Entry? = entries[id]?.takeIf { it.account == account }?.entry
    }

    private enum class Account(val notebook: Notebook) {
        OWNER(Notebook(NotebookId.orThrow(Uuid.parse(OWNER_NOTEBOOK_ID)))),
        OTHER(Notebook(NotebookId.orThrow(Uuid.parse(OTHER_NOTEBOOK_ID))))
    }

    private data class OwnedEntry(val account: Account, val entry: Entry)

    private companion object {
        const val NOTEBOOK_PATH = "/api/notebooks/default"
        const val ENTRIES_PATH = "$NOTEBOOK_PATH/entries"
        const val OWNER_NOTEBOOK_ID = "01894f08-5a20-7000-8000-000000000011"
        const val OTHER_NOTEBOOK_ID = "01894f08-5a20-7000-8000-000000000012"
        val start = Instant.parse("2026-12-20T11:00:00Z")
        val firstEntryId = entryId(1).get
        val ownerEntry = OwnedEntry(Account.OWNER, Entry.orThrow(entryId(1), null, "Not", start))
        val unauthorized = Problem(title = "Unauthorized", status = 401)
        val notFound = Problem(title = "Not Found", status = 404)

        fun invalidEntry(failure: DecodeResult.Failure): Problem = Problem(
            title = "Unprocessable Content",
            status = 422,
            detail = failure.errors.joinToString { it.message }
        )

        fun entryId(index: Int): EntryId {
            val suffix = index.toString(16).padStart(12, '0')
            return EntryId.orThrow(Uuid.parse("01894f08-5a20-7000-8000-$suffix"))
        }

        fun HttpRequestBuilder.jsonBody(payload: String) {
            contentType(ContentType.Application.Json)
            setBody(payload)
        }

        suspend fun assertEmpty(response: HttpResponse, status: HttpStatusCode) {
            assertEquals(status, response.status)
            assertNull(response.contentType())
            assertEquals("", response.bodyAsText())
        }

        suspend fun assertJson(response: HttpResponse, status: HttpStatusCode, expected: String) {
            assertEquals(status, response.status)
            assertEquals(ContentType.Application.Json, response.contentType()?.withoutParameters())
            assertEquals(Json.parseToJsonElement(expected), Json.parseToJsonElement(response.bodyAsText()))
        }
    }
}
