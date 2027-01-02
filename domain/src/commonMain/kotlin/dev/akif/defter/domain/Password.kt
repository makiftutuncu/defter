@file:OptIn(ExperimentalUnicodeApi::class)

package dev.akif.defter.domain

import dev.akif.tapik.outcome.OutcomeError
import dev.akif.tapik.valuetypes.SmartConstructor
import dev.akif.tapik.valuetypes.ValueType
import kotlin.jvm.JvmInline
import kotlin.text.unicode.*

@JvmInline
value class Password private constructor(override val get: String) : ValueType<String, Password> {
    override fun toString(): String =
        "Password(***)"

    companion object : SmartConstructor<String, Password>(
        constructor = ::Password,
        validation = validate@{ value ->
            if (value.codePointCount() !in 8..128) {
                return@validate OutcomeError("Password must have 8–128 characters.")
            }

            val characterTypes = mutableSetOf<PasswordCharacterType>()
            for (codePoint in value.asCodePointSequence()) {
                val category = codePoint.category
                if (category == CharCategory.SURROGATE) {
                    return@validate OutcomeError("Password must be valid Unicode.")
                }
                passwordCharacterType(category)?.let(characterTypes::add)
            }
            if (characterTypes.size < 2) OutcomeError("Password needs at least two character types.") else null
        }
    )
}

private fun passwordCharacterType(category: CharCategory): PasswordCharacterType? =
    when (category) {
        CharCategory.UPPERCASE_LETTER,
        CharCategory.LOWERCASE_LETTER,
        CharCategory.TITLECASE_LETTER,
        CharCategory.MODIFIER_LETTER,
        CharCategory.OTHER_LETTER -> PasswordCharacterType.LETTER

        CharCategory.DECIMAL_DIGIT_NUMBER -> PasswordCharacterType.DIGIT

        CharCategory.CONNECTOR_PUNCTUATION,
        CharCategory.DASH_PUNCTUATION,
        CharCategory.START_PUNCTUATION,
        CharCategory.END_PUNCTUATION,
        CharCategory.INITIAL_QUOTE_PUNCTUATION,
        CharCategory.FINAL_QUOTE_PUNCTUATION,
        CharCategory.OTHER_PUNCTUATION,
        CharCategory.MATH_SYMBOL,
        CharCategory.CURRENCY_SYMBOL,
        CharCategory.MODIFIER_SYMBOL,
        CharCategory.OTHER_SYMBOL -> PasswordCharacterType.SPECIAL

        else -> null
    }

private enum class PasswordCharacterType { LETTER, DIGIT, SPECIAL }
