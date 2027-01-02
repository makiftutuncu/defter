package dev.akif.defter.backend.session

import dev.akif.defter.api.Problem
import dev.akif.defter.backend.generated.sessions.DeleteCurrentResponse
import dev.akif.defter.backend.generated.sessions.GetCurrentResponse
import dev.akif.defter.backend.generated.sessions.SessionsServer

internal class SessionHandler(private val service: SessionService) : SessionsServer {
    override suspend fun getCurrent(): GetCurrentResponse {
        val token = currentSessionRequest().sessionTokens().singleOrNull()
        val session = if (token == null) SessionLookup.Inactive else service.authenticate(token)
        return when (session) {
            is SessionLookup.Active -> GetCurrentResponse.NoContent
            SessionLookup.Inactive -> GetCurrentResponse.Unauthorized(Problem("Unauthorized", 401))
            SessionLookup.Error -> GetCurrentResponse.InternalServerError(Problem("Internal Server Error", 500))
        }
    }

    override suspend fun deleteCurrent(): DeleteCurrentResponse {
        val request = currentSessionRequest()
        val tokens = request.sessionTokens()
        if (tokens.size > 1) return DeleteCurrentResponse.BadRequest(Problem("Bad Request", 400))
        val token = tokens.singleOrNull()
        if (token != null && !service.revoke(token)) {
            return DeleteCurrentResponse.InternalServerError(Problem("Internal Server Error", 500))
        }
        request.writeSessionCookie(null)
        return DeleteCurrentResponse.NoContent
    }
}
