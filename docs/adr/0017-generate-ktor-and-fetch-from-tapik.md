# 0017. Generate Ktor routes and a Fetch client from Tapik

**Status** Accepted

## Context

[ADR 0006](0006-keep-tapik-contracts-separate.md) planned to use OpenAPI
until Tapik could generate TypeScript directly. Hey API missed operations
in a sample and needed a separate compiler version to work with TypeScript 7.
[Tapik 0.8.0](https://github.com/makiftutuncu/tapik/releases/tag/v0.8.0)
can generate both sides from the same Kotlin contract.

## Decision

Use the Tapik Gradle plugin in the JVM contract module to generate
TypeScript models and a Fetch client with `typescriptFetch`. Give the
generated files their own directory. Generate before checking or building
the web app. OpenAPI remains an optional documentation output.

Generate [Ktor routes](0010-use-ktor-with-tapik.md) and suspending handler
interfaces in the backend with `ktorServer` in compiled API dependency mode.
Keep the plugin and Tapik dependencies on the same release.

## Consequences

Keep generated files out of source control. Check every operation against
the contract. Test both sides with the same examples, including optional
fields, declared errors, and responses without a body.

The browser uses Fetch without a separate HTTP library. The generated
Ktor client targets the JVM. Leave it out of the web build and the
[shared models](0005-share-domain-models-with-kmp.md).
