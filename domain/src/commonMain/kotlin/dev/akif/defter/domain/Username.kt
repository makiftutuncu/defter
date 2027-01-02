@file:OptIn(ExperimentalUnicodeApi::class)

package dev.akif.defter.domain

import dev.akif.tapik.outcome.OutcomeError
import dev.akif.tapik.valuetypes.SmartConstructor
import dev.akif.tapik.valuetypes.ValueType
import kotlin.jvm.JvmInline
import kotlin.text.unicode.*

@JvmInline
value class Username private constructor(override val get: String) : ValueType<String, Username> {
    companion object : SmartConstructor<String, Username>(
        constructor = { Username(canonicalUsername(it)) },
        validation = validate@{ value ->
            if (value.asCodePointSequence().any { it.category == CharCategory.SURROGATE }) {
                return@validate OutcomeError("Username must be valid Unicode.")
            }
            val normalized = normalizeNfc(value)
            if (normalized.codePointCount() !in 1..Username.MAX_LENGTH) {
                return@validate OutcomeError("Username must have 1–${Username.MAX_LENGTH} characters.")
            }
            if (normalized.asCodePointSequence().any { !it.isLetterOrDigit() && it.code !in usernamePunctuation }) {
                OutcomeError("Username may contain letters, decimal digits, dots, underscores, and hyphens.")
            } else {
                null
            }
        }
    ) {
        const val MAX_LENGTH = 32
    }
}

private val usernamePunctuation = setOf('.'.code, '_'.code, '-'.code)

private fun canonicalUsername(value: String): String =
    buildString {
        normalizeNfc(value).forEachCodePoint { appendCodePoint(it.uppercaseCodePoint().lowercaseCodePoint()) }
    }
