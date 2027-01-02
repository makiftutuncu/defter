# 0025. Store web sessions in PostgreSQL

**Status** Accepted for 0.1.0

## Context

The [first account flow](https://github.com/makiftutuncu/defter/issues/32)
needs a session for access to a user's notebook. Signing out must end that
session, including requests that still carry its old cookie.
This issue covers the PostgreSQL foundations for sessions. Notebook and note
persistence belongs to [issue 41](https://github.com/makiftutuncu/defter/issues/41).

## Decision

Send the browser a random opaque session token in an `HttpOnly` cookie.
Store only its digest in PostgreSQL. Create a session and a persistent cookie
after successful sign-in or registration. By default, a session lasts seven
days from its last valid activity. Authenticated application requests count
as activity.
Refresh timers and background polling do not. Activity can extend the session
indefinitely. Closing and reopening the browser does not end a valid session.

Use one authoritative `expires_at` in PostgreSQL. On creation and renewal,
set the deadline using the backend clock plus the configured idle duration. A
session is valid strictly before `expires_at`. On valid activity, extend it
atomically and preserve the later deadline. Renewal requires an active row.
Reset the cookie's `Max-Age` to the same duration on qualifying activity.
PostgreSQL enforces the exact deadline even if cookie responses arrive out of
order. Look up the digest on each protected request. Return 401 for a missing,
expired, or revoked session. On sign-out, delete the current record and expire
the same cookie. A delayed renewal cannot recreate the revoked record or
authorize later requests. Return 500 for an unexpected session error and keep
the cookie so the browser can retry.

Store a unique token digest, an account ID foreign key, `created_at`, and
`expires_at`. No separate activity timestamp is needed. Use a versioned Flyway
migration for session storage, as described in [ADR 0012](0012-use-postgresql-and-flyway.md).

Add a request-local element to Ktor's existing coroutine context around the
request pipeline. Generated suspending handlers read the verified account ID
through a narrow backend accessor and pass it explicitly to services. Keep the
verified account ID separate from IDs in request payloads.

Use a host-only `HttpOnly` cookie with `SameSite=Lax`, scoped to the versioned
API. Ktor reads the database and session settings from YAML. Validate both
before starting backend components. The bundled YAML matches the loopback
Compose configuration and sets the cookie name to `defter-session`. Set
`Secure` over HTTPS. Local loopback development is the exception.

Check the browser origin across the application before routing or reading
the request body. Allow `GET`, `HEAD`, and `OPTIONS` without this check.
Every other method requires exactly one `Origin` header matching the configured
browser origin. Ignore `Referer`, `Host`, and forwarded headers for this check.
Reject failed origin checks with a `400 Bad Request` Problem Details response
and `Cache-Control: no-store`. Use `403 Forbidden` for permission failures.

The Vite proxy keeps the web app and API on the same origin in development.
CSRF protection checks incoming requests. Leave CORS disabled so other
origins cannot read API responses in the browser.

Ktor handles `Cookie` and `Set-Cookie` outside the generated Fetch contract. Set
`Cache-Control: no-store` on session routes. A route with a response body
handles its own response negotiation before changing the session.

## Consequences

The backend requires valid configuration and a PostgreSQL connection. Apply
migrations before opening its HTTP listener. Plan tests for the expiry boundary,
renewal, browser reopening, and backend restarts before and after sign-out.
Test concurrent renewal and sign-out, cookie settings, and origin validation
on account and session routes. Verify that protected calls enforce account ownership.

A temporary test with Tapik 0.10.0 and Ktor 3.6.2 verified the context bridge
with overlapping requests, a dispatcher switch, and isolated cookies.
