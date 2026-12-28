package dev.akif.defter.backend.session

import dev.akif.defter.api.Problem
import dev.akif.defter.backend.generated.sessions.DeleteCurrentResponse
import dev.akif.defter.backend.generated.sessions.GetCurrentResponse
import dev.akif.defter.backend.generated.sessions.SessionsServer

internal object SessionHandler : SessionsServer {
    override suspend fun getCurrent(): GetCurrentResponse =
        when (currentSessionRequest().findAccount()) {
            is SessionLookup.Active -> GetCurrentResponse.NoContent
            SessionLookup.Inactive -> GetCurrentResponse.Unauthorized(Problem("Unauthorized", 401))
            SessionLookup.Error -> GetCurrentResponse.InternalServerError(Problem("Internal Server Error", 500))
        }

    override suspend fun deleteCurrent(): DeleteCurrentResponse =
        when (currentSessionRequest().signOut()) {
            SignOutResult.SIGNED_OUT -> DeleteCurrentResponse.NoContent

            SignOutResult.DUPLICATE_COOKIES -> DeleteCurrentResponse.BadRequest(Problem("Bad Request", 400))

            SignOutResult.FORBIDDEN -> DeleteCurrentResponse.Forbidden(Problem("Forbidden", 403))

            SignOutResult.ERROR -> DeleteCurrentResponse.InternalServerError(
                Problem("Internal Server Error", 500)
            )
        }
}
