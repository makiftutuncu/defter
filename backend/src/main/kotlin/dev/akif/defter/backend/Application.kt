package dev.akif.defter.backend

import dev.akif.defter.backend.generated.info.infoRoutes
import dev.akif.defter.backend.generated.sessions.sessionsRoutes
import dev.akif.defter.backend.session.*
import dev.akif.defter.backend.storage.PostgresDatabase
import dev.akif.defter.backend.storage.PostgresSessionStore
import dev.akif.defter.domain.AppInfo
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.events.*
import io.ktor.server.application.*
import io.ktor.server.config.*
import io.ktor.server.routing.*
import kotlinx.coroutines.withContext
import java.time.Clock

private val logger = KotlinLogging.logger {}

fun Application.configureDefter() {
    val (database, sessions) = environment.config.config("defter").getAs<DefterConfiguration>()

    val clock = Clock.systemUTC()

    val version = checkNotNull(InfoHandler::class.java.getResource("/defter-version.txt")).readText().trim()
    val info = AppInfo(name = "Defter", version = version)

    val postgres = requireNotNull(PostgresDatabase.open(database)?.closeOnApplicationStopped(monitor)) {
        "PostgreSQL startup failed."
    }

    val sessionStore = PostgresSessionStore(postgres, sessions.idleSeconds, clock)
    val sessionService = SessionService(sessionStore)

    intercept(ApplicationCallPipeline.Plugins) {
        withContext(BrowserSessionRequest(call, sessionService, sessions)) {
            proceed()
        }
    }

    routing {
        install(ProblemResponses)
        infoRoutes(InfoHandler(info))
        createChild(SessionResponseRoute).apply {
            install(SessionCacheControl)
            sessionsRoutes(SessionHandler)
        }
    }

    logger.info { "Starting ${info.name} ${info.version}" }
}

private fun <T : AutoCloseable> T.closeOnApplicationStopped(monitor: Events): T {
    monitor.subscribe(ApplicationStopped) { this@closeOnApplicationStopped.close() }
    return this
}
