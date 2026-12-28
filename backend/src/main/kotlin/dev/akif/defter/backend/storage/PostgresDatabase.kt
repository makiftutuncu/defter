package dev.akif.defter.backend.storage

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import com.zaxxer.hikari.pool.HikariPool.PoolInitializationException
import dev.akif.defter.backend.DefterConfiguration
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import org.flywaydb.core.Flyway
import org.flywaydb.core.api.FlywayException
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.util.concurrent.Executors

internal class PostgresDatabase private constructor(private val pool: HikariDataSource) : AutoCloseable {
    private val database = Database.connect(pool)
    private val dispatcher = Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher()

    suspend fun <T> transaction(block: JdbcTransaction.() -> T): T =
        withContext(dispatcher) {
            transaction(database, statement = block)
        }

    @Synchronized
    override fun close() {
        if (pool.isClosed) return
        pool.use {
            dispatcher.use { TransactionManager.closeAndUnregister(database) }
        }
    }

    companion object {
        private val logger = KotlinLogging.logger {}

        fun open(config: DefterConfiguration.Database): PostgresDatabase? =
            try {
                connect(config)
            } catch (_: FlywayException) {
                logger.error { "PostgreSQL migrations failed" }
                null
            } catch (_: PoolInitializationException) {
                logger.error { "Could not start the PostgreSQL connection pool" }
                null
            }

        private fun connect(config: DefterConfiguration.Database): PostgresDatabase {
            // Flyway can need a second connection for its migration lock, even with a one-connection app pool.
            Flyway.configure().dataSource(config.jdbcUrl, config.username, config.password).load().migrate()
            val settings = HikariConfig().apply {
                jdbcUrl = config.jdbcUrl
                username = config.username
                password = config.password
                maximumPoolSize = config.maximumPoolSize
            }
            val pool = HikariDataSource(settings)
            try {
                return PostgresDatabase(pool)
            } catch (error: Throwable) {
                pool.close()
                throw error
            }
        }
    }
}
