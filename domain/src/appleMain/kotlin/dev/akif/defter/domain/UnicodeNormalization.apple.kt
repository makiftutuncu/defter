package dev.akif.defter.domain

import kotlinx.cinterop.BetaInteropApi
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.precomposedStringWithCanonicalMapping

@OptIn(BetaInteropApi::class)
internal actual fun normalizeNfc(value: String): String =
    NSString.create(string = value).precomposedStringWithCanonicalMapping
