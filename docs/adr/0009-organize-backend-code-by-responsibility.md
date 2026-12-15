# 0009. Organize backend code by responsibility

**Status** Accepted

## Context

The first release needs one backend for accounts, notebooks, and entries.
These areas have different rules. Keeping them clear matters more than
following a particular architecture style.

## Decision

Start with one backend application. Group related behavior in packages.
Keep each business rule with the code that owns it. Make dependencies
between areas explicit. Use a separate build module only when it solves
a concrete problem.

Wire dependencies by hand at application startup. Pass them through
constructors or function parameters. Do not add a dependency injection
framework.

## Consequences

We can change package boundaries as we learn about the domain. Reviews
should check that one area does not depend on another area's internal
storage details. The [shared domain](0005-share-domain-models-with-kmp.md)
and [API contracts](0006-keep-tapik-contracts-separate.md) remain separate
modules.
