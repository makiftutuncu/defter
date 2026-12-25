# API

Define endpoints and serializable API models here. Reuse shared domain value
types for matching fields. Keep their HTTP formats and serializers here.
Use Tapik's TypeScript Fetch target. Never edit generated files.

Give each API object a `base` URI and build its endpoint paths from it. Follow the
[canonical path rules](../docs/adr/0024-use-versioned-canonical-api-paths.md).
Keep values used by several API objects in `Common.kt`. Keep other values with
their API object.

Use plural nouns for resource API objects. The temporary `Info` API is an
exception. Give every endpoint a short Tapik summary,
a detailed description, and a tag that matches its API object name. Document
request bodies, responses, and parameters with the Tapik DSL. Use
[RFC 9457 Problem Details](../docs/adr/0021-use-http-problem-details.md)
with `application/problem+json` for error responses.

Run `./gradlew :api:test :backend:test` from the root. The API tests generate
the Fetch client and check that all contract operations are exported.
