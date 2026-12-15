# 0012. Use PostgreSQL and Flyway

**Status** Accepted

## Context

The backend needs durable storage and a repeatable way to update existing
databases in local development and Docker.

## Decision

Use PostgreSQL and Flyway Community. Versioned SQL migrations own the schema.
Apply pending migrations before serving requests. Use
[Exposed](0008-use-explicit-queries-for-persistence.md) for queries and
explicit mappings. Do not let it change the schema at startup.

## Consequences

Add a new migration to change a schema that has already been deployed.
Test a fresh install and an upgrade on PostgreSQL. Verify that running
migrations again leaves an up-to-date database unchanged and that Exposed
table definitions match the migrated schema.
