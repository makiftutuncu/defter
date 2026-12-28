package dev.akif.defter.domain

import dev.akif.tapik.outcome.OutcomeError
import dev.akif.tapik.valuetypes.SmartConstructor
import dev.akif.tapik.valuetypes.ValueType
import kotlin.uuid.Uuid

/** Smart constructor for value types that wrap a UUIDv7. */
abstract class UuidV7SmartConstructor<out Self : ValueType<Uuid, Self>>(private val constructor: (Uuid) -> Self) :
    SmartConstructor<Uuid, Self>(
        constructor = constructor,
        validation = { uuid ->
            uuid.toLongs { mostSignificantBits, leastSignificantBits ->
                val version = (mostSignificantBits ushr 12) and 0xFL
                val variant = leastSignificantBits ushr 62
                if (version == 7L && variant == 0b10L) null else OutcomeError("Expected an IETF UUIDv7.")
            }
        }
    ) {
    fun random(): Self =
        constructor(Uuid.generateV7())
}
