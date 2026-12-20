# 0018. Run the same checks locally and in CI

**Status** Accepted

## Context

Defter uses Gradle and npm. A change to a shared contract can break the
backend or web app even when the contract itself compiles.

## Decision

Expose common commands through a root Makefile. Keep Kotlin build rules
in [Gradle](0013-share-kotlin-build-logic.md) and web tasks in npm scripts.
Run the same checks locally and in GitHub Actions. Trigger CI on pull
requests targeting `main` and on manual runs.

Test persistence against PostgreSQL with Testcontainers. Use Playwright
for browser tests and run the same end-to-end flow in the local and Docker
setups. See the [development standards](../development.md).

## Consequences

The full checks need Docker and browser binaries. Check the outputs of
each [model target](0005-share-domain-models-with-kmp.md) so a skipped
compilation cannot pass unnoticed. Keep formatting fixes out of CI.
Leave deployment for a later release.
