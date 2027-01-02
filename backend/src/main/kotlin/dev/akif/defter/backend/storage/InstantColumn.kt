package dev.akif.defter.backend.storage

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone
import java.time.ZoneOffset
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.time.toKotlinInstant

internal fun Table.instant(name: String): Column<Instant> =
    timestampWithTimeZone(name).transform(
        wrap = { it.toInstant().toKotlinInstant() },
        unwrap = { it.toJavaInstant().atOffset(ZoneOffset.UTC) }
    )
