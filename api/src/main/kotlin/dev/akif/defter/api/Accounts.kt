package dev.akif.defter.api

import dev.akif.tapik.*
import dev.akif.tapik.format.kotlinx.jsonBody
import kotlinx.serialization.Serializable

/** The handler refines these fields after the application checks the request origin. */
@Serializable
class RegistrationRequest(val email: String, val username: String, val password: String)

/** Accounts that can sign in to Defter. */
object Accounts : Api() {
    internal val base = root / "api" / "v1" / "accounts"

    val register by post(base)
        .summary("Register an account")
        .description("Creates a password account and starts a browser session.")
        .tag("Accounts")
        .input(jsonBody<RegistrationRequest>(), description = "The email address, username, and password.")
        .output((Status.NoContent with noBody).description("The account was created and the browser is signed in."))
        .output((Status.BadRequest with problemBody).description("The request origin or body is invalid."))
        .output(
            (Status.Conflict with problemBody)
                .description("The field is already in use. The problem names either email or username.")
        )
        .output((Status.UnprocessableContent with problemBody).description("The registration details are invalid."))
        .output(internalError)
}
