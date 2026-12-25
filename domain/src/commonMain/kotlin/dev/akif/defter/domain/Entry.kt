package dev.akif.defter.domain

import dev.akif.tapik.valuetypes.DecodeError
import dev.akif.tapik.valuetypes.DecodeResult
import dev.akif.tapik.valuetypes.RefinementException
import kotlin.time.Instant

@ConsistentCopyVisibility
data class Entry private constructor(val id: EntryId, val title: String?, val body: String, val updatedAt: Instant) {
    companion object {
        fun of(id: EntryId, title: String?, body: String, updatedAt: Instant): DecodeResult<Entry> {
            val normalizedTitle = title?.takeIf(String::isNotEmpty)
            if (normalizedTitle == null && body.isEmpty()) {
                return DecodeResult.Failure(DecodeError("An entry needs a title or a body."))
            }
            return DecodeResult.Success(Entry(id, normalizedTitle, body, updatedAt))
        }

        fun orNull(id: EntryId, title: String?, body: String, updatedAt: Instant): Entry? =
            when (val result = of(id, title, body, updatedAt)) {
                is DecodeResult.Failure -> null
                is DecodeResult.Success -> result.value
            }

        fun orThrow(id: EntryId, title: String?, body: String, updatedAt: Instant): Entry =
            when (val result = of(id, title, body, updatedAt)) {
                is DecodeResult.Failure -> throw RefinementException(result.errors)
                is DecodeResult.Success -> result.value
            }
    }
}
