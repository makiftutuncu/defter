package dev.akif.defter.domain

import dev.akif.tapik.valuetypes.ValueType
import kotlin.jvm.JvmInline
import kotlin.uuid.Uuid

@JvmInline
value class NotebookId private constructor(override val get: Uuid) : ValueType<Uuid, NotebookId> {
    companion object : UuidV7SmartConstructor<NotebookId>(::NotebookId)
}
