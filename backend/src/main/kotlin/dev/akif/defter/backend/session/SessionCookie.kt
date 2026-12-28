package dev.akif.defter.backend.session

import io.ktor.http.HttpHeaders
import io.ktor.http.parseClientCookies
import io.ktor.server.application.ApplicationCall
import io.ktor.util.date.GMTDate

internal class SessionCookie(private val name: String, private val secure: Boolean, private val idleSeconds: Long) {
    fun tokens(call: ApplicationCall): List<String> =
        call.request.headers.getAll(HttpHeaders.Cookie).orEmpty()
            .flatMap { parseClientCookies(it) }
            .mapNotNull { (cookieName, value) -> value.takeIf { cookieName == name } }

    fun write(call: ApplicationCall, token: String?) {
        call.response.cookies.append(
            name = name,
            value = token.orEmpty(),
            maxAge = if (token == null) 0 else idleSeconds,
            expires = if (token == null) GMTDate.START else null,
            path = "/api/v1",
            secure = secure,
            httpOnly = true,
            extensions = mapOf("SameSite" to "Lax")
        )
    }
}
