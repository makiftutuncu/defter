package dev.akif.defter.api

import dev.akif.tapik.*
import dev.akif.tapik.format.kotlinx.jsonBody
import kotlinx.serialization.Serializable

@Serializable
data class AppInfoResponse(val name: String, val version: String)

object Info : Api() {
    val get by get(root / "api" / "info")
        .summary("Get app information")
        .description("Returns the name and build version of the running Defter application.")
        .tag("Info")
        .output((Status.Ok with jsonBody<AppInfoResponse>()).description("Application name and build version."))
}
