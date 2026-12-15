# 0008. Use the Exposed SQL DSL with JDBC

**Status** Accepted

## Context

The [backend](0003-start-with-backend-storage.md) stores account and notebook
data. The team wants direct control over queries and how stored data maps to
the [Kotlin domain models](0005-share-domain-models-with-kmp.md).

## Decision

Use the Exposed SQL DSL with JDBC in the Kotlin backend. Define tables and
map query results to domain values explicitly. Keep the shared domain free
of persistence dependencies. Do not use Exposed DAO, JPA, or Hibernate.

## Consequences

The backend owns the queries, mappings, and transaction boundaries. Test
them against the chosen database, including account isolation and
[soft deletion](0004-retain-deleted-entries.md).

JDBC calls block the calling thread. Run transactions on
[virtual threads](0011-run-jdbc-on-virtual-threads.md).
[ADR 0012](0012-use-postgresql-and-flyway.md) covers the database and migrations.
