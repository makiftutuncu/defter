import { expect, test } from "vitest"
import en from "../../shared/translations/en.json"
import tr from "../../shared/translations/tr.json"
import { initLanguage } from "./i18n"

test("provides the same messages in both languages", () => {
  expect(Object.keys(tr).sort()).toEqual(Object.keys(en).sort())
})

test("uses the first supported language, falling back to English", async () => {
  await initLanguage(["nl-NL", "tr-TR", "en-US"])
  expect(document.documentElement.lang).toBe("tr")
  await initLanguage(["en-GB", "tr-TR"])
  expect(document.documentElement.lang).toBe("en")
  await initLanguage(["de"])
  expect(document.documentElement.lang).toBe("en")
})
