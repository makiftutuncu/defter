package dev.akif.defter.domain

import dev.akif.tapik.valuetypes.ValueType
import kotlin.jvm.JvmInline
import kotlin.uuid.Uuid

@JvmInline
value class EntryId private constructor(override val get: Uuid) : ValueType<Uuid, EntryId> {
    companion object : UuidV7SmartConstructor<EntryId>(::EntryId)
}
