# 0014. Build the web app as a single-page application

**Status** Accepted

## Context

The first web app opens a notebook after sign-in. It needs navigation,
server data, and a place to keep edits while a save is in progress.
The [Kotlin backend](0003-start-with-backend-storage.md) owns saved data.

Tapik generates the web client directly. The app can use one TypeScript
version for its own code and the generated client.

## Decision

Build the React app with Vite and npm on Node.js LTS. Use TypeScript 7
for the app and generated code. Run strict type checks separately from
the Vite build. Gradle builds the
[Kotlin/JS model library](0005-share-domain-models-with-kmp.md).

Use TanStack Router for URLs and navigation. Use TanStack Query for
requests, cached server data, and updates. Route loaders can reuse the
same queries. Keep unsaved drafts in React state.

Use the [generated Fetch client](0017-generate-ktor-and-fetch-from-tapik.md)
with promises. Map API types to domain models at the web boundary.

## Consequences

Serve the app for direct visits to client routes. Keep API paths separate.
Test that a refresh of server data preserves newer edits and that signing
out clears the previous account's cached data.

Map declared error responses to failed queries or mutations. A resolved
promise alone does not mean a save succeeded.

Decide how to build the landing page and user docs separately.
