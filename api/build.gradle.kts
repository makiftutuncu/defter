import dev.akif.tapik.plugin.gradle.Mode

plugins {
    id("defter.jvm")
    `java-library`
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.tapik)
}

dependencies {
    api(project(":domain"))

    api(platform(libs.tapik.bom))

    api(libs.tapik.core)
    implementation(libs.tapik.format.kotlinx)
}

val fetchClientDirectory = rootProject.layout.projectDirectory.dir("web/src/generated/api")

tapik {
    mode(Mode.SAME_PROJECT)
    typescriptFetch {
        outputDirectory = fetchClientDirectory
    }
}

tasks.test {
    dependsOn("tapikGenerate")
    inputs.dir(fetchClientDirectory).withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("defter.fetchClientDirectory", fetchClientDirectory.asFile)
}
