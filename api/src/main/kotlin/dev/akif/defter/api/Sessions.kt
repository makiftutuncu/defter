package dev.akif.defter.api

import dev.akif.tapik.*

/** The current browser session. The browser manages its session cookie. */
object Sessions : Api() {
    internal val base = root / "api" / "v1" / "sessions"
    private val current = base / "current"

    val getCurrent by get(current)
        .summary("Check the current session")
        .description("Checks whether the current browser session is valid without extending its lifetime.")
        .tag("Sessions")
        .output((Status.NoContent with noBody).description("The session is valid. There is no response body."))
        .output(authenticationRequired)
        .output(internalError)

    val deleteCurrent by delete(current)
        .summary("Sign out")
        .description("Ends the current browser session and clears its cookie, even if the session has already ended.")
        .tag("Sessions")
        .output((Status.NoContent with noBody).description("The browser is signed out. There is no response body."))
        .output((Status.BadRequest with problemBody).description("The request contains multiple session cookies."))
        .output((Status.Forbidden with problemBody).description("The request did not come from the trusted origin."))
        .output(internalError)
}
