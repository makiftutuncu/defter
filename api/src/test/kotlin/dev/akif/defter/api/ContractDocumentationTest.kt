package dev.akif.defter.api

import dev.akif.tapik.ApiRegistry
import dev.akif.tapik.BodyInput
import dev.akif.tapik.Output
import dev.akif.tapik.Status
import java.util.ServiceLoader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ContractDocumentationTest {
    @Test
    fun documentsEveryEndpointAndUsesProblemDetailsForErrors() {
        val apis = ServiceLoader.load(ApiRegistry::class.java).flatMap { it.apis }
        assertTrue(apis.isNotEmpty(), "No compiled Tapik APIs found")

        for (api in apis) {
            for (endpoint in api.endpoints) {
                val id = endpoint.state.id
                assertFalse(endpoint.documentation.summary.isNullOrBlank(), "$id has no summary")
                assertFalse(endpoint.documentation.description.isNullOrBlank(), "$id has no description")
                assertTrue(api::class.simpleName in endpoint.tags, "$id is missing its API tag")

                val input = endpoint.input
                if (input is BodyInput<*>) {
                    assertFalse(input.documentation.description.isNullOrBlank(), "$id has no request body description")
                }

                for (parameter in endpoint.uri.paths.values) {
                    val context = "$id path parameter ${parameter.name}"
                    assertFalse(parameter.documentation.description.isNullOrBlank(), "$context has no description")
                }
                for (parameter in endpoint.uri.queries.values) {
                    val context = "$id query parameter ${parameter.name}"
                    assertFalse(parameter.documentation.description.isNullOrBlank(), "$context has no description")
                }
                for (header in endpoint.headers.values) {
                    val context = "$id request header ${header.name}"
                    assertFalse(header.documentation.description.isNullOrBlank(), "$context has no description")
                }

                for (output in endpoint.outputs.values.filterIsInstance<Output<*, *, *>>()) {
                    val context = "$id output ${output.matcher}"
                    assertFalse(output.documentation.description.isNullOrBlank(), "$context has no description")
                    if ((400..599).any { output.matcher.matches(Status(it)) }) {
                        assertEquals(listOf(problemBody), output.bodies.values, "$context must use Problem Details")
                    }
                }
            }
        }
    }
}
