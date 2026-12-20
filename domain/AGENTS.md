# Domain

Keep models in `commonMain`. Keep JS exports in `jsMain`. No transport,
serialization, or UI dependencies. Test shared behavior in `commonTest`.

Run `./gradlew :domain:jvmTest :domain:jsNodeTest` from the root.
