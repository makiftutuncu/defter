package dev.akif.defter.domain

internal actual fun normalizeNfc(value: String): String =
    value.asDynamic().normalize("NFC")
