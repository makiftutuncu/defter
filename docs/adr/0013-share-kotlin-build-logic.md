# 0013. Share Kotlin build logic with Gradle convention plugins

**Status** Accepted

## Context

The [domain models](0005-share-domain-models-with-kmp.md) target several
platforms. The [Tapik contracts](0006-keep-tapik-contracts-separate.md)
and backend target the JVM. Gradle can build them all. Repeating the
same settings in each module makes them harder to change together.

## Decision

Use one Gradle build with the Kotlin DSL for Defter's Kotlin modules.
Share common settings through convention plugins. Each module applies
the plugins it needs, lists its dependencies, and sets only the options
specific to that module.

## Consequences

Keep settings used by one module in that module. Extract a convention
when modules share a rule, such as the JVM toolchain. Check all affected
modules when a shared rule changes.
