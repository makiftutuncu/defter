# 0010. Use Ktor with Tapik

**Status** Accepted

## Context

Defter needs coroutine support in HTTP handlers. The team also wants to
exercise Tapik in a real app without repeating endpoint definitions.

## Decision

Run Ktor on the JVM with Netty. Generate the server adapter from the
[Tapik contract](0006-keep-tapik-contracts-separate.md). Keep HTTP details
in the adapter and expose suspending handlers to the application. Choose
the engine at application startup so generated routes stay independent of it.

Use `kotlinx.serialization` for JSON request and response bodies. Keep
serialization annotations on API models and out of the shared domain.

## Consequences

Build and test Ktor server support in Tapik first. Then verify it in Defter
while the Tapik release proceeds. Plan Ktor client support next. The web
app continues to use the TypeScript client.

Keep Ktor routing and request types out of the domain. Test the generated
routes against the same examples as the API contract.
