import { requireSuccessfulResponse } from "./apiResponse"
import { FetchInfoClient } from "./generated/api"
import { AppInfo } from "./generated/domain"

const client = new FetchInfoClient({ baseUrl: location.origin })

export const getAppInfo = async (signal: AbortSignal): Promise<AppInfo> => {
  const { body } = requireSuccessfulResponse(await client.get({ signal }))
  return new AppInfo(body.name, body.version)
}
