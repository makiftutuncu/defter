package dev.akif.defter.backend.account

import dev.akif.defter.api.Problem
import dev.akif.defter.api.RegistrationRequest
import dev.akif.defter.backend.generated.accounts.AccountsServer
import dev.akif.defter.backend.generated.accounts.RegisterResponse
import dev.akif.defter.backend.session.currentSessionRequest
import dev.akif.defter.domain.Email
import dev.akif.defter.domain.Password
import dev.akif.defter.domain.Username
import kotlin.time.Clock

internal class AccountsHandler(private val service: AccountService, private val clock: Clock) : AccountsServer {
    override suspend fun register(body: RegistrationRequest): RegisterResponse {
        val email = Email.orNull(body.email)
        val username = Username.orNull(body.username)
        val password = Password.orNull(body.password)
        if (email == null || username == null || password == null) {
            return RegisterResponse.UnprocessableContent(Problem("Unprocessable Content", 422))
        }

        return when (val result = service.register(email, username, password, clock.now())) {
            is RegistrationResult.Created -> {
                currentSessionRequest().writeSessionCookie(result.value)
                RegisterResponse.NoContent
            }

            is RegistrationResult.Duplicate -> RegisterResponse.Conflict(
                Problem("Conflict", 409, field = result.field.toResponse())
            )

            RegistrationResult.Error -> RegisterResponse.InternalServerError(Problem("Internal Server Error", 500))
        }
    }
}

private fun AccountField.toResponse(): String =
    when (this) {
        AccountField.EMAIL -> "email"
        AccountField.USERNAME -> "username"
    }
