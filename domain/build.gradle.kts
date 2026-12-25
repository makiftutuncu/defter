import org.jetbrains.kotlin.gradle.targets.js.ir.KotlinJsIrLink

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.multiplatform)
}

kotlin {
    jvm {
        testRuns["test"].executionTask.configure { useJUnitPlatform() }
    }
    js {
        useEsModules()
        nodejs()
        binaries.library()
        generateTypeScriptDefinitions()
    }
    android {
        namespace = "dev.akif.defter.domain"
        compileSdk = 36
        withHostTest {}
    }
    iosArm64()
    iosSimulatorArm64()
    macosArm64()

    sourceSets {
        commonMain.dependencies {
            api(libs.tapik.value.types)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test.common)
        }
        jvmTest.dependencies {
            implementation(project.dependencies.platform(libs.junit.bom))

            implementation(libs.kotlin.test.junit5)

            runtimeOnly(libs.bundles.junit.runtime)
        }
    }
}

tasks.named<KotlinJsIrLink>("compileProductionLibraryKotlinJs") {
    compilerOptions.sourceMap.set(false)
}

tasks.named<Copy>("jsNodeProductionLibraryDistribution") {
    into(rootProject.layout.projectDirectory.dir("web/src/generated/domain"))
}
