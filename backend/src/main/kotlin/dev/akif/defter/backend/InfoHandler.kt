package dev.akif.defter.backend

import dev.akif.defter.api.AppInfoResponse
import dev.akif.defter.backend.generated.info.GetResponse
import dev.akif.defter.backend.generated.info.InfoServer
import dev.akif.defter.domain.AppInfo

internal class InfoHandler(private val info: AppInfo) : InfoServer {
    override suspend fun get(): GetResponse =
        GetResponse.Ok(AppInfoResponse(info.name, info.version))
}
