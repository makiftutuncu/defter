# 0026. Hash account passwords with Argon2id

**Status** Accepted for 0.1.0

## Context

Registration and sign-in need a server-side way to store and verify passwords.
The [OWASP Password Storage Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html)
recommends slow, memory-hard hashing with a unique salt for each password.

## Decision

Use the Bouncy Castle library directly to hash passwords with Argon2id version
19. Set memory to 19 MiB, iterations to 2, parallelism to 1, and output length
to 32 bytes. Generate a fresh 16-byte random salt for each password hash. Use
the same hash format in every JVM locale.

Persist only the encoded hash as the credential. It contains the parameters
and salt needed to verify the password at sign-in. Never store the password
itself.

Store the email and username in their case-insensitive form. Use independent
database uniqueness constraints for the two fields. Create the account and
the first session in one transaction after hashing the password. Write the
session cookie after that transaction succeeds.

## Consequences

Password hashing and verification consume CPU and memory. Keep this boundary
separate from the [web session design](0025-store-web-sessions-in-postgresql.md),
which governs the session created after successful authentication.
