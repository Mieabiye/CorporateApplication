package org.example

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.jetbrains.exposed.v1.jdbc.Database

object TestDatabaseFactory {

    private val dataSource: HikariDataSource by lazy {
        val config = HikariConfig().apply {

            jdbcUrl = System.getenv("DB_TEST_URL")
                ?: "jdbc:postgresql://localhost:5432/corporate_test"

            username = System.getenv("DB_TEST_USER")
                ?: System.getenv("DB_USER")
                        ?: "gigaide"

            password = System.getenv("DB_TEST_PASSWORD")
                ?: System.getenv("DB_PASSWORD")
                        ?: error("Database password environment variable is not set")

            driverClassName = "org.postgresql.Driver"

            maximumPoolSize = 5
            minimumIdle = 1

            isAutoCommit = false

            transactionIsolation = "TRANSACTION_READ_COMMITTED"

            poolName = "CorporateTestPool"
        }

        HikariDataSource(config)
    }

    val database: Database by lazy {
        try {
            Database.connect(dataSource)
        } catch (e: Exception) {
            println("TEST DATABASE CONNECTION FAILED:")
            e.printStackTrace()
            throw e
        }
    }

    fun close() {
        if (!dataSource.isClosed) {
            dataSource.close()
        }
    }
}