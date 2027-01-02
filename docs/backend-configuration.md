# Backend configuration

The bundled [application.yaml](../backend/src/main/resources/application.yaml)
matches the local Compose service. Its database credentials are for local
development.
Put database credentials in the username and password settings. Keep the
JDBC URL free of credentials.

| YAML key | Environment variable | Default and units | When required |
| --- | --- | --- | --- |
| `ktor.deployment.host` | None | `127.0.0.1` | Has a default |
| `ktor.deployment.port` | None | `8080`, TCP port | Has a default |
| `defter.database.jdbcUrl` | `DEFTER_DATABASE_URL` | `jdbc:postgresql://127.0.0.1:5432/defter-db` | Required PostgreSQL JDBC URL |
| `defter.database.username` | `DEFTER_DATABASE_USER` | `defter-user` | Required database username |
| `defter.database.password` | `DEFTER_DATABASE_PASSWORD` | `defter-password` | Required database password |
| `defter.database.maximumPoolSize` | None | `10` connections | Required positive YAML value |
| `defter.sessions.browserOrigin` | `DEFTER_BROWSER_ORIGIN` | `http://localhost:5173` | Required external HTTPS or HTTP loopback origin |
| `defter.sessions.idleSeconds` | `DEFTER_SESSION_IDLE_SECONDS` | `604800` seconds | Required positive integer |
| `defter.sessions.cookieName` | `DEFTER_SESSION_COOKIE_NAME` | `defter-session` | Required valid session cookie name |

The environment variables in the table are optional overrides. Include the
port in the browser origin when it is nondefault.

Copy the packaged YAML to customize settings in a file. Keep the
`ktor.application.modules` and `ktor.deployment` entries and all `defter` keys
in the copy. The backend configuration classes read these keys and the Ktor
launcher reads the `ktor` entries. A single
`-config=/path/to/application.yaml` makes the launcher use the copy in place
of the packaged YAML. Use `-host=127.0.0.1` and `-port=8080` to override the
server address and port from the command line.

| Local PostgreSQL setting | Environment variable | Default |
| --- | --- | --- |
| Host port published by [Compose](../compose.yaml) | `DEFTER_POSTGRES_PORT` | `5432` on `127.0.0.1` |

If you change the Compose port, use the same host port in `defter.database.jdbcUrl`.
