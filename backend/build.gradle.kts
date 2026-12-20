import dev.akif.tapik.plugin.gradle.Mode

plugins {
    id("defter.jvm")
    application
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
    implementation(libs.kotlin.logging)

    runtimeOnly(libs.slf4j.simple)

    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.kotlinx.serialization.json)
}

application {
    mainClass.set("dev.akif.defter.backend.ApplicationKt")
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
    systemProperty("defter.version", appVersion)
}
