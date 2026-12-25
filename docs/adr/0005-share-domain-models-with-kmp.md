# 0005. Share domain models with Kotlin Multiplatform

**Status** Accepted. [ADR 0023](0023-use-smart-constructors-for-domain-validation.md)
allows Tapik's value types and outcomes in the domain.

## Context

The backend and the React app need to share domain code. Android, iOS, and
macOS will follow. We want to check portability before building those apps.
The [original contract decision](0002-define-models-and-apis-with-tapik.md)
did not separate domain models from API models.

## Decision

Keep the domain in a separate Kotlin Multiplatform module. Write models in
pure Kotlin in `commonMain`. Keep Tapik, transport details, and UI code out.
Share rules when multiple platforms need the same behavior.

Use the JVM target for the backend and Kotlin/JS for the TypeScript web app.
Expose only what the web app needs through a small JS interface. Keep the
[API contract](0006-keep-tapik-contracts-separate.md) separate.

From the first build, target JVM, JavaScript, Android, iOS devices and
simulators, and macOS in the model module. For 0.1.0, build only this
library for Android, iOS, and macOS. Leave application and UI modules
for those platforms until their development starts.

## Consequences

Check the Android target with the Android SDK. A JVM build alone cannot verify it.
Compiling an Apple library does not test an app on a device.
The [UI decision](0007-share-design-tokens-across-two-uis.md) is separate
from these model checks.
