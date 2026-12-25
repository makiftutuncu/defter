# 0022. Use UUIDv7 for resource identifiers

**Status** Accepted

## Context

Defter needs stable identifiers for distinct resources. Future clients need
to be able to create them offline. The entry list uses the update time for
its order.

## Decision

Use [UUIDv7](https://www.rfc-editor.org/rfc/rfc9562.html#name-uuid-version-7)
for resource identifiers. Give each resource its own domain value class,
such as `NotebookId` or `EntryId`, backed by `kotlin.uuid.Uuid`. Each type
generates version 7 values and accepts only UUIDv7 values with the IETF variant.

Reuse those identifier types in the API contract. Keep their serializers and
URL formats in the contract module. Use the standard hyphenated UUID
representation in JSON and URL paths, and PostgreSQL's native `uuid` type
when persistence is added.

## Consequences

Clients can generate identifiers without reserving ranges or device numbers.
The timestamp helps order IDs by creation time within one running generator.
Device clocks can differ. The entry list still orders entries by `updatedAt`.
