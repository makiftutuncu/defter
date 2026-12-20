import i18n from "i18next"
import { initReactI18next } from "react-i18next"
import en from "../../shared/translations/en.json"
import tr from "../../shared/translations/tr.json"

const resources = { en: { translation: en }, tr: { translation: tr } }

export async function initLanguage(preferences: readonly string[]) {
  const language =
    preferences
      .map((locale) => locale.split("-")[0]?.toLowerCase())
      .find((code) => code && Object.hasOwn(resources, code)) ?? "en"
  await i18n.use(initReactI18next).init({
    resources,
    lng: language,
    fallbackLng: "en",
    interpolation: { escapeValue: false },
  })
  document.documentElement.lang = language
}
