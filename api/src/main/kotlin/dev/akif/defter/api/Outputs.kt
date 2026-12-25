package dev.akif.defter.api

import dev.akif.tapik.Status
import dev.akif.tapik.with

internal val authenticationRequired = (Status.Unauthorized with problemBody)
    .description("A signed-in account is required.")
