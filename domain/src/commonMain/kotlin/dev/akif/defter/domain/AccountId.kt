package dev.akif.defter.domain

import dev.akif.tapik.valuetypes.ValueType
import kotlin.jvm.JvmInline
import kotlin.uuid.Uuid

@JvmInline
value class AccountId private constructor(override val get: Uuid) : ValueType<Uuid, AccountId> {
    companion object : UuidV7SmartConstructor<AccountId>(::AccountId)
}
