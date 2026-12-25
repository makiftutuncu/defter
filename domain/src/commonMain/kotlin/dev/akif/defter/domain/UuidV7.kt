package dev.akif.defter.domain

import dev.akif.tapik.valuetypes.DecodeError
import kotlin.uuid.Uuid

internal fun Uuid.uuidV7ValidationError(): DecodeError? = toLongs { mostSignificantBits, leastSignificantBits ->
    val version = (mostSignificantBits ushr 12) and 0xFL
    val variant = leastSignificantBits ushr 62
    if (version == 7L && variant == 0b10L) null else DecodeError("Expected an IETF UUIDv7.")
}
