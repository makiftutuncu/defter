# Backend

Use generated Ktor routes. Wire dependencies at startup. Map API types
to domain models at the boundary. Test routes with `testApplication`.

Use [Kotlin Logging](../docs/adr/0020-log-backend-startup-and-use-java-nio.md)
for application logs. Keep credentials and notebook content out of logs.

Run `./gradlew :backend:test` from the root.
