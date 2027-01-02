package dev.akif.defter.backend

import dev.akif.defter.api.EntryListResponse
import dev.akif.defter.api.EntryRequest
import dev.akif.defter.api.EntryResponse
import dev.akif.defter.api.NotebookResponse
import dev.akif.defter.api.Problem
import dev.akif.defter.api.entryLocation
import dev.akif.defter.backend.generated.entries.*
import dev.akif.defter.backend.generated.notebooks.GetDefaultResponse
import dev.akif.defter.backend.generated.notebooks.NotebooksServer
import dev.akif.defter.backend.generated.notebooks.notebooksRoutes
import dev.akif.defter.domain.Entry
import dev.akif.defter.domain.EntryId
import dev.akif.defter.domain.EntryStatus
import dev.akif.defter.domain.Notebook
import dev.akif.defter.domain.NotebookId
import dev.akif.tapik.outcome.Outcome
import io.ktor.client.request.*
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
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
    fun preservesTurkishTextInEntriesWithAnOmittedNullOrEmptyTitle() =
        testApplication {
            mountRoutes(Account.OWNER)

            val requests = listOf(
                """{"body":"İlk satır\n- [ ] Çağrı"}""",
                """{"body":"İlk satır\n- [ ] Çağrı","title":null}""",
                """{"body":"İlk satır\n- [ ] Çağrı","title":""}"""
            )
            requests.forEachIndexed { index, request ->
                val id = entryId(index + 1).get
                val expected = """
                {"id":"$id","title":null,"body":"İlk satır\n- [ ] Çağrı","status":"ACTIVE",
                "createdAt":"${start + index.seconds}","updatedAt":"${start + index.seconds}"}
                """.trimIndent()
                val created = client.post(ENTRIES_PATH) { jsonBody(request) }
                assertJson(created, HttpStatusCode.Created, expected)
                val location = assertNotNull(created.headers[HttpHeaders.Location])
                assertEquals("$ENTRIES_PATH/$id", location)
                assertJson(client.get(location), HttpStatusCode.OK, expected)
            }
        }

    @Test
    fun updatesAndDeletesEntriesInTheDefaultNotebook() =
        testApplication {
            mountRoutes(Account.OWNER)

            assertJson(client.get(NOTEBOOK_PATH), HttpStatusCode.OK, notebookJson(OWNER_NOTEBOOK_ID))
            val first = client.post(ENTRIES_PATH) { jsonBody("""{"title":"Toplantı","body":"İlk not"}""") }
            val second = client.post(ENTRIES_PATH) { jsonBody("""{"body":"İkinci not"}""") }
            val firstEntry = """
            {"id":"$firstEntryId","title":"Toplantı","body":"İlk not","status":"ACTIVE",
            "createdAt":"$start","updatedAt":"$start"}
            """.trimIndent()
            val secondEntry = """
            {"id":"${entryId(2).get}","title":null,"body":"İkinci not","status":"ACTIVE",
            "createdAt":"${start + 1.seconds}","updatedAt":"${start + 1.seconds}"}
            """.trimIndent()
            assertJson(first, HttpStatusCode.Created, firstEntry)
            assertJson(second, HttpStatusCode.Created, secondEntry)
            assertJson(client.get(ENTRIES_PATH), HttpStatusCode.OK, """{"entries":[$secondEntry,$firstEntry]}""")

            val updated = client.put("$ENTRIES_PATH/$firstEntryId") { jsonBody("""{"body":"Güncel not"}""") }
            val updatedEntry = """
            {"id":"$firstEntryId","title":null,"body":"Güncel not","status":"ACTIVE",
            "createdAt":"$start","updatedAt":"${start + 2.seconds}"}
            """.trimIndent()
            assertJson(updated, HttpStatusCode.OK, updatedEntry)
            assertJson(client.get(ENTRIES_PATH), HttpStatusCode.OK, """{"entries":[$updatedEntry,$secondEntry]}""")

            assertEmpty(client.delete("$ENTRIES_PATH/$firstEntryId"), HttpStatusCode.NoContent)
            assertProblem(client.get("$ENTRIES_PATH/$firstEntryId"), HttpStatusCode.NotFound)
            assertJson(client.get(ENTRIES_PATH), HttpStatusCode.OK, """{"entries":[$secondEntry]}""")
        }

    @Test
    fun rejectsInvalidTextWithProblemDetails() =
        testApplication {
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
    fun rejectsMalformedJsonAndUnsupportedMediaWithGenericProblemDetails() =
        testApplication {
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
    fun rejectsInvalidEntryIdsWithProblemDetails() =
        testApplication {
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
            val expected = """
            {"id":"$firstEntryId","title":null,"body":"Not","status":"ACTIVE","createdAt":"$start","updatedAt":"$start"}
            """.trimIndent()
            assertJson(original, HttpStatusCode.OK, expected)
        }

    @Test
    fun rejectsInvalidNotebookIdsWithProblemDetails() =
        testApplication {
            mountRoutes(Account.OWNER)

            for (invalidId in listOf("default", "01894f08-5a20-4000-8000-000000000011")) {
                assertProblem(client.get("/api/v1/notebooks/$invalidId/entries"), HttpStatusCode.BadRequest)
            }
        }

    @Test
    fun reportsUnauthorizedWhenTheHandlerHasNoAccount() =
        testApplication {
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
    fun forbidsAccessToEntriesInANotebookOwnedByAnotherAccount() =
        testApplication {
            mountRoutes(Account.OTHER, listOf(ownerEntry))

            val json = """{"body":"Çağrı"}"""
            assertJson(client.get(NOTEBOOK_PATH), HttpStatusCode.OK, notebookJson(OTHER_NOTEBOOK_ID))
            assertProblem(client.post(ENTRIES_PATH) { jsonBody(json) }, HttpStatusCode.Forbidden)
            assertProblem(client.get(ENTRIES_PATH), HttpStatusCode.Forbidden)
            assertProblem(client.get("$ENTRIES_PATH/$firstEntryId"), HttpStatusCode.Forbidden)
            assertProblem(client.put("$ENTRIES_PATH/$firstEntryId") { jsonBody(json) }, HttpStatusCode.Forbidden)
            assertProblem(client.delete("$ENTRIES_PATH/$firstEntryId"), HttpStatusCode.Forbidden)
        }

    @Test
    fun reportsNotFoundForUnknownNotebooksAndEntriesOutsideTheNotebook() =
        testApplication {
            mountRoutes(Account.OTHER, listOf(ownerEntry))

            val json = """{"body":"Çağrı"}"""
            assertJson(client.get(OTHER_ENTRIES_PATH), HttpStatusCode.OK, """{"entries":[]}""")
            assertProblem(client.post(UNKNOWN_ENTRIES_PATH) { jsonBody(json) }, HttpStatusCode.NotFound)
            assertProblem(client.get(UNKNOWN_ENTRIES_PATH), HttpStatusCode.NotFound)
            for (path in listOf(OTHER_ENTRIES_PATH, UNKNOWN_ENTRIES_PATH)) {
                assertProblem(client.get("$path/$firstEntryId"), HttpStatusCode.NotFound)
                assertProblem(client.put("$path/$firstEntryId") { jsonBody(json) }, HttpStatusCode.NotFound)
                assertProblem(client.delete("$path/$firstEntryId"), HttpStatusCode.NotFound)
            }
        }

    private fun ApplicationTestBuilder.mountRoutes(account: Account?, initialEntries: List<OwnedEntry> = emptyList()) {
        application {
            routing {
                install(ProblemResponses)
                notebooksRoutes(
                    object : NotebooksServer {
                        override suspend fun getDefault(): GetDefaultResponse =
                            account?.notebook?.let {
                                GetDefaultResponse.Ok(NotebookResponse(it.id, it.createdAt, it.updatedAt))
                            }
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

        override suspend fun create(notebookId: NotebookId, body: EntryRequest): CreateResponse {
            if (account == null) return CreateResponse.Unauthorized(unauthorized)
            if (belongsToAnotherAccount(notebookId)) return CreateResponse.Forbidden(forbidden)
            if (account.notebook.id != notebookId) return CreateResponse.NotFound(notFound)
            val now = start + writes.seconds
            val entry = when (
                val result = Entry.of(
                    entryId(nextId),
                    body.title,
                    body.body,
                    EntryStatus.ACTIVE,
                    now,
                    now
                )
            ) {
                is Outcome.Success -> result.value
                is Outcome.Failure -> return CreateResponse.UnprocessableContent(invalidEntry(result))
            }
            nextId++
            writes++
            entries[entry.id] = OwnedEntry(account, entry)
            return CreateResponse.Created(entry.toResponse(), entryLocation(notebookId, entry.id))
        }

        override suspend fun list(notebookId: NotebookId): ListResponse {
            if (account == null) return ListResponse.Unauthorized(unauthorized)
            if (belongsToAnotherAccount(notebookId)) return ListResponse.Forbidden(forbidden)
            if (account.notebook.id != notebookId) return ListResponse.NotFound(notFound)
            val results = entries.values.filter { it.account == account }
                .sortedByDescending { it.entry.updatedAt }
                .map { it.entry.toResponse() }
            return ListResponse.Ok(EntryListResponse(results))
        }

        override suspend fun read(notebookId: NotebookId, entryId: EntryId): ReadResponse {
            if (account == null) return ReadResponse.Unauthorized(unauthorized)
            if (belongsToAnotherAccount(notebookId)) return ReadResponse.Forbidden(forbidden)
            val entry = findOwnedEntry(notebookId, entryId) ?: return ReadResponse.NotFound(notFound)
            return ReadResponse.Ok(entry.toResponse())
        }

        override suspend fun update(notebookId: NotebookId, entryId: EntryId, body: EntryRequest): UpdateResponse {
            if (account == null) return UpdateResponse.Unauthorized(unauthorized)
            if (belongsToAnotherAccount(notebookId)) return UpdateResponse.Forbidden(forbidden)
            val entry = findOwnedEntry(notebookId, entryId) ?: return UpdateResponse.NotFound(notFound)
            val now = start + writes.seconds
            val updated = when (
                val result = Entry.of(
                    entry.id,
                    body.title,
                    body.body,
                    entry.status,
                    entry.createdAt,
                    now
                )
            ) {
                is Outcome.Success -> result.value
                is Outcome.Failure -> return UpdateResponse.UnprocessableContent(invalidEntry(result))
            }
            writes++
            entries[entry.id] = OwnedEntry(account, updated)
            return UpdateResponse.Ok(updated.toResponse())
        }

        override suspend fun delete(notebookId: NotebookId, entryId: EntryId): DeleteResponse {
            if (account == null) return DeleteResponse.Unauthorized(unauthorized)
            if (belongsToAnotherAccount(notebookId)) return DeleteResponse.Forbidden(forbidden)
            val entry = findOwnedEntry(notebookId, entryId) ?: return DeleteResponse.NotFound(notFound)
            entries.remove(entry.id)
            return DeleteResponse.NoContent
        }

        private fun belongsToAnotherAccount(id: NotebookId): Boolean =
            Account.entries.any { it != account && it.notebook.id == id }

        private fun findOwnedEntry(notebookId: NotebookId, id: EntryId): Entry? =
            entries[id]?.takeIf { it.account == account && it.account.notebook.id == notebookId }?.entry

        private fun Entry.toResponse(): EntryResponse =
            EntryResponse(id, title, body, status, createdAt, updatedAt)
    }

    private enum class Account(val notebook: Notebook) {
        OWNER(notebook(OWNER_NOTEBOOK_ID)),
        OTHER(notebook(OTHER_NOTEBOOK_ID))
    }

    private data class OwnedEntry(val account: Account, val entry: Entry)

    private companion object {
        const val NOTEBOOK_PATH = "/api/v1/notebooks/default"
        const val OWNER_NOTEBOOK_ID = "01894f08-5a20-7000-8000-000000000011"
        const val OTHER_NOTEBOOK_ID = "01894f08-5a20-7000-8000-000000000012"
        const val ENTRIES_PATH = "/api/v1/notebooks/$OWNER_NOTEBOOK_ID/entries"
        const val OTHER_ENTRIES_PATH = "/api/v1/notebooks/$OTHER_NOTEBOOK_ID/entries"
        const val UNKNOWN_ENTRIES_PATH = "/api/v1/notebooks/01894f08-5a20-7000-8000-000000000013/entries"
        val start = Instant.parse("2026-12-20T11:00:00Z")
        val firstEntryId = entryId(1).get
        val ownerEntry = OwnedEntry(Account.OWNER, ownerEntry())
        val unauthorized = Problem(title = "Unauthorized", status = 401)
        val forbidden = Problem(title = "Forbidden", status = 403)
        val notFound = Problem(title = "Not Found", status = 404)

        fun invalidEntry(failure: Outcome.Failure): Problem =
            Problem(
                title = "Unprocessable Content",
                status = 422,
                detail = failure.errors.joinToString { it.message }
            )

        fun ownerEntry(): Entry {
            val result = Entry.of(entryId(1), null, "Not", EntryStatus.ACTIVE, start, start)
            return assertIs<Outcome.Success<Entry>>(result).value
        }

        fun notebookJson(id: String): String =
            """{"id":"$id","createdAt":"$start","updatedAt":"$start"}"""

        fun notebook(id: String): Notebook =
            Notebook(NotebookId.orThrow(Uuid.parse(id)), start, start)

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
