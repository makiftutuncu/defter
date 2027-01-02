package dev.akif.defter.backend.session

import io.ktor.http.HttpHeaders
import io.ktor.server.application.createRouteScopedPlugin
import io.ktor.server.response.header
import io.ktor.server.routing.RouteSelector
import io.ktor.server.routing.RouteSelectorEvaluation
import io.ktor.server.routing.RoutingResolveContext

internal val SessionCacheControl = createRouteScopedPlugin("SessionCacheControl") {
    onCall { call -> call.response.header(HttpHeaders.CacheControl, "no-store") }
}

internal object SessionResponseRoute : RouteSelector() {
    override suspend fun evaluate(context: RoutingResolveContext, segmentIndex: Int): RouteSelectorEvaluation =
        RouteSelectorEvaluation.Transparent
}
