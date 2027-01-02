package dev.akif.defter.domain

import dev.akif.tapik.outcome.OutcomeError
import dev.akif.tapik.valuetypes.SmartConstructor
import dev.akif.tapik.valuetypes.ValueType
import kotlin.io.encoding.Base64
import kotlin.jvm.JvmInline

@JvmInline
value class PasswordHash private constructor(override val get: String) : ValueType<String, PasswordHash> {
    private val decoded: Pair<ByteArray, ByteArray> get() = requireNotNull(decodeHash(get))

    val salt: ByteArray get() = decoded.first

    val hash: ByteArray get() = decoded.second

    override fun toString(): String =
        "PasswordHash(***)"

    companion object : SmartConstructor<String, PasswordHash>(
        constructor = ::PasswordHash,
        validation = { if (decodeHash(it) == null) OutcomeError("Invalid password hash.") else null }
    ) {
        const val MEMORY_KIB = 19 * 1024
        const val ITERATIONS = 2
        const val PARALLELISM = 1
        const val SALT_BYTES = 16
        const val HASH_BYTES = 32

        fun orThrow(salt: ByteArray, hash: ByteArray): PasswordHash =
            orThrow($$"$$PREFIX$${base64.encode(salt)}$$${base64.encode(hash)}")
    }
}

private const val PREFIX =
    $$"$argon2id$v=19$m=$${PasswordHash.MEMORY_KIB},t=$${PasswordHash.ITERATIONS},p=$${PasswordHash.PARALLELISM}$"
private val base64 = Base64.withPadding(Base64.PaddingOption.ABSENT)
private val encodedHash = Regex(Regex.escape(PREFIX) + "([A-Za-z0-9+/]{22})[$]([A-Za-z0-9+/]{43})")

private fun decodeHash(value: String): Pair<ByteArray, ByteArray>? {
    val match = encodedHash.matchEntire(value) ?: return null
    val (saltText, hashText) = match.destructured
    return try {
        base64.decode(saltText) to base64.decode(hashText)
    } catch (_: IllegalArgumentException) {
        null
    }
}
