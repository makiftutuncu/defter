import { QueryClient, QueryClientProvider } from "@tanstack/react-query"
import { afterEach, expect, test, vi } from "vitest"
import { render } from "vitest-browser-react"
import { About } from "./About"
import { initLanguage } from "./i18n"

afterEach(() => vi.restoreAllMocks())

async function renderAbout(language = "en") {
  await initLanguage([language])
  return render(
    <QueryClientProvider client={new QueryClient()}>
      <About />
    </QueryClientProvider>,
  )
}

test("shows the name and version returned by the API", async () => {
  const request = vi
    .spyOn(window, "fetch")
    .mockResolvedValueOnce(Response.json({ name: "Defter Preview", version: "2.3.4" }))
  const screen = await renderAbout()
  await expect.element(screen.getByRole("heading", { name: "Defter Preview" })).toBeVisible()
  await expect.element(screen.getByText("Version 2.3.4")).toBeVisible()
  expect(request).toHaveBeenCalledWith(`${location.origin}/api/v1/info`, expect.objectContaining({ method: "GET" }))
})

test("retries a failed request and shows the new version", async () => {
  vi.spyOn(window, "fetch")
    .mockResolvedValueOnce(new Response(null, { status: 503 }))
    .mockResolvedValueOnce(Response.json({ name: "Defter", version: "0.1.0" }))
  const screen = await renderAbout()
  await expect.element(screen.getByRole("alert")).toHaveTextContent("Couldn’t load app details.")
  await screen.getByRole("button", { name: "Try again" }).click()
  await expect.element(screen.getByText("Version 0.1.0")).toBeVisible()
  await expect.element(screen.getByRole("alert")).not.toBeInTheDocument()
})

test("reports loading in Turkish before the version arrives", async () => {
  const response = Promise.withResolvers<Response>()
  vi.spyOn(window, "fetch").mockReturnValueOnce(response.promise)
  const screen = await renderAbout("tr-TR")
  await expect.element(screen.getByRole("status")).toHaveTextContent("Uygulama bilgileri yükleniyor…")
  response.resolve(Response.json({ name: "Defter", version: "3.2.1" }))
  await expect.element(screen.getByText("Sürüm 3.2.1")).toBeVisible()
})
