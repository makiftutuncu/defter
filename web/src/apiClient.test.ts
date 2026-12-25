import { QueryClient } from "@tanstack/react-query"
import { expect, test, vi } from "vitest"
import { requireSuccessfulResponse } from "./apiResponse"
import { FetchEntriesClient, FetchNotebooksClient, type Problem } from "./generated/api"

const baseUrl = "https://defter.test"
const notebookId = "01894f08-5a20-7000-8000-000000000011"
const notebookUrl = `${baseUrl}/api/v1/notebooks/default`
const entriesUrl = `${baseUrl}/api/v1/notebooks/${notebookId}/entries`
const entry = {
  id: "01894f08-5a20-7000-8000-000000000001",
  title: null,
  body: "İlk satır\n- [ ] Çağrı",
  status: "ACTIVE",
  createdAt: "2026-12-20T11:00:00Z",
  updatedAt: "2026-12-20T12:00:00Z",
}
const entryUrl = `${entriesUrl}/${entry.id}`
const problemHeaders = { "Content-Type": "application/problem+json" }

test("reads the default notebook", async () => {
  const notebook = { id: notebookId, createdAt: entry.createdAt, updatedAt: entry.updatedAt }
  const fetch = vi.fn<typeof window.fetch>().mockResolvedValueOnce(Response.json(notebook))
  const api = new FetchNotebooksClient({ baseUrl, fetch })

  await expect(api.getDefault()).resolves.toStrictEqual({ kind: "Ok", status: 200, body: notebook })
  expect(fetch).toHaveBeenCalledExactlyOnceWith(notebookUrl, expect.objectContaining({ method: "GET", body: null }))
})

const location = `/api/v1/notebooks/${notebookId}/entries/${entry.id}`

test.each([
  { title: "omitted", body: { body: entry.body } },
  { title: "null", body: { body: entry.body, title: null } },
  { title: "empty", body: { body: entry.body, title: "" } },
])("creates an entry with Turkish text when the title is $title", async ({ body }) => {
  const fetch = vi
    .fn<typeof window.fetch>()
    .mockResolvedValueOnce(Response.json(entry, { status: 201, headers: { Location: location } }))
  const api = new FetchEntriesClient({ baseUrl, fetch })

  await expect(api.create({ notebookId, body })).resolves.toStrictEqual({
    kind: "Created",
    status: 201,
    body: entry,
    headers: { location },
  })
  expect(fetch).toHaveBeenCalledExactlyOnceWith(entriesUrl, expect.objectContaining({ method: "POST" }))
  const init = fetch.mock.calls[0]?.[1]
  expect(new Headers(init?.headers).get("Content-Type")).toBe("application/json")
  expect(JSON.parse(String(init?.body))).toStrictEqual(body)
})

test("updates both text fields at the entry's UUID path", async () => {
  const body = { title: "Başlık", body: `${entry.body}\nSon satır` }
  const updated = { ...entry, ...body }
  const fetch = vi.fn<typeof window.fetch>().mockResolvedValueOnce(Response.json(updated))
  const api = new FetchEntriesClient({ baseUrl, fetch })

  await expect(api.update({ notebookId, entryId: entry.id, body })).resolves.toStrictEqual({
    kind: "Ok",
    status: 200,
    body: updated,
  })
  expect(fetch).toHaveBeenCalledExactlyOnceWith(entryUrl, expect.objectContaining({ method: "PUT" }))
  const init = fetch.mock.calls[0]?.[1]
  expect(new Headers(init?.headers).get("Content-Type")).toBe("application/json")
  expect(JSON.parse(String(init?.body))).toStrictEqual(body)
})

test("lists entries and reads one by ID", async () => {
  const list = { entries: [entry] }
  const fetch = vi
    .fn<typeof window.fetch>()
    .mockResolvedValueOnce(Response.json(list))
    .mockResolvedValueOnce(Response.json(entry))
  const api = new FetchEntriesClient({ baseUrl, fetch })

  await expect(api.list({ notebookId })).resolves.toStrictEqual({ kind: "Ok", status: 200, body: list })
  await expect(api.read({ notebookId, entryId: entry.id })).resolves.toStrictEqual({
    kind: "Ok",
    status: 200,
    body: entry,
  })
  expect(fetch).toHaveBeenNthCalledWith(1, entriesUrl, expect.objectContaining({ method: "GET", body: null }))
  expect(fetch).toHaveBeenNthCalledWith(2, entryUrl, expect.objectContaining({ method: "GET", body: null }))
})

test("accepts a bodyless delete response", async () => {
  const fetch = vi.fn<typeof window.fetch>().mockResolvedValueOnce(new Response(null, { status: 204 }))
  const api = new FetchEntriesClient({ baseUrl, fetch })

  const response = await api.delete({ notebookId, entryId: entry.id })
  expect(requireSuccessfulResponse(response)).toStrictEqual({ kind: "NoContent", status: 204 })
  expect(fetch).toHaveBeenCalledExactlyOnceWith(entryUrl, expect.objectContaining({ method: "DELETE", body: null }))
})

test("decodes Problem responses for unauthorized, forbidden, and missing resources", async () => {
  const unauthorized = { title: "Unauthorized", status: 401 } satisfies Problem
  const forbidden = { title: "Forbidden", status: 403 } satisfies Problem
  const notFound = { title: "Not Found", status: 404 } satisfies Problem
  const fetch = vi
    .fn<typeof window.fetch>()
    .mockResolvedValueOnce(Response.json(unauthorized, { status: 401, headers: problemHeaders }))
    .mockResolvedValueOnce(Response.json(forbidden, { status: 403, headers: problemHeaders }))
    .mockResolvedValueOnce(Response.json(notFound, { status: 404, headers: problemHeaders }))
  const notebooks = new FetchNotebooksClient({ baseUrl, fetch })
  const entries = new FetchEntriesClient({ baseUrl, fetch })

  await expect(notebooks.getDefault()).resolves.toStrictEqual({ kind: "Unauthorized", status: 401, body: unauthorized })
  await expect(entries.list({ notebookId })).resolves.toStrictEqual({ kind: "Forbidden", status: 403, body: forbidden })
  await expect(entries.read({ notebookId, entryId: entry.id })).resolves.toStrictEqual({
    kind: "NotFound",
    status: 404,
    body: notFound,
  })
})

test("a declared API error puts the query in an error state", async () => {
  const problem = {
    title: "Unprocessable Content",
    status: 422,
    detail: "An entry needs a title or a body.",
  } satisfies Problem
  const fetch = vi
    .fn<typeof window.fetch>()
    .mockResolvedValueOnce(Response.json(problem, { status: 422, headers: problemHeaders }))
  const api = new FetchEntriesClient({ baseUrl, fetch })
  const client = new QueryClient()
  const queryKey = ["createEntry"]
  const response = api.create({ notebookId, body: { body: "" } })

  await expect(response).resolves.toStrictEqual({ kind: "UnprocessableContent", status: 422, body: problem })
  await expect(
    client.fetchQuery({ queryKey, queryFn: async () => requireSuccessfulResponse(await response), retry: false }),
  ).rejects.toThrow("API request failed with status 422")
  expect(client.getQueryState(queryKey)?.status).toBe("error")
})
