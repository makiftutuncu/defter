package dev.akif.defter.backend.account

import dev.akif.defter.domain.Password
import dev.akif.defter.domain.PasswordHash
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import java.security.MessageDigest
import java.security.SecureRandom

internal object PasswordHashing {
    private val random = SecureRandom()
    private val dispatcher = Dispatchers.Default.limitedParallelism(2)

    suspend fun hash(password: Password): PasswordHash =
        withContext(dispatcher) {
            val salt = ByteArray(PasswordHash.SALT_BYTES).also(random::nextBytes)
            PasswordHash.orThrow(salt, computeHash(password, salt))
        }

    suspend fun matches(password: Password, hash: PasswordHash): Boolean =
        withContext(dispatcher) {
            MessageDigest.isEqual(hash.hash, computeHash(password, hash.salt))
        }

    private fun computeHash(password: Password, salt: ByteArray): ByteArray {
        val parameters = Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
            .withVersion(Argon2Parameters.ARGON2_VERSION_13)
            .withMemoryAsKB(PasswordHash.MEMORY_KIB)
            .withIterations(PasswordHash.ITERATIONS)
            .withParallelism(PasswordHash.PARALLELISM)
            .withSalt(salt)
            .build()
        val generator = Argon2BytesGenerator().apply { init(parameters) }
        return ByteArray(PasswordHash.HASH_BYTES).also { generator.generateBytes(password.get.encodeToByteArray(), it) }
    }
}
