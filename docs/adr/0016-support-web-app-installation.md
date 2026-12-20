# 0016. Support web app installation

**Status** Accepted for 0.1.0

## Context

Users want to launch Defter from a device icon. Browser and operating
system support for installation varies. The first release still needs
a [reachable backend](0003-start-with-backend-storage.md).

## Decision

Provide a web app manifest with the app name, icons, start URL, and
standalone display mode. Use the browser's install or add-to-home-screen
action where available. Keep the full web flow usable in a browser tab.

## Consequences

Test installation and launch on a supported browser using localhost or
HTTPS. Opening the installed app still requires a valid session to read
notes. Leave service workers, offline storage, background sync, and
notifications for later decisions.
