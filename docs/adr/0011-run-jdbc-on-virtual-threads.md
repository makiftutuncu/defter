# 0011. Run JDBC transactions on virtual threads

**Status** Accepted

## Context

[Ktor](0010-use-ktor-with-tapik.md) handlers can suspend, but
[JDBC](0008-use-explicit-queries-for-persistence.md) calls block the
calling thread. Database waits should not occupy HTTP engine threads.

## Decision

Use Kotlin coroutines for request handling. At the database boundary, switch
to a dispatcher backed by a Java virtual-thread-per-task executor. Run the
whole blocking Exposed transaction there.

Use one HikariCP connection pool per backend instance. Set the database
connection limit on the pool, independently of the number of virtual threads.

## Consequences

Create the dispatcher and pool at startup and close both at shutdown.
Keep network calls and unrelated work outside transactions. Verify that
JDBC work runs on a virtual thread and respects the connection limit.
