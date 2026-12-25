package dev.akif.defter.api

import dev.akif.tapik.valuetypes.DecodeResult
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertIs
import kotlin.test.assertNotNull

class EntryRequestTest {
    @Test
    fun keepsTheDecoderDiagnosticForInvalidRequestBodies() {
        val request = """{"body": false, "title": null}"""
        val result = Entries.create.input.bodies._1.format.decode(request.encodeToByteArray())
        val error = assertIs<DecodeResult.Failure>(result).errors.single()

        assertContains(error.message, "$.body")
        assertNotNull(error.cause)
    }
}
