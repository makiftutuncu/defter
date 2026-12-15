# 0001. Keep all Defter apps in one repository

**Status** Accepted

## Context

Defter starts on the web. Android, iOS, and macOS will follow. The apps need
to share domain definitions and as much code as practical.

## Decision

Keep all apps and shared code in the Defter repository. Use Kotlin as the
main language. Build the web app with a Kotlin backend and a TypeScript
frontend using React and Tailwind CSS.

## Consequences

Changes across apps can be reviewed together. Each subproject keeps its own
build instructions and checks. Later decisions cover [shared models](0005-share-domain-models-with-kmp.md)
and [shared UI](0007-share-design-tokens-across-two-uis.md).
