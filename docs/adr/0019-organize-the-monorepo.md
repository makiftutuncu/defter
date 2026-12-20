# 0019. Keep the first modules at the repository root

**Status** Accepted

## Context

The [first build](https://github.com/makiftutuncu/defter/issues/39)
needs two apps, a shared model library, and an API contract.

## Decision

Use the following directories at the root. Start Kotlin packages with
`dev.akif.defter` followed by the module name.

| Directory | Responsibility |
| --- | --- |
| `domain` | Pure Kotlin models and a small JS interface |
| `api` | JVM Tapik contracts, API types, and Fetch generation |
| `backend` | Ktor server, generated routes, and application wiring |
| `web` | React app built with npm and Vite |
| `shared` | [Translations and design tokens](0015-share-translations-and-ui-tokens.md) |
| `build-logic` | Shared Gradle convention plugins |

## Consequences

The backend consumes the JVM model and compiled API. Prepare the JS
library and Fetch sources before building the web app. Keep the contract
and domain independent of each other. Add native apps only when needed.
