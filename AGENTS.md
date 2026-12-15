# Defter

Read the [product vision](PRODUCT.md) before making product decisions.
Keep all Defter apps in this [repository](https://github.com/makiftutuncu/defter).

## Language

- Speak Turkish with the user.
- Use English for everything else, including messages between agents, instructions,
  specs, code, tests, docs, issues, branch names, commits, pull requests, and releases.
- Use common words and short sentences. Avoid complex grammar.

## Working principles

- The main session acts as the [manager](agents/manager.md).
- Do not commit or push by default. Only the user can approve these actions.
  Approval applies only to the work and actions named. Permission to commit
  does not include permission to push. This applies to every agent.
- If anything is unclear or undecided, ask the user through the manager.
  Do not guess.
- Work in small steps you can check. Keep things simple (KISS).
  Build only what the task needs (YAGNI).
- Follow the [development workflow](agents/workflow.md) and your role instructions.
- Record each decision that affects the architecture in a Markdown architecture
  decision record (ADR) under [docs/adr](docs/adr/). Check relevant ADRs before
  planning a change.
- Read each applicable `AGENTS.md` from the root down to the files you work on.
  When adding a subproject, put its technology rules and check commands in its
  own `AGENTS.md`. Keep shared rules here.
- Keep shared ignore rules in the root `.gitignore`. Each subproject should
  list only its own extra rules in a local `.gitignore`.
- Keep each role and any reusable skill in a separate file. Link to it where
  needed. Keep tool settings separate from shared instructions.

## Product and architecture

- Use Kotlin as the main language and for the entire backend. Build the web app first.
- Share pure Kotlin domain models through [Kotlin Multiplatform](docs/adr/0005-share-domain-models-with-kmp.md).
  In 0.1.0, build only the model library for Android, iOS, and macOS.
- Define [API contracts](docs/adr/0006-keep-tapik-contracts-separate.md) with
  Tapik on the JVM. Keep API models separate from the domain. Generate client
  and server code from the same contracts where supported.
- Follow [one minimal design system](docs/adr/0007-share-design-tokens-across-two-uis.md).
  Use TypeScript, React, and Tailwind CSS on the web. Share a Compose
  Multiplatform UI across Android, iOS, and macOS.

## Standards

Use Gradle Kotlin DSL for Kotlin modules. Share common settings through
[convention plugins](docs/adr/0013-share-kotlin-build-logic.md).

Document rules for naming, formatting, linting, and other development tasks.
Check these rules automatically. Use GitHub Actions for CI and CD.

Use Semantic Versioning. Keep `0.1.0` until the first release.
Release and snapshot rules are still open.
