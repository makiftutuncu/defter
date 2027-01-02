# Backend

Use generated Ktor routes. Wire dependencies at startup. Map API types
to domain models at the boundary. Test routes with `testApplication`.

Keep API, domain, and storage models separate. Handlers parse and map API
types, then call services with domain values. Services orchestrate operations.
Stores own SQL and row mapping. Require Kotlin transaction context parameters
on SQL helpers.

Validate incoming values at the boundary. Normalize identifiers according to
their domain rules. Preserve passwords and plain-text content. Pass values as
parameters to SQL and escape text for its output context.

Use [Kotlin Logging](../docs/adr/0020-log-backend-startup-and-use-java-nio.md)
for application logs. Keep credentials and notebook content out of logs.

Run `./gradlew :backend:test` from the root.
