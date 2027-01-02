import dev.akif.tapik.plugin.gradle.Mode

plugins {
    id("defter.jvm")
    application
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.tapik)
}

dependencies {
    implementation(project(":domain"))
    implementation(project(":api"))
    tapikApiDependency(project(":api"))

    implementation(platform(libs.tapik.bom))
    implementation(platform(libs.ktor.bom))

    implementation(libs.tapik.target.ktor.server)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.config.yaml)
    implementation(libs.ktor.server.csrf)
    implementation(libs.kotlin.logging)
    implementation(libs.exposed.jdbc)
    implementation(libs.exposed.java.time)
    implementation(libs.flyway.core)
    implementation(libs.hikari)
    implementation(libs.bouncycastle.provider)
    implementation(libs.postgresql)

    runtimeOnly(libs.slf4j.simple)
    runtimeOnly(libs.flyway.postgresql)

    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.kotlinx.serialization.json)
    testImplementation(libs.testcontainers.postgresql)
}

application {
    mainClass.set("io.ktor.server.netty.EngineMain")
    applicationDefaultJvmArgs = listOf("-Dio.netty.transport.noNative=true")
}

tapik {
    mode(Mode.COMPILED_API_DEPENDENCY)
    ktorServer {
        packageName("dev.akif.defter.backend.generated")
    }
}

val appVersion = project.version.toString()

tasks.processResources {
    inputs.property("version", appVersion)
    filesMatching("defter-version.txt") {
        expand("version" to appVersion)
    }
}

tasks.test {
    useJUnitPlatform { excludeTags("postgres") }
}

tasks.register<Test>("postgresTest") {
    group = "verification"
    description = "Run PostgreSQL integration tests with Testcontainers."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    systemProperty("defter.version", appVersion)
    useJUnitPlatform { includeTags("postgres") }
}
