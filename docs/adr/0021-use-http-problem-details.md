# 0021. Use HTTP Problem Details

**Status** Accepted

## Context

The first [Tapik endpoints](0006-keep-tapik-contracts-separate.md) need to
communicate request, access, and validation failures to the generated client.
Tapik 0.9.0 catches request decoding and content negotiation failures inside
the generated routes. It sends `400`, `406`, or `415` with a plain-text
message. These failures can occur before a domain handler runs, and decoding
messages can contain parts of the request.

## Decision

Use [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457.html) and
`application/problem+json` for API errors. Declare application errors in the
Tapik contract using the shared `Problem` model. Use the standard `about:blank`
type when the HTTP status communicates the problem. Keep the body status equal
to the HTTP status.

Use the route-scoped `ProblemResponses` Ktor plugin to replace those three
plain-text responses just before Ktor sends them. Keep the HTTP status and
use its standard title. Do not copy the original message. Leave responses
that already use Problem Details and successful responses as generated.

## Consequences

The generated Fetch client can decode declared problems. The web boundary must
still reject a failed response before treating the operation as successful.
Successful bodyless responses keep their original format.

Entry requests use the default JSON decoder. Tapik retains its decoding
diagnostics in `DecodeResult` before the Ktor boundary formats the HTTP response.

Backend tests cover malformed JSON, unsupported content types, and an
unacceptable response format. Revisit the plugin when Tapik can generate
Problem Details for these failures directly.
