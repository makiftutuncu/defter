import groovy.json.JsonSlurper
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsRootExtension
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsRootPlugin

plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.android.multiplatform) apply false
    alias(libs.plugins.tapik) apply false
}

plugins.withType<NodeJsRootPlugin> {
    the<NodeJsRootExtension>().versions.typescript.version = libs.versions.typescript.get()
}

tasks.register("checkWebVersion") {
    group = "verification"
    val appVersion = project.version.toString()
    val manifest = file("web/package.json")
    val lockfile = file("web/package-lock.json")
    inputs.property("version", appVersion)
    inputs.files(manifest, lockfile)
    doLast {
        fun checkVersion(source: String, actual: Any?) {
            check(actual == appVersion) { "Expected version $appVersion in $source, found $actual." }
        }

        val json = JsonSlurper()
        val web = json.parse(manifest) as Map<*, *>
        val lock = json.parse(lockfile) as Map<*, *>
        val root = (lock["packages"] as Map<*, *>)[""] as Map<*, *>
        checkVersion("web/package.json", web["version"])
        checkVersion("web/package-lock.json", lock["version"])
        checkVersion("the root package in web/package-lock.json", root["version"])
    }
}

val ktlint = configurations.create("ktlint")

dependencies {
    ktlint(variantOf(libs.ktlint.cli) { classifier("all") }) {
        isTransitive = false
    }
}

for (action in listOf("Check", "Format")) {
    tasks.register<JavaExec>("ktlint$action") {
        group = "verification"
        classpath = ktlint
        mainClass.set("com.pinterest.ktlint.Main")
        if (action == "Format") args("--format")
        args(
            "*.gradle.kts",
            "{api,backend,domain,build-logic}/*.gradle.kts",
            "{api,backend,domain,build-logic}/src/**/*.kt{,s}"
        )
    }
}
