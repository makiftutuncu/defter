package dev.akif.defter.backend.account

import dev.akif.defter.domain.Password
import dev.akif.defter.domain.PasswordHash
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.parallel.ResourceLock
import org.junit.jupiter.api.parallel.Resources
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PasswordHashingTest {
    @Test
    fun usesAFreshSaltAndVerifiesTheFullPassword() =
        runBlocking {
            val password = Password.orThrow("A long parola with Türkçe, 日本語 and 🔐".repeat(3))
            val first = PasswordHashing.hash(password)
            val second = PasswordHashing.hash(password)

            assertTrue(first.get.startsWith($$"$argon2id$v=19$m=19456,t=2,p=1$"))
            assertNotEquals(first, second)
            assertTrue(PasswordHashing.matches(password, first))
            assertTrue(PasswordHashing.matches(password, second))
            assertFalse(PasswordHashing.matches(Password.orThrow("${password.get}!"), first))
        }

    @Test
    fun rejectsAnInvalidStoredHash() =
        runBlocking {
            val hash = PasswordHashing.hash(Password.orThrow("a valid password 4")).get
            assertNull(PasswordHash.orNull("invalid"))
            assertNull(PasswordHash.orNull(hash.substringBeforeLast('$')))
            assertNull(PasswordHash.orNull(hash.replace("p=1", "p=2")))
            val separator = hash.lastIndexOf('$')
            assertNull(PasswordHash.orNull(hash.replaceRange(separator - 1, separator, "/")))
            assertNull(PasswordHash.orNull(hash.dropLast(1) + "/"))
        }

    @Test
    @ResourceLock(Resources.LOCALE)
    fun verifiesAHashCreatedUnderADifferentLocale() =
        runBlocking {
            val password = Password.orThrow("Türkçe parola 123")
            val originalLocale = Locale.getDefault()
            val hash = try {
                Locale.setDefault(Locale.forLanguageTag("tr-TR"))
                PasswordHashing.hash(password)
            } finally {
                Locale.setDefault(originalLocale)
            }
            assertTrue(hash.get.startsWith($$"$argon2id$"))
            assertTrue(PasswordHashing.matches(password, hash))
        }
}
