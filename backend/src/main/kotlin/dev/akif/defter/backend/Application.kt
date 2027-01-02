package dev.akif.defter.backend

import dev.akif.defter.api.Problem
import dev.akif.defter.api.problemBody
import dev.akif.defter.backend.account.AccountService
import dev.akif.defter.backend.account.AccountsHandler
import dev.akif.defter.backend.generated.accounts.accountsRoutes
import dev.akif.defter.backend.generated.info.infoRoutes
import dev.akif.defter.backend.generated.sessions.sessionsRoutes
import dev.akif.defter.backend.session.*
import dev.akif.defter.backend.storage.PostgresAccountStore
import dev.akif.defter.backend.storage.PostgresDatabase
import dev.akif.defter.backend.storage.PostgresSessionStore
import dev.akif.defter.domain.AppInfo
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.events.*
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.*
import io.ktor.server.config.*
import io.ktor.server.plugins.csrf.CSRF
import io.ktor.server.response.header
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.*
import kotlinx.coroutines.withContext
import kotlin.time.Clock

private val logger = KotlinLogging.logger {}

fun Application.configureDefter() {
    val (database, sessions) = environment.config.config("defter").getAs<DefterConfiguration>()

    val clock = Clock.System

    val version = checkNotNull(InfoHandler::class.java.getResource("/defter-version.txt")).readText().trim()
    val info = AppInfo(name = "Defter", version = version)

    val postgres = requireNotNull(PostgresDatabase.open(database)?.closeOnApplicationStopped(monitor)) {
        "PostgreSQL startup failed."
    }

    val sessionStore = PostgresSessionStore(postgres, sessions.idleSeconds, clock)
    val sessionService = SessionService(sessionStore)
    val accountStore = PostgresAccountStore(postgres, sessions.idleSeconds, clock)
    val accountService = AccountService(accountStore)

    installCsrfProtection(sessions)
    intercept(ApplicationCallPipeline.Plugins) {
        withContext(BrowserSessionRequest(call, sessions)) {
            proceed()
        }
    }

    routing {
        install(ProblemResponses)
        infoRoutes(InfoHandler(info))
        createChild(SessionResponseRoute).apply {
            install(SessionCacheControl)
            accountsRoutes(AccountsHandler(accountService, clock))
            sessionsRoutes(SessionHandler(sessionService))
        }
    }

    logger.info { "Starting ${info.name} ${info.version}" }
}

internal fun Application.installCsrfProtection(sessions: DefterConfiguration.Sessions) {
    install(CSRF) {
        // Ktor's allowOrigin also accepts Referer. Require exactly one Origin header.
        checkHeader(HttpHeaders.Origin) {
            sessions.matchesBrowserOrigin(request.headers.getAll(HttpHeaders.Origin)?.singleOrNull())
        }
        onFailure {
            logger.warn { "Request rejected for an untrusted browser origin" }
            response.header(HttpHeaders.CacheControl, "no-store")
            val status = HttpStatusCode.BadRequest
            respondBytes(
                problemBody.format.encode(Problem(status.description, status.value)),
                ContentType.parse(problemBody.mediaType.value),
                status
            )
        }
    }

    // CSRF sends the failure response but leaves the rest of the application pipeline running.
    intercept(ApplicationCallPipeline.Plugins) {
        if (call.response.isCommitted) finish()
    }
}

private fun <T : AutoCloseable> T.closeOnApplicationStopped(monitor: Events): T {
    monitor.subscribe(ApplicationStopped) { this@closeOnApplicationStopped.close() }
    return this
}
