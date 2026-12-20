plugins {
    java
}

pluginManager.apply("org.jetbrains.kotlin.jvm")

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

val catalog = versionCatalogs.named("libs")

dependencies {
    testImplementation(platform(catalog.findLibrary("junit-bom").get()))

    testImplementation(catalog.findLibrary("kotlin-test-junit5").get())

    testRuntimeOnly(catalog.findBundle("junit-runtime").get())
}

tasks.test {
    useJUnitPlatform()
}
