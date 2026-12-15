# 0003. Store notebook data on the backend first

**Status** Accepted for 0.1.0

## Context

The first proof of concept needs to exercise the web app, Tapik contracts,
and Kotlin backend together. Local-only storage would skip that path.
Offline editing would also require a plan for sync and conflicts.

## Decision

For 0.1.0, the web app reads and writes signed-in users' notebooks and entries
through the backend. The backend owns the stored data. Support local development
and Docker.

## Consequences

Saving requires a reachable backend. The UI must distinguish a successful save
from a failed request. Guest storage, offline editing, and sync remain future
work. [ADR 0012](0012-use-postgresql-and-flyway.md) covers the database
and migrations. The hosting provider is still open.
