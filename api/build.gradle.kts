import dev.akif.tapik.plugin.gradle.Mode

plugins {
    id("defter.jvm")
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.tapik)
}

dependencies {
    implementation(platform(libs.tapik.bom))

    implementation(libs.tapik.core)
    implementation(libs.tapik.format.kotlinx)
}

tapik {
    mode(Mode.SAME_PROJECT)
    typescriptFetch {
        outputDirectory = rootProject.layout.projectDirectory.dir("web/src/generated/api")
    }
}
