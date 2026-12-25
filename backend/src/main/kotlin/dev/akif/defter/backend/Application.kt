package dev.akif.defter.backend

import dev.akif.defter.api.AppInfoResponse
import dev.akif.defter.backend.generated.info.GetResponse
import dev.akif.defter.backend.generated.info.InfoServer
import dev.akif.defter.backend.generated.info.infoRoutes
import dev.akif.defter.domain.AppInfo
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.server.application.Application
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.routing.routing

private val logger = KotlinLogging.logger {}

fun main() {
    embeddedServer(Netty, host = "127.0.0.1", port = 8080, module = Application::module).start(wait = true)
}

fun Application.module() {
    val version = checkNotNull(InfoHandler::class.java.getResource("/defter-version.txt")).readText().trim()
    val info = AppInfo(name = "Defter", version = version)
    logger.info { "Starting ${info.name} ${info.version}" }
    routing {
        install(ProblemResponses)
        infoRoutes(InfoHandler(info))
    }
}

private class InfoHandler(private val info: AppInfo) : InfoServer {
    override suspend fun get(): GetResponse = GetResponse.Ok(AppInfoResponse(info.name, info.version))
}
