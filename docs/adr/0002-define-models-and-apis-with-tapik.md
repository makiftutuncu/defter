# 0002. Define shared models and APIs with Tapik

**Status** Superseded by [0005](0005-share-domain-models-with-kmp.md) and
[0006](0006-keep-tapik-contracts-separate.md).

## Context

The Kotlin backend and TypeScript frontend need to agree on the same data
and operations. Future clients will need the same definitions.

## Decision

Define domain models and APIs centrally with [Tapik](https://github.com/makiftutuncu/tapik)
before implementing the behavior. Use these definitions across all apps.

## Consequences

Contract changes start in Tapik. Check each affected client and the backend
against the updated definitions. Keep language-specific integration details
out of the shared contract.
