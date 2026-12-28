package dev.akif.defter.backend.session

import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.io.encoding.Base64

internal object SessionToken {
    private val random = SecureRandom()
    private val base64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
    private val format = Regex("[A-Za-z0-9_-]{43}")

    fun generate(): String =
        base64.encode(ByteArray(32).also(random::nextBytes))

    fun isValid(token: String): Boolean =
        format.matches(token)

    fun digest(token: String): String =
        MessageDigest.getInstance("SHA-256").digest(token.encodeToByteArray()).toHexString()
}
