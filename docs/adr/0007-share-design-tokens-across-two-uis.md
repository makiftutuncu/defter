# 0007. Share design tokens across two UI implementations

**Status** Accepted

## Context

Defter needs a consistent notebook experience on four platforms. The web
editor needs browser text input and selection. Android, iOS, and macOS
can share screen and component code.

## Decision

Build the web UI in TypeScript with React and Tailwind CSS. Use Compose
Multiplatform for a single shared UI on Android, iOS, and macOS.

Keep one design system independent of both frameworks. Define named values
for color, typography, spacing, and corner radii as shared design tokens.
Map the same tokens to Tailwind and Compose themes. Describe component
states and behavior once in the relevant issue.

## Consequences

For 0.1.0, define only the tokens needed by the web UI. Keep the other
platforms [limited to models](0005-share-domain-models-with-kmp.md).
Add the Compose theme when the first Compose app needs it.

Each UI implements the same design with its own components. Check both
against the same user flows. Allow platform-specific behavior for input,
navigation, and accessibility where needed.
