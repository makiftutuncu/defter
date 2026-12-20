# 0015. Share translations and design tokens across platforms

**Status** Accepted

## Context

The web app starts in English and Turkish. Future apps will use the same
wording and [design system](0007-share-design-tokens-across-two-uis.md).

## Decision

Keep translation keys, messages, and design tokens in platform-independent
JSON files. Keep React markup and framework-specific styles out of them.
Use i18next with react-i18next on the web. Use the browser's Intl API for
dates and numbers.

Build Defter's own React components with Tailwind CSS and native HTML
controls. Map the shared tokens to the Tailwind theme. Add a library only
when it solves a concrete problem that would be hard to handle well.

## Consequences

Check that both languages cover the same keys. Test both languages and
themes on small and large screens. Add Compose mappings when work on
the native apps starts.
