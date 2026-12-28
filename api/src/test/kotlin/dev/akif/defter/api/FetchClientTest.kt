package dev.akif.defter.api

import dev.akif.tapik.ApiRegistry
import java.nio.file.Path
import java.util.ServiceLoader
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FetchClientTest {
    @Test
    fun exposesSessionOperationsWithoutBrowserManagedHeaders() {
        val generated = Path.of(System.getProperty("defter.fetchClientDirectory"))
        assertContains(generated.resolve("index.ts").readText(), "FetchSessionsClient")
        val sessions = generated.resolve("sessions.ts").readText()
        assertContains(sessions, "Sessions.getCurrent")
        assertContains(sessions, "Sessions.deleteCurrent")
        assertFalse(sessions.contains("\"Cookie\"", ignoreCase = true))
        assertFalse(sessions.contains("\"Set-Cookie\"", ignoreCase = true))
    }

    @Test
    fun exportsEveryContractOperation() {
        val expectedOperations = ServiceLoader.load(ApiRegistry::class.java)
            .flatMap { it.apis }
            .flatMap { it.endpoints }
            .map { it.state.id }
            .toSet()
        assertTrue(expectedOperations.isNotEmpty(), "No operations found in the compiled Tapik contract")

        val generated = Path.of(System.getProperty("defter.fetchClientDirectory"))
        val exportedOperations = clientExport.findAll(generated.resolve("index.ts").readText())
            .flatMap { export ->
                val client = checkNotNull(export.groups["client"]).value
                val module = checkNotNull(export.groups["module"]).value
                val implementation = generated.resolve("$module.ts").readText()
                    .substringAfter("export class $client ", missingDelimiterValue = "")
                clientMethod.findAll(implementation).mapNotNull { operationId.find(it.value)?.groupValues?.get(1) }
            }.toSet()

        val missing = expectedOperations - exportedOperations
        assertTrue(missing.isEmpty(), "Missing generated Fetch operations: ${missing.sorted().joinToString()}")
    }

    private companion object {
        val clientExport = Regex(
            """^export \{ (?<client>Fetch\w+Client) } from "\./(?<module>[^"]+)\.js";$""",
            RegexOption.MULTILINE
        )
        val clientMethod =
            Regex(
                """^ {2}async \w+\(.*?^ {2}}$""",
                setOf(RegexOption.MULTILINE, RegexOption.DOT_MATCHES_ALL)
            )
        val operationId = Regex("""^\s*endpointId: "([^"]+)",$""", RegexOption.MULTILINE)
    }
}
