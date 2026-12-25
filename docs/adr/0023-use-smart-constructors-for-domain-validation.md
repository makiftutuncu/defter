# 0023. Use smart constructors for domain validation

**Status** Accepted

## Context

[UUIDv7 identifiers](0022-use-uuidv7-for-resource-identifiers.md) must keep
their resource type and reject invalid values. Some models also have rules
that depend on more than one field. Callers need an explicit way to handle
validation failures in shared Kotlin code.

## Decision

Use Tapik's `ValueType` and `SmartConstructor` from `tapik-value-types` in
`commonMain` for refined values. Keep a refined value's constructor private
and provide the shared factory through its companion object. `of` returns
Tapik's `DecodeResult`, `orNull` drops the error reason, and `orThrow`
converts validation failure to `RefinementException`. Validation errors use
`DecodeError` and describe the violated rule without including the input.

Use the same factory names for models that validate several fields together.
Keep such rules with the model that owns them. `Entry.of` returns
`DecodeResult<Entry>`, validates its title and body together, and preserves
the supplied body text. Convert a `DecodeResult` to Arrow `Either` only at a
caller that already needs Arrow. Do not add Arrow as a domain dependency for
these constructors.

Use the same refined identifiers in the Kotlin Multiplatform domain and the
JVM API contract. Keep HTTP and serialization dependencies out of the domain.
At the API boundary, use Tapik's `ValueTypeSerializer` for JSON fields and
`refined` for URL paths. Both use the domain factory for validation and
preserve the canonical hyphenated UUID wire format.

## Consequences

The domain exposes Tapik's `DecodeResult` to Kotlin callers. The backend maps
validation failures to [Problem Details](0021-use-http-problem-details.md)
at the API boundary. Generated clients use UUID strings.

## Tapik 0.9.1

Tapik 0.9.1 provides these types from its `tapik-value-types` KMP module.
Its JVM publication is also available as `tapik-value-types-jvm`, which is
included by `tapik-core` and the format integrations. The release's Maven
Central index currently exposes the JVM artifact but not the KMP root module
or JavaScript variant. Consumers that need the shared declarations must use
the published KMP metadata and platform variants when they are available.
Never copy the Tapik types into Defter.
