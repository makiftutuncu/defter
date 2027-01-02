package dev.akif.defter.backend

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import java.net.URI
import java.net.URISyntaxException

@Serializable
data class DefterConfiguration(val database: Database, val sessions: Sessions) {
    @Serializable
    data class Database(val jdbcUrl: String, val username: String, val password: String, val maximumPoolSize: Int) {
        init {
            val parameters = jdbcUrl.substringAfter('?', "").split('&')
            require(
                jdbcUrl.startsWith("jdbc:postgresql:") &&
                    parameters.none { it.substringBefore('=') in setOf("user", "password") } &&
                    username.isNotBlank() &&
                    password.isNotBlank() &&
                    maximumPoolSize > 0
            ) {
                "Invalid database configuration."
            }
        }

        override fun toString(): String =
            "Database(maximumPoolSize=$maximumPoolSize)"
    }

    @Serializable
    data class Sessions(val browserOrigin: String, val idleSeconds: Long, val cookieName: String) {
        @Transient
        private val normalizedBrowserOrigin = normalizeBrowserOrigin(browserOrigin)

        @Transient
        val secure: Boolean = normalizedBrowserOrigin?.startsWith("https://") == true

        init {
            require(
                normalizedBrowserOrigin != null &&
                    idleSeconds in 1..Int.MAX_VALUE.toLong() &&
                    isValidCookieName(cookieName, secure)
            ) { "Invalid session configuration." }
        }

        fun matchesBrowserOrigin(origin: String?): Boolean =
            origin != null && origin == normalizedBrowserOrigin

        companion object {
            private val cookieNameFormat = Regex("[!#$%&'*+.^_`|~0-9A-Za-z-]+")

            private fun normalizeBrowserOrigin(browserOrigin: String): String? {
                val uri = try {
                    URI(browserOrigin)
                } catch (_: URISyntaxException) {
                    return null
                }
                val host = uri.host ?: return null
                val defaultPort = when (uri.scheme) {
                    "https" -> 443
                    "http" if host in setOf("localhost", "127.0.0.1", "[::1]") -> 80
                    else -> return null
                }
                val port = when (uri.port) {
                    -1 -> ""
                    in 1..65535 -> ":${uri.port}"
                    else -> return null
                }
                if (browserOrigin != "${uri.scheme}://$host$port") return null
                return if (uri.port == defaultPort) "${uri.scheme}://$host" else browserOrigin
            }

            private fun isValidCookieName(name: String, secure: Boolean): Boolean {
                if (!cookieNameFormat.matches(name) || name.startsWith('$') ||
                    name.startsWith("__Host-", ignoreCase = true)
                ) {
                    return false
                }
                return secure ||
                    (!name.startsWith("__Secure-", ignoreCase = true) && !name.startsWith("__Http-", ignoreCase = true))
            }
        }
    }
}
