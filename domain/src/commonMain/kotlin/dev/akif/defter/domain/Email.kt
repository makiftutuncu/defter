package dev.akif.defter.domain

import dev.akif.tapik.outcome.OutcomeError
import dev.akif.tapik.valuetypes.SmartConstructor
import dev.akif.tapik.valuetypes.ValueType
import kotlin.jvm.JvmInline

@JvmInline
value class Email private constructor(override val get: String) : ValueType<String, Email> {
    companion object : SmartConstructor<String, Email>(
        constructor = { Email(it.trim().lowercase()) },
        validation = validate@{ value ->
            val email = value.trim()
            if (email.length > 254) return@validate OutcomeError("Email must have at most 254 characters.")
            val localPart = email.substringBefore('@')
            val domainLabels = email.substringAfter('@', "").split('.')
            if (!localPartFormat.matches(localPart) ||
                localPart.startsWith('.') || localPart.endsWith('.') || ".." in localPart ||
                domainLabels.size < 2 || !domainLabels.all(domainLabelFormat::matches)
            ) {
                OutcomeError("Expected an email address.")
            } else {
                null
            }
        }
    )
}

private val localPartFormat = Regex("[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]{1,64}")
private val domainLabelFormat = Regex("[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?")
