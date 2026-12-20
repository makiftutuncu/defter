package dev.akif.defter.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class AppInfoTest {
    @Test
    fun preservesTheSuppliedNameAndVersion() {
        val (name, version) = AppInfo("Test notebook", "2.1.0")
        assertEquals("Test notebook", name)
        assertEquals("2.1.0", version)
    }
}
