# 0006. Keep Tapik API contracts separate from the domain

**Status** Accepted. [ADR 0017](0017-generate-ktor-and-fetch-from-tapik.md)
supersedes the temporary OpenAPI generation step.

## Context

Tapik supports Kotlin/JVM builds, server and client generation, serialization
integrations, and OpenAPI output. Defter needs a TypeScript client now.
The [original decision](0002-define-models-and-apis-with-tapik.md) put both
domain and API models in the Tapik contract.

## Decision

Define API models and endpoints in a Kotlin/JVM contract module with Tapik.
Map API data to the [shared domain](0005-share-domain-models-with-kmp.md)
at the application boundary. Keep the two models free to evolve separately.
Reuse shared domain value types for fields with the same rules. Keep their
serializers and HTTP formats in the contract module.

Use Tapik's server and client generators where they match the chosen stack.
For the web, generate TypeScript API types and the HTTP client from Tapik's
OpenAPI output until Tapik can generate both directly. Switch to direct
generation once it covers the contract and passes the same checks.

## Consequences

Treat OpenAPI and generated code as build outputs. Change the Kotlin contract
and regenerate them. Keep the web app's calls to generated code behind a small
boundary so a generator change stays local.

Check the generated clients and server against the same examples. Test the
mapping between wire data and domain objects. Defter can proceed without
waiting for Tapik to support Kotlin Multiplatform.
