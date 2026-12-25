# Domain

Keep models in `commonMain`. Keep JS exports in `jsMain`. No transport,
serialization, or UI code. From `tapik-core`, use only the `outcome` and
`valuetypes` packages. Never use its HTTP types here. Test shared behavior in
`commonTest`.
Give each resource its own [UUIDv7 identifier type](../docs/adr/0022-use-uuidv7-for-resource-identifiers.md).
Give resource models `createdAt` and `updatedAt`. Add an enum `status` field
when a model has more than one state.
Use [smart constructors](../docs/adr/0023-use-smart-constructors-for-domain-validation.md)
for refined values and models with validation rules.

Run `./gradlew :domain:jvmTest :domain:jsNodeTest` from the root.
