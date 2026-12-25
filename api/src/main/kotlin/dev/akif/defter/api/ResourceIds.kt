package dev.akif.defter.api

import dev.akif.defter.domain.EntryId
import dev.akif.defter.domain.NotebookId
import dev.akif.tapik.common.format.refined
import dev.akif.tapik.format
import dev.akif.tapik.format.kotlinx.KotlinxSchemaRegistry
import dev.akif.tapik.format.kotlinx.ValueTypeSerializer
import kotlinx.serialization.serializer
import kotlin.uuid.Uuid

internal object EntryIdSerializer : ValueTypeSerializer<Uuid, EntryId>(serializer<Uuid>(), EntryId)

internal object NotebookIdSerializer : ValueTypeSerializer<Uuid, NotebookId>(serializer<Uuid>(), NotebookId)

private val uuidFormat = format.string.transform(
    decode = { requireNotNull(Uuid.parseHexDashOrNull(it)) { "Expected a UUID." } },
    encode = Uuid::toHexDashString
).copy(schema = format.uuid.schema)

internal val entryIdFormat = uuidFormat.refined(EntryId)

internal val resourceIdSchemas = KotlinxSchemaRegistry.Default.withSchema<Uuid>(uuidFormat.schema)
