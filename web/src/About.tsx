import { useQuery } from "@tanstack/react-query"
import { useTranslation } from "react-i18next"
import { requireSuccessfulResponse } from "./apiResponse"
import { FetchInfoClient } from "./generated/api"
import { AppInfo } from "./generated/domain"

const client = new FetchInfoClient({ baseUrl: location.origin })

const getAppInfo = async (signal: AbortSignal) => {
  const { body } = requireSuccessfulResponse(await client.get({ signal }))
  return new AppInfo(body.name, body.version)
}

export const About = () => {
  const { t } = useTranslation()
  const info = useQuery({
    queryKey: ["appInfo"],
    queryFn: ({ signal }) => getAppInfo(signal),
    retry: false,
  })

  return (
    <main className="grid min-h-dvh place-items-center px-6 py-10 text-center text-ink">
      <div className="flex flex-col items-center gap-6">
        <img src="/notebook.svg" width="160" height="160" className="w-36 -rotate-6 sm:w-44" alt="" />
        {info.isPending ? (
          <p role="status">{t("loading")}</p>
        ) : info.isError ? (
          <>
            <p role="alert">{t("error")}</p>
            <button
              type="button"
              onClick={() => info.refetch()}
              className="cursor-pointer rounded-xl bg-ink px-6 py-3 font-medium text-paper hover:opacity-90 focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-ink"
            >
              {t("retry")}
            </button>
          </>
        ) : (
          <>
            <h1 className="font-serif text-6xl font-semibold tracking-tight sm:text-7xl">{info.data.name}</h1>
            <p className="version text-sm font-medium tracking-wide text-muted" role="status">
              {t("version", { version: info.data.version })}
            </p>
          </>
        )}
      </div>
    </main>
  )
}
