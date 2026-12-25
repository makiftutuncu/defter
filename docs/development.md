# Development standards

## Run Defter locally

Install Make, Eclipse Temurin JDK 25.0.3, and Node.js 24.15.0 with npm.
Run all commands from the repository root. If you use SDKMAN!, run `sdk env`
to select the JDK in [`.sdkmanrc`](../.sdkmanrc). If you use nvm, run
`nvm use` to select Node.js from [`.nvmrc`](../.nvmrc). The Gradle wrapper
downloads Gradle on first use.

1. Run `make setup` to install web dependencies and Chromium for browser tests.
2. Run `make backend`. Look for `Starting Defter 0.1.0` in the logs.
   Open `http://127.0.0.1:8080/api/info` and check for
   `{"name":"Defter","version":"0.1.0"}`. Leave the server running.
3. In a second terminal, run `make web`. This generates the Fetch client and
   builds the Kotlin/JS models before starting Vite.
4. Open the URL Vite prints. Both `/` and `/about` show the app name and
   version from the server. Refresh `/about` to check direct navigation.

Defter uses the first language in your browser preferences that matches
English or Turkish. If neither matches, it uses English.

The `/api` prefix keeps backend routes separate from web app routes.
Vite forwards these paths to the backend unchanged, including the prefix.

## Check changes

For the full build, use macOS on Apple silicon. Install Android SDK Platform
36, Build Tools 36.0.0, and Platform Tools. Set `ANDROID_HOME` to the SDK
directory or add `sdk.dir=/absolute/path/to/sdk` to `local.properties`
at the repository root.

After `make setup`, use the [Makefile](../Makefile) to run checks.

- `make web-check` generates web sources, verifies that the Fetch client
  exports every Tapik operation, checks formatting, lint, and types, runs
  browser tests, and builds the web app.
- `make check` also runs ktlint, builds and tests the backend, and runs
  model tests on the JVM, Node.js, and the Android host. It builds the
  Android, iOS, and macOS model libraries and checks their output files.
- `make format` applies local formatting and lint fixes. Review the changes.

Keep module commands in each subproject's `AGENTS.md`. Follow the
[Git workflow](../agents/workflow.md#work-with-git).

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

## Planned checks

- [Issue 42](https://github.com/makiftutuncu/defter/issues/42) tracks
  [running the same checks in CI](adr/0018-run-the-same-checks-locally-and-in-ci.md).
  GitHub Actions runs `make setup` and `make check` for pull requests targeting
  `main` and manual runs. Backend and browser tests exercise the generated
  Tapik routes and Fetch client. Checks must not change source files.
- When storage is ready, run Flyway migrations against PostgreSQL in
  Testcontainers. Check account isolation, restarts, and soft deletion. See
  [issue 41](https://github.com/makiftutuncu/defter/issues/41).
- When the [end-to-end flow](https://github.com/makiftutuncu/defter/issues/43)
  is available, run it with Playwright locally and in Docker. Check both
  languages and the supported themes.
