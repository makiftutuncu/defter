# Local development

## Run Defter locally

Install Make, Docker with Compose, a JDK, and Node.js with npm. The JDK and
Node.js versions are defined in [`.tool-versions`](../.tool-versions). Run all
commands from the repository root. The Gradle wrapper downloads Gradle on first
use.

1. Install web dependencies and Chromium for browser tests.

   ```sh
   make setup
   ```

2. Start PostgreSQL and wait for its health check.

   ```sh
   docker compose up -d --wait postgres
   ```

3. Start the backend. It uses the Compose database and applies migrations on
   startup.

   ```sh
   make backend
   ```

   Open `http://127.0.0.1:8080/api/v1/info` to check the app name and version.

4. In a second terminal, start the web app. This generates the Fetch client and
   builds the Kotlin/JS models before starting Vite.

   ```sh
   make web
   ```

   Open the URL Vite prints. The default origin is `http://localhost:5173`.

5. Stop the app processes with Ctrl+C, then stop PostgreSQL.

   ```sh
   docker compose stop postgres
   ```

   `docker compose down` also removes the containers and preserves the named
   volume.

See [backend configuration](backend-configuration.md) to use a different
database port or browser origin.

## Run checks

For the full build, use macOS on Apple silicon. Install Android SDK Platform
36, Build Tools 36.0.0, and Platform Tools. Add `sdk.dir=/absolute/path/to/sdk` to `local.properties`
at the repository root.

After `make setup`, use the [Makefile](../Makefile) from the repository root.

- `make web-check` generates web sources, checks the Fetch client, formatting,
  lint and types, runs browser tests, and builds the web app.
- `make check` also runs ktlint, backend checks, and model tests and builds.
- `make format` applies formatting and lint fixes. Review the changes.

Run `./gradlew :backend:postgresTest` to test against PostgreSQL using Docker
and Testcontainers. `./gradlew :backend:test` runs without Docker.

Keep module commands in each subproject's `AGENTS.md`.
