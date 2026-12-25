package dev.akif.defter.domain

import dev.akif.tapik.valuetypes.SmartConstructor
import dev.akif.tapik.valuetypes.ValueType
import kotlin.jvm.JvmInline
import kotlin.uuid.Uuid

@JvmInline
value class NotebookId private constructor(override val get: Uuid) : ValueType<Uuid, NotebookId> {
    companion object : SmartConstructor<Uuid, NotebookId>(
        constructor = ::NotebookId,
        validation = Uuid::uuidV7ValidationError
    ) {
        fun random(): NotebookId = NotebookId(Uuid.generateV7())
    }
}
