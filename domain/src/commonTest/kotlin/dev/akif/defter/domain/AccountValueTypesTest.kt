package dev.akif.defter.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class AccountValueTypesTest {
    @Test
    fun emailValidatesAndCanonicalizesTheAddress() {
        assertEquals("akif+note@example.test", Email.orThrow("  Akif+Note@EXAMPLE.TEST  ").get)
        assertNotNull(Email.orNull("a".repeat(64) + "@example.test"))
        assertNull(Email.orNull("a".repeat(65) + "@example.test"))
        for (invalid in listOf(
            "@example.test",
            "a..b@example.test",
            "a@example",
            "a@-example.test",
            "a@b@example.test"
        )) {
            assertNull(Email.orNull(invalid))
        }
    }

    @Test
    fun usernameNormalizesUnicodeAndFoldsCase() {
        assertEquals(Username.orThrow("Çığ.AkİF"), Username.orThrow("çığ.akif"))
        assertEquals("é_𐐨-𐒠", Username.orThrow("E\u0301_𐐀-𐒠").get)
        assertNotNull(Username.orNull("𐐀".repeat(32)))
        assertNull(Username.orNull("𐐀".repeat(33)))
        for (invalid in listOf("", " two", "one two", "a@b", "🔐", "a\uD800")) {
            assertNull(Username.orNull(invalid))
        }
    }

    @Test
    fun passwordChecksLengthAndCharacterTypesWithoutChangingOrDisplayingIt() {
        val raw = " abcdefg🔐 "
        val password = Password.orThrow(raw)
        assertEquals(raw, password.get)
        assertFalse(password.toString().contains(raw))
        assertNotNull(Password.orNull("abcdefg🔐"))
        assertNotNull(Password.orNull("1234567!"))
        assertNotNull(Password.orNull("a".repeat(127) + "𐒠"))
        for (invalid in listOf("abcdef1", "letters ", "12345678", "abcdefg\uD800!", "a".repeat(128) + "1")) {
            assertNull(Password.orNull(invalid))
        }
    }
}
