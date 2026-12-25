# Domain

Keep models in `commonMain`. Keep JS exports in `jsMain`. No transport,
serialization, or UI dependencies. Test shared behavior in `commonTest`.
Give each resource its own [UUIDv7 identifier type](../docs/adr/0022-use-uuidv7-for-resource-identifiers.md).
Use [smart constructors](../docs/adr/0023-use-smart-constructors-for-domain-validation.md)
for refined values and models with validation rules.

Run `./gradlew :domain:jvmTest :domain:jsNodeTest` from the root.
