# 0020. Log backend startup and use Java NIO

**Status** Accepted

## Context

The [Ktor backend](0010-use-ktor-with-tapik.md) started without an SLF4J
provider, so logs were lost. Netty also tried to load a native transport
on JDK 25. The first release needs only local HTTP.

## Decision

Write application logs with [Kotlin Logging](https://github.com/oshai/kotlin-logging).
Use SLF4J Simple as the only runtime provider for the backend and Ktor.
Log the app name and build version once at startup.

Run Netty with Java NIO. Set `io.netty.transport.noNative=true` before
Netty starts. Keep this setting local to the backend.

## Consequences

Both launchers write to the console without extra logging configuration
or JVM native access grants. Revisit native transport if measurements
show a need for it.
