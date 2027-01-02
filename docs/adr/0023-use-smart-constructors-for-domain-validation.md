# 0023. Use smart constructors for domain validation

**Status** Accepted

## Context

[UUIDv7 identifiers](0022-use-uuidv7-for-resource-identifiers.md) must keep
their resource type and reject invalid values. Some models also have rules
that depend on more than one field. Callers need an explicit way to handle
validation failures in shared Kotlin code.

## Decision

Use Tapik's `ValueType` and `SmartConstructor` from `tapik-core` in
`commonMain` for refined values. Keep a refined value's constructor private
and provide the shared factory through its companion object. `of` returns
Tapik's `Outcome`, `orNull` drops the error reason, and `orThrow`
converts validation failure to `RefinementException`. Validation errors use
`OutcomeError` and describe the violated rule without including the input.

Create refined values only through the smart constructor. Keep each validation rule inline in the smart constructor that
owns it. When several types share a rule, share a smart constructor base class.
`UuidV7SmartConstructor` validates and generates all UUIDv7 identifiers.
Generated values are already valid and need no second check.

When a rule covers several fields, use the model as its own raw type. Do not
add a separate input type. `Entry` extends `ValueType<Entry, Entry>`. Its
constructor is private, and its `of` factory takes the fields as parameters. It
validates its title and body together, turns an empty title into null, and
preserves the supplied body text.

Use the same refined identifiers in the Kotlin Multiplatform domain and the
JVM API contract. `tapik-core` also contains HTTP types, but the domain must
not use them. Allow only its `outcome` and `valuetypes` packages in the domain.
Keep HTTP and serialization code out. Never copy the Tapik types into Defter.
Register each serializer once per file with `@file:UseSerializers`. Annotating
the domain types would add a serialization dependency to the domain.
At the API boundary, use Tapik's `ValueTypeSerializer` for JSON fields and
`refined` for URL paths. Both use the domain factory for validation and
preserve the canonical hyphenated UUID wire format.

When a route must check the request before validating input, decode the raw
fields and refine them in the handler. Account registration checks the origin
first, then refines the email, username, and password. The backend decides
whether the registration is valid.

## Consequences

The domain exposes Tapik's `Outcome` to Kotlin callers. The backend maps
validation failures to [Problem Details](0021-use-http-problem-details.md)
at the API boundary. Generated clients use UUID strings.

Tapik 0.10.0 publishes `tapik-core` for all domain targets except Android,
which uses the JVM variant. Gradle exposes the whole module, so reviews must
check that the domain does not import its HTTP types.
