# Development standards

## Versions and dependencies

Set the Defter version in [`gradle.properties`](../gradle.properties).
Keep [`web/package.json`](../web/package.json) and its lockfile at the same
version. Both `make web-check` and `make check` fail on a mismatch.

Keep both npm lockfiles in Git so each build uses the same dependency versions.
`web/package-lock.json` covers the web app. Gradle uses
`kotlin-js-store/package-lock.json` to build and test the Kotlin/JS models.

Put Gradle plugin and library versions in the `[versions]` section of
[`gradle/libs.versions.toml`](../gradle/libs.versions.toml). Omit the version
for libraries managed by a bill of materials (BOM). In Gradle scripts, list
project dependencies first, followed by BOMs, libraries, runtime dependencies,
and test dependencies. Separate groups with a blank line.

## Names and formatting

Use the [root EditorConfig](../.editorconfig). Use UTF-8, LF, and a final
newline. Aim for 120 columns in source files.

| Rule | Kotlin | TypeScript |
| --- | --- | --- |
| Types and components | PascalCase | PascalCase |
| Functions and variables | camelCase | camelCase |
| Constants | UPPER_SNAKE_CASE | UPPER_SNAKE_CASE |
| File names | Kotlin conventions | `EntryEditor.tsx`, `saveEntry.ts` |
| Test files | `EntryTest.kt` | `saveEntry.test.ts`, `EntryEditor.test.tsx` |
| Indentation | 4 spaces | 2 spaces |

Use ktlint with the [official Kotlin conventions](https://kotlinlang.org/docs/coding-conventions.html).
For all Kotlin functions with expression bodies, start the expression on the
line after `=`.
Use multi-dollar interpolation when a Kotlin string template contains literal
dollar signs. Choose a prefix such as `$$` and use the same number of dollar
signs to start an interpolation.
Allow wildcard imports.
Accept code with or without trailing commas at declarations and call sites.
Prefer name-based destructuring when the Kotlin compiler and ktlint support it.
Use square brackets for positional destructuring when supported. Use explicit
named access when ktlint cannot parse the chosen destructuring syntax.

Use Biome for web formatting and linting. Use double quotes, trailing
commas where allowed, and semicolons only where required.

Enable formatting on save and lint diagnostics in the IDE. Keep the same
tools available on the command line. No Git hooks are required. Exclude
generated files from formatting and linting. Compile and test them.

## Tests

- Use `kotlin.test` for shared tests and JUnit Jupiter on the JVM.
  Use small fakes first. Add MockK only when a test needs it.
- Test generated routes with Ktor `testApplication`.
- Use Vitest for web logic and Vitest Browser Mode with Playwright for
  React components. Exercise controls through user actions.
- Keep coverage reporting and percentage thresholds out of the first release.

## CI

Run the [same checks locally and in CI](adr/0018-run-the-same-checks-locally-and-in-ci.md).
GitHub Actions runs the checks for pull requests targeting `main` and on manual
runs. Checks must leave source files unchanged.
